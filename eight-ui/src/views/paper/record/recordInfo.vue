<template>
    <div class="app-container record-page">
      <!-- 头部信息横幅 -->
      <div class="record-header">
        <div class="record-header-left">
          <div class="record-paper-name">
            <i class="el-icon-document" />
            {{form.paperName || '答卷明细'}}
            <el-tag v-if="targetNickName" size="mini" type="warning" style="margin-left: 10px;">考生：{{ targetNickName }}</el-tag>
          </div>
          <div class="record-meta">
            <span class="meta-item"><i class="el-icon-time" />{{form.duration || 0}}分钟</span>
            <span class="meta-item"><i class="el-icon-medal" />总分 {{form.paperScore || 0}}</span>
            <span class="meta-item meta-score"><i class="el-icon-data-analysis" />
              {{ form.totalScore != null ? ('得分 ' + form.totalScore) : '未判分' }}
            </span>
          </div>
        </div>
        <div class="record-header-right">
          <el-button type="warning" size="mini" icon="el-icon-download" @click="handleExportAnswer">导出答卷</el-button>
        </div>
      </div>

      <div class="record-exam-wrapper">
          <el-row type="flex">
            <el-col :xs="24" :sm="16" :md="18">
              <el-card class="record-main-card" shadow="never">
                <el-row :key="index" v-for="(group,index) in form.groups">
                  <el-col :span="24">
                    <div class="record-group-title">
                      <span class="group-badge">{{index+1}}</span>
                      <span class="group-name">{{ groupTitle(group, index) }}</span>
                    </div>
                  </el-col>
                  <el-col :span="24">
                    <div v-for="(question,questonIndex) in group.questions" :key="questonIndex" class="record-question-wrapper">
                      <el-card class="record-question-card" shadow="never">
                        <a :id="'q'+index+'_'+(questonIndex)"></a>
                        <div class="record-question-line">
                          <span class="question-index">{{questonIndex+1}}</span>
                          <div class="record-question-main">
                            <RecordQuestion :questionType="question.questionType" :question="question"/>
                          </div>
                        </div>
                      </el-card>
                    </div>
                  </el-col>
                </el-row>
              </el-card>
            </el-col>
            <el-col :xs="24" :sm="8" :md="6">
              <!--答题卡卡片（公共组件，与考试页样式统一）-->
              <AnswerCard :groups="form.groups" mode="record" />
            </el-col>
          </el-row>
        </div>
    </div>
  </template>
  
  <script>
  import {getExamDetail, viewAnswerSheet} from "@/api/paper/paper";
  import { groupDisplayName } from "@/utils/examGroup";
  import RecordQuestion from "../question/recordQuestion";
  import AnswerCard from "@/components/AnswerCard";

  export default {
    name: "Exam",
    components: { RecordQuestion, AnswerCard },
    dicts: ['question_type'],
    data() {
      return {
        // 遮罩层
        loading: true,
        // 表单参数
        form: {},
        // 管理员查看他人答卷时的目标考生
        targetUserId: null,
        targetNickName: '',
      };
    },
    created() {
      const paperId = this.$route.params && this.$route.params.id;
      if(paperId) {
        const queryUserId = this.$route.query.userId ? String(this.$route.query.userId) : null;
        const selfId = this.$store.state.user.id != null ? String(this.$store.state.user.id) : null;
        if(queryUserId && queryUserId !== selfId) {
          // 管理员查看指定考生答卷
          this.targetUserId = queryUserId;
          this.targetNickName = this.$route.query.nickName || '';
          viewAnswerSheet(paperId, queryUserId).then(response => {
            this.form = response.data;
            if(!this.form.groups){
              this.form.groups=[{ groupName:''}];
            }
          });
        } else {
          getExamDetail(paperId).then(response => {
            this.form = response.data;
            if(!this.form.groups){
              this.form.groups=[{ groupName:''}];
            }
            if(!this.form.grades){
              this.form.gradeUsers = [];
            }
          }).catch(() => {
            // 未交卷/无记录/考试未结束等由服务端拦截，错误消息已由拦截器弹出，返回上一页
            this.$router.replace('/portal/list');
          });
        }
      }
    },
    methods: {
      /** 分组标题：默认名「试题列表N」时显示该组题型（如「单选题」） */
      groupTitle(group, index) {
        return groupDisplayName(group, index, this.dict.type.question_type);
      },
      /** 导出当前答卷（Word，含作答与判分） */
      handleExportAnswer() {
        this.download('/paper/exam/exportAnswerSheet/' + this.$route.params.id,
          this.targetUserId ? { userId: this.targetUserId } : {},
          `${this.form.paperName || '考生答卷'}_答卷_${new Date().getTime()}.docx`);
      },
      // 取消按钮
      cancel() {
        this.open = false;
        this.reset();
      },
    }
  };
  </script>
  
  <style scoped>
  /* ===== 答卷明细页：与考试页同款风格 ===== */

  /* 头部横幅 */
  .record-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    background: linear-gradient(135deg, #f5faf8 0%, #eaf5f0 100%);
    border-radius: 12px;
    padding: 18px 24px;
    margin-bottom: 20px;
    border: 1px solid #d6ede2;
  }

  .record-header-left {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .record-paper-name {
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

  .record-meta {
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

  .meta-score {
    color: #1a6b54;
    font-weight: 600;
  }

  /* 主卡片 */
  .record-main-card {
    border: none;
    box-shadow: none;
    padding: 0;

    ::v-deep .el-card__body {
      padding: 0;
    }
  }

  /* 分组标题 */
  .record-group-title {
    display: flex;
    align-items: center;
    margin: 20px 0 14px;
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
  }

  /* 题目卡片 */
  .record-question-wrapper {
    margin-bottom: 14px;
  }

  .record-question-card {
    border-radius: 10px;
    border: 1px solid #eef2f0;
    box-shadow: 0 2px 12px rgba(26, 107, 84, 0.04);
    transition: box-shadow .25s, border-color .25s;

    &:hover {
      box-shadow: 0 4px 18px rgba(26, 107, 84, 0.08);
      border-color: #d6ede2;
    }

    ::v-deep .el-card__body {
      padding: 18px 22px;
    }
  }

  /* 题号与题干同一行：左侧圆形序号 + 右侧题干 */
  .record-question-line {
    display: flex;
    align-items: flex-start;
  }

  .record-question-line .question-index {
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

  .record-question-main {
    flex: 1;
    min-width: 0;
  }
  </style>