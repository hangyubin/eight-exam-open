<template>
  <div class="app-container exam-page">
    <!-- 考试头部信息横幅 -->
    <div class="exam-header">
      <div class="exam-header-left">
        <div class="exam-paper-name">
          <i class="el-icon-document" />
          {{form.paperName}}
        </div>
        <div class="exam-meta">
          <span class="meta-item"><i class="el-icon-time" />{{form.duration}}分钟</span>
          <span class="meta-item"><i class="el-icon-medal" />总分 {{form.paperScore}}</span>
          <span class="meta-item" v-if="form.patterns && form.patterns.includes('3')">
            <i class="el-icon-warning" style="color:#e6a23c" />切屏限制 {{form.switchLimit || 0}} 次
          </span>
        </div>
      </div>
      <div class="exam-header-right" v-if="totalCount > 0">
        <div class="header-progress">
          <span class="progress-current">{{ currentIndex + 1 }}</span>
          <span class="progress-total">/ {{ totalCount }}</span>
        </div>
        <div class="header-progress-label">当前进度</div>
        <el-button class="header-submit"
                   type="warning"
                   size="small"
                   round
                   :disabled="submitting"
                   @click="confirmSubmit">
          {{ submitting ? '提交中...' : '交卷' }}
        </el-button>
      </div>
    </div>

    <el-row :gutter="16" type="flex" class="exam-body-row">
      <el-col :xs="24" :sm="16" :md="18">
        <div v-if="currentItem" class="single-question-panel">
          <!-- 分组标题 -->
          <div class="exam-group-title">
            <span class="group-badge">{{ currentItem.groupIndex + 1 }}</span>
            <span class="group-name">{{ currentItem.groupName }}</span>
            <span class="group-count">本部分共 {{ currentGroupCount }} 题</span>
          </div>

          <!-- 单题卡片：一屏一题 -->
          <el-card class="question-card" shadow="never">
            <!-- A3/A4 共用题干：翻看小题时保持不变 -->
            <div v-if="currentItem.sub" class="composite-stem">
              <span class="stem-badge">共用题干</span>
              <span v-if="currentItem.subTotal > 1" class="stem-progress">
                第 {{ currentItem.subIndex + 1 }} / {{ currentItem.subTotal }} 小题
              </span>
              <div class="stem-body" v-html="stemHtml"></div>
              <span class="stem-score">本组共 {{currentItem.question.score}} 分</span>
            </div>
            <div class="question-line">
              <span class="question-index">{{ currentIndex + 1 }}</span>
              <div class="question-main">
                <el-form label-width="70px">
                  <ExamQuestion :key="currentIndex"
                                :questionType="currentItem.question.questionType"
                                :question="currentItem.question"
                                :sub="currentItem.sub"
                                :subIndex="currentItem.subIndex || 0"/>
                </el-form>
              </div>
              <span class="question-type-tag" v-if="questionTypeName">{{ questionTypeName }}</span>
            </div>
          </el-card>

          <!-- 翻页导航 -->
          <div class="exam-nav-bar">
            <el-button icon="el-icon-arrow-left" :disabled="currentIndex === 0" @click="prevQuestion">上一题</el-button>
            <span class="nav-position">第 {{ currentIndex + 1 }} / {{ totalCount }} 题</span>
            <el-button v-if="currentIndex < totalCount - 1" type="primary" @click="nextQuestion">
              下一题<i class="el-icon-arrow-right el-icon--right" />
            </el-button>
            <el-button v-else type="warning" :disabled="submitting" @click="confirmSubmit">
              {{ submitting ? '提交中...' : '交卷' }}
            </el-button>
          </div>
        </div>
        <el-empty v-else description="暂无试题"></el-empty>
      </el-col>

      <el-col :xs="24" :sm="8" :md="6">
        <!--答题卡卡片（公共组件）：翻页模式，点击题号切换题目 -->
        <AnswerCard :groups="cardGroups"
                    mode="exam"
                    jump-mode="page"
                    continuous
                    :active-index="currentIndex"
                    @select="goToQuestion">
          <template slot="footer">
            <div class="answer-card-countdown" v-if="form.endTime">
              <span class="examTitle"><i class="el-icon-time" />剩余时间</span>
              <span class="countdown-time" :class="{ 'countdown-danger': countdownWarning }">{{ countdownTime }}</span>
            </div>
          </template>
        </AnswerCard>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { getExamInfo,submitPaper,reportSwitch,listPaperExam,tempPaper} from "@/api/paper/paper";
import { groupDisplayName } from "@/utils/examGroup";
import { safeHtml } from "@/utils/safeHtml";
import ExamQuestion from "../question/examQuestion";
import AnswerCard from "@/components/AnswerCard";

export default {
  name: "Exam",
  components: { ExamQuestion,AnswerCard },
  dicts: ['question_type','paper_status','paper_type'],
  data() {
    return {
      // 遮罩层
      loading: true,
      countdownTime: '',
      // 剩余时间不足 5 分钟时进入警示状态（红色 + 闪烁）
      countdownWarning: false,
      timerId: null,
      paperId: null,
      antiCheat: false,
      forceSubmitted: false,
      // 防止重复交卷
      submitting: false,
      // 答案自动暂存定时器
      autoSaveTimer: null,
      // 切屏开始时间（页面隐藏时刻），用于计算切屏时长
      switchStartTime: null,
      // 当前作答题目在整卷中的下标（一屏一题）
      currentIndex: 0,
      // 表单参数
      form: {},
    };
  },
  computed: {
    /** 把分组题目拍平成整卷题序，供一屏一题与答题卡共用；A3/A4 组合题按小题拆分，实现一屏一题 */
    flatQuestions() {
      const list = [];
      (this.form.groups || []).forEach((group, groupIndex) => {
        const displayName = groupDisplayName(group, groupIndex, this.dict.type.question_type);
        (group.questions || []).forEach((question, questionIndex) => {
          const type = String(question.questionType);
          const subs = (type === '8' || type === '9') ? (question.questions || []) : [];
          if (subs.length > 0) {
            // 共用总题干，每个小题单独一屏
            subs.forEach((sub, subIndex) => {
              list.push({
                groupIndex: groupIndex,
                questionIndex: questionIndex,
                groupName: displayName,
                question: question,
                sub: sub,
                subIndex: subIndex,
                subTotal: subs.length
              });
            });
          } else {
            list.push({
              groupIndex: groupIndex,
              questionIndex: questionIndex,
              groupName: displayName,
              question: question,
              sub: null,
              subIndex: 0
            });
          }
        });
      });
      return list;
    },
    /** 答题卡分组：与一屏一题的题序保持一致（A3/A4 每个小题一个题号） */
    cardGroups() {
      const groups = [];
      const groupMap = {};
      const srcGroups = this.form.groups || [];
      this.flatQuestions.forEach(item => {
        if (!groupMap[item.groupIndex]) {
          groupMap[item.groupIndex] = {
            groupName: srcGroups[item.groupIndex] ? srcGroups[item.groupIndex].groupName : '',
            questions: []
          };
          groups.push(groupMap[item.groupIndex]);
        }
        groupMap[item.groupIndex].questions.push(item.sub
          ? { questionType: item.question.questionType, options: item.sub.options || [], subQuestion: true }
          : item.question);
      });
      return groups;
    },
    /** A3/A4 共用题干（翻看小题时保持不变） */
    stemHtml() {
      const item = this.currentItem;
      if (!item || !item.sub) {
        return '';
      }
      // 剥掉题干开头人工录入的“（以下N小题共用此题干）”提示，页面已用「共用题干」徽标标识
      const title = (item.question.title || '').replace(/^[（(]\s*以下\s*\d+\s*小题共用此题干\s*[)）]/, '');
      return safeHtml(title);
    },
    totalCount() {
      return this.flatQuestions.length;
    },
    currentItem() {
      return this.flatQuestions[this.currentIndex] || null;
    },
    currentGroupCount() {
      const item = this.currentItem;
      if (!item) {
        return 0;
      }
      // 按一屏一题的题序统计（A3/A4 每个小题计一题）
      return this.flatQuestions.filter(q => q.groupIndex === item.groupIndex).length;
    },
    questionTypeName() {
      const item = this.currentItem;
      if (!item) {
        return '';
      }
      const dict = this.dict.type.question_type || [];
      const matched = dict.find(d => String(d.value) === String(item.question.questionType));
      return matched ? matched.label : '';
    }
  },
  created() {
    const id = this.$route.params && this.$route.params.id;
    this.paperId = id;
    const loadExam = () => {
      getExamInfo(id).then(response => {
        this.form = response.data;
        if(!this.form.groups){
          this.form.groups=[{ groupName:''}];
        }
        if(!this.form.gradeUsers){
          this.form.gradeUsers = [];
        }
        if(this.form.remainSeconds !== undefined && this.form.remainSeconds !== null && this.form.remainSeconds !== ''){
          // 以服务端剩余秒数为准倒计时：本机时钟/时区不准时也不会把任务试卷误判为“考试时间已结束”
          this.countdown(Date.now() + Number(this.form.remainSeconds) * 1000);
        } else if(this.form.endTime){
          this.countdown(this.form.endTime);
        }
        if(this.form.patterns){
          this.form.patterns.split(",").forEach(pattern=>{
            // 3=切屏限制：开启切屏检测（人脸/抓拍模式已移除）
            if(pattern=='3'){
              this.antiCheat = true;
            }
          });
        }
        // 加载完成后开启答案自动暂存
        this.startAutoSave();
      }).catch(err => {
        // 已交卷后从地址栏直达答题页：直接拦截到 404，不泄露试卷存在性
        const msg = (err && (err.msg || err.message)) || '无法进入考试';
        if (msg.indexOf('已交卷') !== -1) {
          this.$router.replace('/404');
          return;
        }
        // 未发布/未到时间/不在参考范围等由服务端拦截，给出提示并回到考试大厅
        this.$alert(msg, '提示', {
          type: 'warning',
          confirmButtonText: '返回考试大厅'
        }).finally(() => {
          this.$router.replace('/portal/list');
        });
      });
    };
    if(id) {
      // 已交卷/已判分的试卷不允许再次作答：地址栏直达时直接拦截到 404
      listPaperExam({ pageNum: 1, pageSize: 999 }).then(res => {
        const rec = (res.rows || []).find(r => String(r.id) === String(id));
        if (rec && ['1', '2'].includes(String(rec.gradeStatus))) {
          this.$router.replace('/404');
          return;
        }
        loadExam();
      }).catch(() => loadExam());
    }
    window.addEventListener('visibilitychange', this.handleVisibilityChange);
  },
  beforeDestroy() {
    window.removeEventListener('visibilitychange', this.handleVisibilityChange);
    clearTimeout(this.timerId);
    clearInterval(this.autoSaveTimer);
  },
  methods: {
    /** 上一题 */
    prevQuestion() {
      if (this.currentIndex > 0) {
        this.currentIndex--;
        this.scrollToTop();
      }
    },
    /** 下一题 */
    nextQuestion() {
      if (this.currentIndex < this.totalCount - 1) {
        this.currentIndex++;
        this.scrollToTop();
      }
    },
    /** 答题卡点击题号：跳转到指定题目 */
    goToQuestion(index) {
      if (index >= 0 && index < this.totalCount) {
        this.currentIndex = index;
        this.scrollToTop();
      }
    },
    /** 切题后回到页面顶部，保证题干完整可见 */
    scrollToTop() {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },
    /** 单题是否已作答（各题型作答字段不同） */
    isAnswered(question) {
      const type = String(question.questionType);
      if (type === '0' || type === '1' || type === '11') {
        return (question.options || []).some(option => option.answerFlag == true);
      }
      if (['2', '3', '4', '5', '6'].indexOf(type) !== -1) {
        return (question.answers || []).some(answer => (answer.examineeAnswer || '') !== '');
      }
      if (type === '7') {
        const choices = question.choices || [];
        return choices.length > 0 && choices.every(choice => (choice.examineeAnswer || '') !== '');
      }
      if (type === '8' || type === '9') {
        // A3/A4 组合题的作答记在各小题的 options 上（小题对象不含 questionType，不能递归判断）
        const subs = question.questions || [];
        return subs.length > 0 && subs.every(sub =>
          (sub.options || []).some(option => option.answerFlag == true));
      }
      if (type === '10') {
        return question.answerFlag === '1' || question.answerFlag === '0';
      }
      return false;
    },
    /** 当前屏题目是否已作答（A3/A4 只看当前小题） */
    isItemAnswered(item) {
      if (item.sub) {
        return (item.sub.options || []).some(option => option.answerFlag == true);
      }
      return this.isAnswered(item.question);
    },
    /** 未作答题数 */
    countUnanswered() {
      return this.flatQuestions.filter(item => !this.isItemAnswered(item)).length;
    },
    /** 交卷前校验：有未作答题时禁止交卷 */
    confirmSubmit() {
      if (this.submitting) return;
      const unanswered = this.countUnanswered();
      if (unanswered > 0) {
        this.$alert(
          '还有 <b style="color:#f56c6c">' + unanswered + '</b> 道题未作答，不能交卷。<br><span style="color:#909399;font-size:13px">请完成所有题目后再交卷。</span>',
          '无法交卷',
          { confirmButtonText: '继续答题', type: 'error', dangerouslyUseHTMLString: true }
        ).catch(() => {});
        return;
      }
      this.$confirm('所有题目均已作答，确定要交卷吗？交卷后将无法再修改答案。', '交卷确认', {
        confirmButtonText: '确定交卷',
        cancelButtonText: '继续答题',
        type: 'warning'
      }).then(() => {
        this.submitForm();
      }).catch(() => {});
    },
    /** 每30秒把当前答案暂存到服务器：断网/误关页面后重新进入考试自动恢复 */
    startAutoSave() {
      if (this.autoSaveTimer) return;
      this.autoSaveTimer = setInterval(() => {
        if (this.submitting || this.forceSubmitted || !this.form || !this.form.groups) return;
        tempPaper(this.paperId, this.form).catch(() => {});
      }, 30000);
    },
    /** 切屏上报（防作弊）：记录切出时刻，回到页面时计算切屏时长并弹窗警告 */
    handleVisibilityChange() {
      if (!this.antiCheat || this.forceSubmitted || this.submitting) return;
      if (document.hidden) {
        // 切出考试页面，记录时刻
        this.switchStartTime = Date.now();
        return;
      }
      // 回到考试页面：计算本次切屏时长（秒）
      const duration = this.switchStartTime ? Math.round((Date.now() - this.switchStartTime) / 1000) : 0;
      this.switchStartTime = null;
      const id = this.$route.params && this.$route.params.id;
      reportSwitch(id, duration).then(res => {
        const data = res.data || {};
        const durationText = this.formatDuration(data.thisDuration || duration);
        const totalText = this.formatDuration(data.switchDuration || 0);
        if (data.exceeded) {
          this.forceSubmitted = true;
          this.$alert(
            '检测到您已切出考试页面 <b>' + data.switchCount + '</b> 次，本次切屏 <b>' + durationText + '</b>，累计 <b>' + totalText + '</b>。<br>' +
            '已超过本试卷允许的切屏次数上限，<b style="color:#f56c6c">系统已自动交卷</b>。',
            '违规警告',
            { type: 'error', confirmButtonText: '我知道了', dangerouslyUseHTMLString: true, showClose: false, closeOnClickModal: false, closeOnPressEscape: false }
          ).finally(() => {
            // 服务端在上报切屏时已完成强制收卷，确认后直接离开答题页
            this.$router.replace('/portal/list');
          });
        } else if (data.switchLimit > 0) {
          const remain = Math.max(data.switchLimit - data.switchCount, 0);
          this.$alert(
            '检测到您切出了考试页面！<br>本次切屏时长：<b>' + durationText + '</b><br>' +
            '已切屏 <b>' + data.switchCount + '</b> 次，累计时长 <b>' + totalText + '</b>，剩余允许次数 <b style="color:#e6a23c">' + remain + '</b> 次。<br>' +
            '<span style="color:#909399;font-size:13px">再次超限系统将自动交卷，请专注于答题。</span>',
            '违规警告',
            { type: 'warning', confirmButtonText: '我知道了', dangerouslyUseHTMLString: true }
          ).catch(() => {});
        } else {
          // 不限次数时也弹窗警示并记录时长
          this.$alert(
            '检测到您切出了考试页面！<br>本次切屏时长：<b>' + durationText + '</b>，已切屏 <b>' + data.switchCount + '</b> 次，累计时长 <b>' + totalText + '</b>。<br>' +
            '<span style="color:#909399;font-size:13px">切屏行为已被记录，请专注于答题。</span>',
            '违规警告',
            { type: 'warning', confirmButtonText: '我知道了', dangerouslyUseHTMLString: true }
          ).catch(() => {});
        }
      });
    },
    /** 秒数格式化为「X分X秒」 */
    formatDuration(sec) {
      sec = Math.max(0, sec || 0);
      const m = Math.floor(sec / 60);
      const s = sec % 60;
      return m > 0 ? (m + '分' + s + '秒') : (s + '秒');
    },
     /** 交卷 */
     submitForm() {
      if (this.submitting) return;
      const id = this.$route.params && this.$route.params.id;
      this.submitting = true;
      clearTimeout(this.timerId);
      clearInterval(this.autoSaveTimer);

      submitPaper(id,this.form).then(response => {
        // 交卷成功后退出考试，返回考试大厅；任务试卷交卷即可查明细，限时考试需等考试结束
        const tip = String(this.form.paperType) === '2'
          ? '交卷成功！可在「我的成绩」中查看成绩与答卷明细。'
          : '交卷成功！可在「我的成绩」中查看成绩；答卷明细将在考试结束后开放。';
        this.$alert(tip, '交卷成功', {
          type: 'success',
          confirmButtonText: '返回考试大厅',
          showClose: false
        }).finally(() => {
          this.$router.replace('/portal/list');
        });
      }).catch(err => {
        // 服务端已收卷（重复提交/切屏超限被强制收卷）：无需重试，直接返回大厅
        const msg = (err && (err.msg || err.message)) || '';
        if (msg.indexOf('已交卷') !== -1 || msg.indexOf('强制收卷') !== -1) {
          this.$router.replace('/portal/list');
          return;
        }
        // 网络等异常导致的交卷失败允许重试
        this.submitting = false;
      });
    },
    //倒计时
    countdown(endTime) {
      // 兼容 "yyyy-MM-dd HH:mm:ss"（Safari/iOS 无法直接解析，需转成 / 分隔格式）
      const parseDate = (value) => {
        if (!value) return NaN;
        if (typeof value === 'number') return value;
        return Date.parse(String(value).replace(/-/g, '/'));
      };
      const end = parseDate(endTime);
      if (isNaN(end)) {
        this.countdownTime = '';
        return;
      }
      const msec = end - Date.now();
      // 剩余不足 5 分钟时进入警示状态
      this.countdownWarning = msec > 0 && msec <= 5 * 60 * 1000;
      if(msec<=0){
        this.countdownWarning = true;
        // 时间到：无论延迟多久（页面休眠/切后台）都自动交卷
        clearTimeout(this.timerId);
        this.countdownTime = "考试时间已结束";
        if (!this.submitting) {
          this.submitForm();
        }
        return
      };

      let day = parseInt(msec / 1000 / 60 / 60 / 24);
      let hr = parseInt(msec / 1000 / 60 / 60 % 24);
      let min = parseInt(msec / 1000 / 60 % 60);
      let sec = parseInt(msec / 1000 % 60);
      let formatday =  day > 0? day+":":"";
      let formathr = hr > 9 ? hr+":" : hr > 0?'0' + hr+":":day>0?"00:":"";
      let formatmin = min > 9 ? min : '0' + min;
      let formatsec = sec > 9 ? sec : '0' + sec;
      this.countdownTime = formatday+formathr+formatmin+":"+formatsec;
      const that = this
      if(day>=0&&hr>=0&&min>=0 && sec>=0){
        //倒计时结束关闭
        if(day==0&&hr==0&&min==0 && sec==0){
          return
        }
        this.timerId = setTimeout(function () {
          that.countdown(endTime)
        }, 1000)
      }
    },
  }
};
</script>

<style scoped>
/* ===== 考试头部横幅 ===== */
.exam-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #f5faf8 0%, #eaf5f0 100%);
  border-radius: 12px;
  padding: 18px 24px;
  margin-bottom: 20px;
  border: 1px solid #d6ede2;
}

.exam-header-left {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.exam-paper-name {
  font-size: 18px;
  font-weight: 700;
  color: #1a6b54;
  display: flex;
  align-items: center;
  gap: 8px;

  i {
    font-size: 22px;
  }
}

.exam-meta {
  display: flex;
  gap: 18px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: #4a5550;
  background: #fff;
  padding: 4px 12px;
  border-radius: 14px;
  border: 1px solid #e2efe9;
}

/* 头部右侧：当前进度 */
.exam-header-right {
  text-align: center;
  padding-left: 24px;
  border-left: 1px dashed #d6ede2;
}

.header-progress {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 4px;
  line-height: 1;
}

.progress-current {
  font-size: 26px;
  font-weight: 700;
  color: #30B08F;
  font-variant-numeric: tabular-nums;
}

.progress-total {
  font-size: 14px;
  color: #6b7a72;
}

.header-progress-label {
  margin-top: 6px;
  font-size: 12px;
  color: #9aa8a1;
  letter-spacing: 1px;
}

.header-submit {
  margin-top: 10px;
  padding: 8px 22px;
  font-weight: 600;
  letter-spacing: 2px;
}

/* ===== 一屏一题面板 ===== */
.exam-body-row {
  align-items: flex-start;
}

.single-question-panel {
  display: flex;
  flex-direction: column;
}

/* ===== 分组标题 ===== */
.exam-group-title {
  display: flex;
  align-items: center;
  margin: 0 0 14px;
  padding: 10px 16px;
  background: linear-gradient(90deg, #f5faf8 0%, transparent 100%);
  border-left: 4px solid #30B08F;
  border-radius: 0 6px 6px 0;

  .group-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    border-radius: 50%;
    background: linear-gradient(135deg, #30B08F, #34c9a2);
    color: #fff;
    font-size: 13px;
    font-weight: 700;
    margin-right: 10px;
  }

  .group-name {
    font-size: 15px;
    font-weight: 600;
    color: #1a6b54;
  }

  .group-count {
    margin-left: auto;
    font-size: 12px;
    color: #9aa8a1;
  }
}

/* ===== 题目卡片 ===== */
.question-card {
  border-radius: 10px;
  border: 1px solid #eef2f0;
  box-shadow: 0 2px 12px rgba(26, 107, 84, 0.04);
  transition: box-shadow .25s, border-color .25s;

  /deep/ .el-card__body {
    padding: 16px 20px;
  }
}

/* A3/A4 共用题干：小题翻页时固定在顶部，内容不变 */
.composite-stem {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 14px;
  padding: 12px 14px;
  background: #f7fbf9;
  border: 1px solid #e3f1ea;
  border-radius: 8px;

  .stem-badge {
    flex-shrink: 0;
    margin-top: 2px;
    padding: 1px 8px;
    font-size: 12px;
    color: #1a6b54;
    background: #e8f5f0;
    border: 1px solid #d6ede2;
    border-radius: 10px;
  }

  .stem-progress {
    flex-shrink: 0;
    margin-top: 2px;
    font-size: 12px;
    color: #30B08F;
    font-weight: 600;
  }

  .stem-body {
    flex: 1;
    min-width: 0;
    font-size: 14px;
    line-height: 1.8;
    color: #3c4842;

    /deep/ img {
      max-width: 100%;
    }
  }

  .stem-score {
    flex-shrink: 0;
    color: #9aa8a1;
    font-size: 13px;
  }
}

/* 题号与题干同一行：左侧圆形序号 + 中间题干 + 右上题型标签 */
.question-line {
  display: flex;
  align-items: flex-start;

  .question-index {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    border-radius: 50%;
    background: linear-gradient(135deg, #30B08F, #34c9a2);
    color: #fff;
    font-size: 13px;
    font-weight: 700;
    margin-right: 10px;
    margin-top: 2px;
    flex-shrink: 0;
  }

  .question-main {
    flex: 1;
    min-width: 0;
  }

  .question-type-tag {
    margin-left: 10px;
    flex-shrink: 0;
    padding: 2px 10px;
    font-size: 12px;
    color: #1a6b54;
    background: #e8f5f0;
    border: 1px solid #d6ede2;
    border-radius: 10px;
  }
}

/* ===== 翻页导航 ===== */
.exam-nav-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  padding: 12px 18px;
  background: #fff;
  border: 1px solid #eef2f0;
  border-radius: 10px;
  box-shadow: 0 2px 12px rgba(26, 107, 84, 0.04);
}

.nav-position {
  font-size: 13px;
  font-weight: 600;
  color: #1a6b54;
  font-variant-numeric: tabular-nums;
}

/* ===== 倒计时 ===== */
.answer-card-countdown {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding: 8px 14px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #eef2f0;
}

.examTitle {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: #6b7a72;

  i {
    font-size: 15px;
    color: #30B08F;
  }
}

.countdown-time {
  color: #1a6b54;
  font-size: 19px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  letter-spacing: 1px;
  transition: color .3s;

  &.countdown-danger {
    color: #f56c6c;
    animation: pulse 1s infinite;
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.55; }
}
</style>
