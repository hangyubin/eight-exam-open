<template>
  <!-- 公共答题卡：考试页(examInfo)与答卷明细页(recordInfo)共用 -->
  <div class="answer-card">
    <div class="answer-card-header">
      <span class="answer-card-title">答题卡</span>
      <div class="answer-card-legend">
        <span class="legend-item"><i class="legend-dot legend-dot-noanswer"></i>未作答</span>
        <span class="legend-item"><i class="legend-dot legend-dot-answer"></i>已作答</span>
      </div>
    </div>
    <div class="answer-card-progress" v-if="totalCount > 0">
      <div class="progress-text">
        <span>已作答</span>
        <strong>{{ answeredCount }}<i>/{{ totalCount }}</i></strong>
      </div>
      <div class="answer-progress-bar">
        <span :style="{ width: progressPercent + '%' }"></span>
      </div>
    </div>
    <div class="answer-card-body">
      <div class="answer-card-group" :key="index" v-for="(group,index) in groups">
        <p class="answer-card-group-title">{{ groupTitle(group, index) }}</p>
        <div class="answer-card-numbers">
          <el-button size="mini"
                     :class="[getQuestionClass(question), { 'question-active': isActive(index, questionIndex) }]"
                     @click="handleClick(index, questionIndex)"
                     v-for="(question,questionIndex) in group.questions" :key="questionIndex">{{ displayNo(index, questionIndex) }}
          </el-button>
        </div>
      </div>
    </div>
    <div class="answer-card-footer" v-if="$slots.footer">
      <slot name="footer"></slot>
    </div>
  </div>
</template>

<script>
import { groupDisplayName } from '@/utils/examGroup'

export default {
  name: 'AnswerCard',
  dicts: ['question_type'],
  props: {
    // 试卷分组（form.groups）
    groups: {
      type: Array,
      default: () => []
    },
    // exam=答题页(考生作答字段 examneeAnswer)；record=答卷明细页(判分后字段 answer)
    mode: {
      type: String,
      default: 'exam'
    },
    // 当前题号在整卷中的扁平下标（-1 表示不高亮）
    activeIndex: {
      type: Number,
      default: -1
    },
    // scroll=滚动定位（全部题目在同一页）；page=翻页定位（一屏一题），点击题号抛出 select 事件
    jumpMode: {
      type: String,
      default: 'scroll'
    },
    // 题号是否跨分组连续编号
    continuous: {
      type: Boolean,
      default: false
    }
  },
  computed: {
    // 每个分组的起始题号偏移量（用于连续编号与扁平下标换算）
    groupOffsets() {
      const offsets = [];
      let acc = 0;
      (this.groups || []).forEach(group => {
        offsets.push(acc);
        acc += (group.questions || []).length;
      });
      return offsets;
    },
    // 题目总数
    totalCount() {
      return (this.groups || []).reduce((sum, group) => sum + ((group.questions || []).length), 0);
    },
    // 已作答题数
    answeredCount() {
      return (this.groups || []).reduce((sum, group) => {
        return sum + (group.questions || []).filter(q => this.getQuestionClass(q) === 'question-answer').length;
      }, 0);
    },
    // 作答进度百分比
    progressPercent() {
      if (!this.totalCount) {
        return 0;
      }
      return Math.round((this.answeredCount / this.totalCount) * 100);
    }
  },
  methods: {
    /** 分组标题：默认名「试题列表N」时显示该组题型（如「单选题」） */
    groupTitle(group, index) {
      return groupDisplayName(group, index, this.dict.type.question_type)
    },
    getQuestionClass(question) {
      // 作答字段统一为 examineeAnswer
      const field = 'examineeAnswer';
      let questionClass = 'question-noanswer';
      const questionType = question.questionType;
      if (questionType == '0' || questionType == '1' || questionType == '11') {
        (question.options || []).forEach(option => {
          if (option.answerFlag == true) {
            questionClass = 'question-answer';
          }
        });
      } else if (questionType >= '2' && questionType <= '6') {
        (question.answers || []).forEach(answer => {
          if ((answer[field] || '') !== '') {
            questionClass = 'question-answer';
          }
        });
      } else if (questionType == '7') {
        (question.choices || []).forEach(choice => {
          if ((choice[field] || '') !== '') {
            questionClass = 'question-answer';
          }
        });
      } else if (questionType == '8' || questionType == '9') {
        if (question.subQuestion) {
          // 一屏一题拆分后的小题：作答记在小题自身的 options 上
          (question.options || []).forEach(option => {
            if (option.answerFlag == true) {
              questionClass = 'question-answer';
            }
          });
        } else {
          (question.questions || []).forEach(sub => {
            (sub.options || []).forEach(option => {
              if (option.answerFlag == true) {
                questionClass = 'question-answer';
              }
            });
          });
        }
      } else if (questionType == '10') {
        if (question.answerFlag) {
          questionClass = 'question-answer';
        }
      }
      // 答卷明细页：已判分题且判错时标红
      if (this.mode === 'record' && question.correct !== undefined && question.correct !== null
          && String(question.correct) !== '1') {
        questionClass = 'question-wrong';
      }
      return questionClass;
    },
    scrollToQuestion(index, questionIndex) {
      const question = document.getElementById('q' + index + '_' + questionIndex);
      if (question) {
        question.scrollIntoView({ behavior: 'smooth' });
      }
    },
    /** 题号显示：连续编号时跨分组累加 */
    displayNo(groupIndex, questionIndex) {
      return this.continuous ? this.groupOffsets[groupIndex] + questionIndex + 1 : questionIndex + 1;
    },
    /** 是否为当前正在作答的题目 */
    isActive(groupIndex, questionIndex) {
      if (this.activeIndex < 0) {
        return false;
      }
      return this.groupOffsets[groupIndex] + questionIndex === this.activeIndex;
    },
    /** 点击题号：滚动模式定位到题目，翻页模式通知父组件切换题目 */
    handleClick(groupIndex, questionIndex) {
      if (this.jumpMode === 'page') {
        this.$emit('select', this.groupOffsets[groupIndex] + questionIndex);
      } else {
        this.scrollToQuestion(groupIndex, questionIndex);
      }
    }
  }
};
</script>

<style scoped>
/* 答题卡：吸顶跟随滚动，题目滚动时始终停留在可视区（下方 76px 为考生端顶部导航栏高度） */
.answer-card {
  position: sticky;
  top: 76px;
  z-index: 5;
  border-radius: 12px;
  overflow: hidden;
  background: #ffffff;
  border: 1px solid #eef2f0;
  box-shadow: 0 6px 20px rgba(26, 107, 84, 0.08);
}

/* 头部：标题 + 图例 */
.answer-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: nowrap;
  padding: 12px 16px;
  background: linear-gradient(135deg, #30B08F 0%, #2a9a7c 100%);
}
.answer-card-title {
  flex: none;
  white-space: nowrap;
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 2px;
}
.answer-card-legend {
  display: flex;
  align-items: center;
  flex: none;
  white-space: nowrap;
}
.legend-item {
  display: inline-flex;
  align-items: center;
  white-space: nowrap;
  font-size: 12px;
  color: #fff;
  margin-left: 12px;
}
.legend-dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 3px;
  margin-right: 4px;
}
.legend-dot-noanswer { background: #d9e8df; }
.legend-dot-answer { background: #fff; }

/* 作答进度条 */
.answer-card-progress {
  padding: 10px 16px 8px;
  border-bottom: 1px solid #eef2f0;
}
.progress-text {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 12px;
  color: #6b7a72;
}
.progress-text strong {
  font-size: 15px;
  font-weight: 700;
  color: #1a6b54;
}
.progress-text strong i {
  font-style: normal;
  font-size: 12px;
  font-weight: 500;
  color: #9aa8a1;
}
.answer-progress-bar {
  height: 6px;
  border-radius: 3px;
  background: #eef4f1;
  overflow: hidden;
}
.answer-progress-bar span {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #30B08F 0%, #4ecbaa 100%);
  transition: width .3s ease;
}

/* 题号滚动区 */
.answer-card-body {
  padding: 12px 16px 0;
  max-height: calc(100vh - 320px);
  overflow-y: auto;
}
.answer-card-group + .answer-card-group {
  margin-top: 12px;
}
.answer-card-group-title {
  position: relative;
  margin: 0 0 8px;
  padding-left: 10px;
  font-size: 13px;
  font-weight: 600;
  color: #1a6b54;
}
.answer-card-group-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 12px;
  border-radius: 2px;
  background: #30B08F;
}
.answer-card-numbers {
  display: flex;
  flex-wrap: wrap;
  padding-bottom: 4px;
}

/* 题号按钮：统一尺寸、圆角、悬停反馈 */
.answer-card-numbers .el-button {
  width: 34px;
  min-width: 34px;
  height: 30px;
  line-height: 30px;
  padding: 0;
  margin: 0 8px 8px 0 !important;
  border: 1px solid #d6ede2;
  border-radius: 8px;
  font-weight: 600;
  transition: all .2s;
  color: #3c4842;
}
.answer-card-numbers .el-button.question-noanswer:hover {
  border-color: #30B08F;
  background-color: #f8fcf9;
  color: #1a6b54;
}
.answer-card-numbers .el-button.question-answer {
  border-color: #30B08F;
  background-color: #e8f5f0;
  color: #1a6b54;
  box-shadow: 0 1px 4px rgba(48, 176, 143, 0.18);
}
/* 答卷明细页：错题题号显示红色 */
.answer-card-numbers .el-button.question-wrong {
  border-color: #f56c6c;
  background-color: #fef0f0;
  color: #f56c6c;
  box-shadow: 0 1px 4px rgba(245, 108, 108, 0.18);
}
.answer-card-numbers .el-button:active {
  transform: translateY(0);
}
.answer-card-numbers .el-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 10px rgba(48, 176, 143, 0.3);
}
.answer-card-numbers .el-button.question-active {
  border-color: #30B08F;
  background-color: #30B08F;
  color: #fff;
  box-shadow: 0 0 0 3px rgba(48, 176, 143, 0.18);
}

/* 底部：由父页面通过 footer 插槽自定义（倒计时/提交按钮等） */
.answer-card-footer {
  padding: 12px 16px 16px;
  border-top: 1px solid #eef2f0;
  background: #f5faf8;
  text-align: center;
}
</style>
