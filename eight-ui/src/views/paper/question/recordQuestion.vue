<template>
  <div class="question">
    <!-- ===== 单选题：考生所选显示在题干后方括号内，选中行整行高亮 ===== -->
    <div v-if="questionType=='0'||questionType=='11'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-stem-blank">（<em>{{ pickedLetters(question.options) || '　' }}</em>）</span>
      <span class="q-title">({{question.score}}分)</span>
      <div class="q-content">
          <span :key="index" v-for="(option,index) in question.options" class="q-item-contain"
                :class="{ 'is-selected': option.answerFlag }">
            <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
            <span v-html="safe(option.content)" class="q-option-content"></span>
          </span>
      </div>
      <div class="record-meta">
        <div class="record-meta-row">
          <span class="record-meta-label">结果：</span>
          <span class="record-meta-value">
            <dict-tag :options="dict.type.answer_correct" :value="question.correct"/>
          </span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">得分：</span>
          <span class="record-meta-value score">{{question.examineeScore}}</span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">正确答案：</span>
          <span class="record-meta-value answer">{{question.answer}}</span>
        </div>
        <div class="record-meta-row" v-if="question.explain">
          <span class="record-meta-label">解析：</span>
          <span class="record-meta-value">
            <span v-html="safe(question.explain)" class="q-option-explain"></span>
          </span>
        </div>
      </div>
    </div>

    <!-- ===== 多选题 / 不定项：选中整行高亮 ===== -->
    <div v-else-if="questionType=='1'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div class="q-content">
          <span :key="index" v-for="(option,index) in question.options" class="q-item-contain"
                :class="{ 'is-selected': option.answerFlag }">
            <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
            <span v-html="safe(option.content)" class="q-option-content"></span>
          </span>
      </div>
      <div class="record-meta">
        <div class="record-meta-row">
          <span class="record-meta-label">结果：</span>
          <span class="record-meta-value">
            <dict-tag :options="dict.type.answer_correct" :value="question.correct"/>
          </span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">得分：</span>
          <span class="record-meta-value score">{{question.examineeScore}}</span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">正确答案：</span>
          <span class="record-meta-value answer">{{question.answer}}</span>
        </div>
        <div class="record-meta-row" v-if="question.explain">
          <span class="record-meta-label">解析：</span>
          <span class="record-meta-value">
            <span v-html="safe(question.explain)" class="q-option-explain"></span>
          </span>
        </div>
      </div>
    </div>

    <!-- ===== 填空 / 简答 ===== -->
    <div v-else-if="questionType>='2'&&questionType<='6'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div class="record-meta">
        <div class="record-meta-row">
          <span class="record-meta-label">答题结果：</span>
          <span class="record-meta-value">
            <span :key="index" v-for="(answer,index) in question.answers" class="record-answer-line">
              <span class="record-badge-num">{{index+1}}</span>
              <span v-html="safe(answer.examineeAnswer)"></span>
              <span class="record-sub-score">(得分:{{answer.examineeScore}})</span>
            </span>
          </span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">正确答案：</span>
          <span class="record-meta-value answer">
            <span :key="index" v-for="(answer,index) in question.answers" class="record-answer-line">
              <span class="record-badge-num">{{index+1}}</span>
              <span v-html="safe(answer.answer)"></span>
              <span class="record-sub-score">(分值:{{answer.score}})</span>
            </span>
          </span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">得分：</span>
          <span class="record-meta-value score">{{question.examineeScore}}</span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">结果：</span>
          <span class="record-meta-value">
            <dict-tag :options="dict.type.answer_correct" :value="question.correct"/>
          </span>
        </div>
        <div class="record-meta-row" v-if="question.explain">
          <span class="record-meta-label">解析：</span>
          <span class="record-meta-value">
            <span v-html="safe(question.explain)" class="q-option-explain"></span>
          </span>
        </div>
      </div>
    </div>

    <!-- ===== 配伍题 ===== -->
    <div v-else-if="questionType=='7'" >
      <!-- B1 共用备选答案：灰底参考区块 -->
      <div class="q-b1-options">
        <div class="q-b1-options-header">共用备选答案</div>
        <div v-for="(option,index) in question.options" :key="index" class="q-b1-option">
          <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
          <span v-html="safe(option.content)" class="q-option-content"></span>
        </div>
      </div>
      <div  :key="index"  v-for="(choice,index) in question.choices" class="record-sub-group">
        <div class="record-sub-title">
          <span class="record-sub-num">{{index+1}}</span>
          <span v-html="safe(choice.title)"/>
          <span class="q-stem-blank">（<em>{{ choice.examineeAnswer || '　' }}</em>）</span>
          <span class="q-title">({{choice.score}}分)</span>
        </div>
        <div class="record-meta">
          <div class="record-meta-row">
            <span class="record-meta-label">结果：</span>
            <span class="record-meta-value">
              <dict-tag :options="dict.type.answer_correct" :value="choice.correct"/>
            </span>
          </div>
          <div class="record-meta-row">
            <span class="record-meta-label">小题得分：</span>
            <span class="record-meta-value score">{{choice.examineeScore}}</span>
          </div>
          <div class="record-meta-row">
            <span class="record-meta-label">正确答案：</span>
            <span class="record-meta-value answer">{{choice.answer}}</span>
          </div>
          <div class="record-meta-row" v-if="choice.explain">
            <span class="record-meta-label">解析：</span>
            <span class="record-meta-value">
              <span v-html="safe(choice.explain)" class="q-option-explain"></span>
            </span>
          </div>
        </div>
      </div>
      <div class="record-meta">
        <div class="record-meta-row">
          <span class="record-meta-label">总得分：</span>
          <span class="record-meta-value score">{{question.examineeScore}}</span>
        </div>
      </div>
    </div>

    <!-- ===== 案例分析 / 病例串 ===== -->
    <div v-else-if="questionType=='8'||questionType=='9'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div :key="index" v-for="(subQuestion,index) in question.questions" class="q-content record-sub-group">
          <div class="record-sub-title">
            <span class="record-sub-num">{{index+1}}</span>
            <span v-html="safe(subQuestion.title)" class="question-sub-title"/>
            <span class="q-stem-blank">（<em>{{ pickedLetters(subQuestion.options) || '　' }}</em>）</span>
            <span class="q-title">({{subQuestion.score}}分)</span>
          </div>
          <div>
            <span  class="q-item-contain" :key="option.seqCode"  v-for="option in subQuestion.options"
                   :class="{ 'is-selected': option.answerFlag }">
              <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
              <span v-html="safe(option.content)" class="q-option-content"></span>
            </span>
          </div>
          <div class="record-meta">
            <div class="record-meta-row">
              <span class="record-meta-label">结果：</span>
              <span class="record-meta-value">
                <dict-tag :options="dict.type.answer_correct" :value="subQuestion.correct"/>
              </span>
            </div>
            <div class="record-meta-row">
              <span class="record-meta-label">小题得分：</span>
              <span class="record-meta-value score">{{subQuestion.examineeScore}}</span>
            </div>
            <div class="record-meta-row">
              <span class="record-meta-label">正确答案：</span>
              <span class="record-meta-value answer">{{subQuestion.answer}}</span>
            </div>
            <div class="record-meta-row" v-if="subQuestion.explain">
              <span class="record-meta-label">解析：</span>
              <span class="record-meta-value">
                <span v-html="safe(subQuestion.explain)" class="q-option-explain"></span>
              </span>
            </div>
          </div>
      </div>
      <div class="record-meta">
        <div class="record-meta-row">
          <span class="record-meta-label">总得分：</span>
          <span class="record-meta-value score">{{question.examineeScore}}</span>
        </div>
      </div>
    </div>

    <!-- ===== 判断题 ===== -->
    <div v-else-if="questionType=='10'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div class="record-meta">
        <div class="record-meta-row">
          <span class="record-meta-label">答题结果：</span>
          <span class="record-meta-value">
            <el-radio-group v-model="question.answerFlag" disabled>
              <el-radio label="1">正确</el-radio>
              <el-radio label="0">错误</el-radio>
            </el-radio-group>
          </span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">结果：</span>
          <span class="record-meta-value">
            <dict-tag :options="dict.type.answer_correct" :value="question.correct"/>
          </span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">得分：</span>
          <span class="record-meta-value score">{{question.examineeScore}}</span>
        </div>
        <div class="record-meta-row">
          <span class="record-meta-label">正确答案：</span>
          <span class="record-meta-value answer">{{question.answer}}</span>
        </div>
        <div class="record-meta-row" v-if="question.explain">
          <span class="record-meta-label">解析：</span>
          <span class="record-meta-value">
            <span v-html="safe(question.explain)" class="q-option-explain"></span>
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { safeHtml } from '@/utils/safeHtml'

export default {
  name: 'recordQuestion',
  dicts: ['answer_correct'],
  props: {
    question: {
      type: Object,
      default: function () {
        return {}
      }
    },
    questionType: {
      type: String,
      default: 0
    }
  },
  methods: {
    safe(html) {
      return safeHtml(html)
    },
    // 选项组中考生所选字母（用于题干/小题干后方括号展示，如 A / AC）
    pickedLetters(options) {
      return (options || []).filter(o => o.answerFlag).map(o => o.seqCode).join('')
    }
  }
}
</script>

<style scoped>
/* ========== 题干 ========== */
.q-title {
  color: #3c4842;
  font-size: 14px;
  line-height: 2;
}

/* 题干/小题干后方的作答括号：括号内显示考生所选字母 */
.q-stem-blank {
  margin-left: 6px;
  color: #1a6b54;
  font-size: 14px;
  font-weight: 600;
  line-height: 2;

  em {
    display: inline-block;
    min-width: 1.2em;
    font-style: normal;
    text-align: center;
    color: #30B08F;
  }
}

.question-sub-title {
  color: #4a5550;
  font-weight: 500;
}

/* ========== 选项区 ========== */
.q-content {
  margin-top: 6px;
}

.q-item-contain {
  display: flex;
  align-items: flex-start;
  margin-top: 8px;
  margin-bottom: 6px;
  padding: 8px 12px;
  border-radius: 8px;
  transition: background-color .2s;

  /* 考生所选选项：文字呈主题绿色加粗，无外框无背景 */
  &.is-selected {
    .q-option-seqCode,
    .q-option-content {
      color: #30B08F;
      font-weight: 600;
    }
  }
}

/* 选项字母：纯文字编号，不再使用圆形徽章 */
.q-option-seqCode {
  flex-shrink: 0;
  margin-right: 6px;
  padding-top: 3px;
  color: #1a6b54;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.8;
}

/* 多选题静态方框：考生所选时绿色填充并打白色对勾 */
.q-choice-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 16px;
  height: 16px;
  margin-top: 4px;
  margin-right: 8px;
  border: 1px solid #c9e3d8;
  border-radius: 4px;
  background: #fff;
  color: #fff;
  font-size: 12px;
  line-height: 1;
  transition: background-color .2s, border-color .2s;
}

.q-option-content {
  flex: 1;
  color: #3c4842;
  font-size: 14px;
  line-height: 1.8;
  padding-top: 3px;
}

/* ========== 判分行（核心修复：不依赖 el-form） ========== */
.record-meta {
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px dashed #e8edea;
}

.record-meta-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 8px;
  font-size: 13px;
  line-height: 1.8;
}

.record-meta-label {
  flex-shrink: 0;
  width: 80px;
  font-weight: 500;
  color: #6b7a72;
}

.record-meta-value {
  flex: 1;
  color: #3c4842;
  min-width: 0;

  &.score {
    font-weight: 700;
    color: #1a6b54;
    font-size: 14px;
  }

  &.answer {
    color: #1a6b54;
    font-weight: 600;
  }
}

/* 填空/简答 答题结果行 */
.record-answer-line {
  display: block;
  margin-bottom: 4px;
}

.record-badge-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #e8f5f0;
  color: #1a6b54;
  font-size: 12px;
  font-weight: 600;
  margin-right: 6px;
}

.record-sub-score {
  color: #8a9790;
  font-size: 12px;
  margin-left: 4px;
}

/* B1 共用备选答案：灰底参考区块 */
.q-b1-options {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px 16px;
  margin-bottom: 12px;

  .q-b1-options-header {
    font-size: 13px;
    font-weight: 600;
    color: #909399;
    margin-bottom: 6px;
  }

  .q-b1-option {
    display: flex;
    align-items: flex-start;
    padding: 3px 0;
    line-height: 1.8;
  }
}

/* 子题分组（配伍题、病例串） */
.record-sub-group {
  margin-top: 10px;
  padding: 10px 12px;
  background: #fafcfb;
  border-radius: 8px;
  border: 1px solid #eef2f0;
}

.record-sub-title {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 8px;
  font-size: 14px;
  color: #3c4842;
  line-height: 1.8;
}

.record-sub-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #30B08F;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

/* 解析 */
.q-option-explain {
  display: inline-block;
  padding: 8px 14px;
  background: #f5faf8;
  border-left: 3px solid #30B08F;
  border-radius: 4px;
  font-size: 13px;
  color: #4a5550;
  line-height: 1.8;
  white-space: pre-wrap;
}

/* ========== radio 美化 ========== */
::v-deep .el-radio {
  margin-right: 20px;

  &.is-checked {
    .el-radio__label {
      color: #1a6b54;
      font-weight: 500;
    }
  }
}

::v-deep .el-radio-group {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 4px 14px;

  .el-radio { margin-right: 0; }
}
</style>
