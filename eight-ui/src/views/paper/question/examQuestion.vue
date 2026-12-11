<template>
  <div class="question">
    <!-- 单选题：选项无选择框，点击整行作答，题干后方括号内显示所选字母 -->
    <div v-if="questionType=='0'||questionType=='11'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-stem-blank">（<em>{{ pickedLetters(question.options) || '　' }}</em>）</span>
      <span class="q-title">({{question.score}}分)</span>
      <div v-if="!question.options || question.options.length===0" class="q-option-missing">该题选项数据缺失，无法作答，请联系管理员</div>
      <div class="q-content q-options-grid" v-else>
        <div :key="option.seqCode" v-for="option in question.options" class="q-item-contain q-option-row"
             :class="{ 'is-selected': option.answerFlag }" @click="chooseOption(question.options, option)">
          <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
          <span v-html="safe(option.content)" class="q-option-content"></span>
        </div>
      </div>
    </div>
    <!-- 多选题：无选择框，点击整行切换选中，选中整行高亮 -->
    <div v-else-if="questionType=='1'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div v-if="!question.options || question.options.length===0" class="q-option-missing">该题选项数据缺失，无法作答，请联系管理员</div>
      <div class="q-content q-options-grid" v-else>
        <div :key="option.seqCode" v-for="option in question.options" class="q-item-contain q-option-row"
             :class="{ 'is-selected': option.answerFlag }" @click="toggleOption(option)">
          <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
          <span v-html="safe(option.content)" class="q-option-content"></span>
        </div>
      </div>
    </div>
    <div v-else-if="questionType=='2'" >
      <span v-if="hasBlank" class="q-title blank-stem">
        <template v-for="(segment,index) in titleSegments">
          <span v-if="!segment.blank" :key="'text'+index" v-html="segment.html"></span>
          <el-input
            v-else
            :key="'blank'+index"
            v-model="question.answers[segment.index].examineeAnswer"
            size="mini"
            class="blank-input"
            placeholder="请填写"
            clearable
          />
        </template>
      </span>
      <span v-else class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div v-if="!hasBlank">
        <div>
            <span :key="index" v-for="(answer,index) in question.answers" class="q-item-contain">
              <span class="q-option-seqCode">{{(index+1)+'、'}}</span>
              <span>
                <el-input type="textarea" v-model="answer.examineeAnswer" class="question-option-content-input"/>
                <br/>
              </span>
              <br/>
            </span>
        </div>
      </div>
    </div>
    <div v-else-if="questionType>='3'&&questionType<='6'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div>
        <div>
            <span :key="index" v-for="(answer,index) in question.answers" class="q-item-contain">
              <span class="q-option-seqCode">{{(index+1)+'、'}}</span>
              <span>
                <el-input type="textarea" v-model="answer.examineeAnswer" class="question-option-content-input"/>
                <br/>
              </span>
              <br/>
            </span>
        </div>
      </div>
    </div>
    <div v-else-if="questionType=='7'" >
      <!-- B1 共用备选答案：灰底参考区块，与可点击作答区视觉区分，避免干扰 -->
      <div class="q-b1-options">
        <div class="q-b1-options-header">共用备选答案</div>
        <div v-for="(option,index) in question.options" :key="index" class="q-b1-option">
          <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
          <span v-html="safe(option.content)" class="q-option-content"></span>
        </div>
      </div>
      <div :key="index" v-for="(choice,index) in question.choices" class="q-sub-block">
        <div class="q-sub-title-line">
          <span class="q-sub-seq">{{(index+1)+'、'}}</span>
          <span class="question-sub-title" v-html="safe(stripSubNo(choice.title, index))"/>
          <span class="q-title">({{choice.score}}分)</span>
        </div>
        <!-- B1 小题作答：方框选项，选中后框内打勾并整块高亮 -->
        <div class="q-b1-answers">
          <div v-for="option in question.options" :key="option.seqCode" class="q-b1-choice"
               :class="{ 'is-picked': choice.examineeAnswer === option.seqCode }"
               @click="chooseSeqCode(choice, option.seqCode)">
            <span class="q-choice-box"><i v-if="choice.examineeAnswer === option.seqCode" class="el-icon-check"></i></span>
            <span class="q-choice-seq">{{option.seqCode}}</span>
          </div>
        </div>
      </div>
    </div>
    <div v-else-if="questionType=='8'||questionType=='9'" >
      <!-- A3/A4：一屏一题只渲染当前小题（共用总题干由考试页固定展示）；未拆分时按小题依次渲染 -->
      <div v-if="displaySubs.length===0" class="q-option-missing">该题小题数据缺失，无法作答，请联系管理员</div>
      <div v-for="entry in displaySubs" :key="entry.index" class="q-sub-block">
        <div class="q-sub-title-line">
          <span class="q-sub-seq">{{(entry.index+1)+'、'}}</span>
          <span class="question-sub-title" v-html="safe(entry.data.title)"/>
          <span class="q-stem-blank">（<em>{{ pickedLetters(entry.data.options) || '　' }}</em>）</span>
          <span class="q-title">({{entry.data.score}}分)</span>
          <el-tag v-if="subIsMulti(entry.data)" size="mini" type="warning" class="q-multi-tag">多选</el-tag>
        </div>
        <div v-if="!entry.data.options || entry.data.options.length===0" class="q-option-missing">该小题选项数据缺失，无法作答，请联系管理员</div>
        <div class="q-options-grid" v-else>
          <!-- A3/A4 小题：选项无选择框，点击整行作答，小题干后方括号内显示所选字母 -->
          <div :key="option.seqCode" v-for="option in entry.data.options" class="q-item-contain q-option-row"
               :class="{ 'is-selected': option.answerFlag }" @click="clickSubOption(entry.data, option)">
            <span class="q-option-seqCode">{{option.seqCode+'、'}}</span>
            <span v-html="safe(option.content)" class="q-option-content"></span>
          </div>
        </div>
      </div>
    </div>
    <div v-else-if="questionType=='10'" >
      <span class="q-title" v-html="safe(question.title)"/>
      <span class="q-title">({{question.score}}分)</span>
      <div>
        <el-form-item label="答案" >
              <el-radio-group v-model="question.answerFlag">
                <el-radio label="1">是</el-radio>
                <el-radio label="0">否</el-radio>
              </el-radio-group>
        </el-form-item>
      </div>
    </div>
  </div>

</template>

<script>
import { safeHtml } from '@/utils/safeHtml'

export default {
  name: 'examQuestion',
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
    },
    // A3/A4 组合题当前作答的小题（一屏一题）；为空时整题渲染
    sub: {
      type: Object,
      default: null
    },
    // 当前小题在组合题中的下标（从 0 开始）
    subIndex: {
      type: Number,
      default: 0
    }
  },
  computed: {
    // A3/A4 需要渲染的小题：一屏一题时只渲染传入的当前小题；未拆分时依次渲染全部小题
    displaySubs() {
      if (this.sub) {
        return [{ index: this.subIndex, data: this.sub }]
      }
      return (this.question.questions || []).map((data, index) => ({ index: index, data: data }))
    },
    // 题干中填空标志（连续2个及以上下划线）的数量
    blankCount() {
      const matched = (this.question.title || '').match(/_{2,}/g)
      return matched ? matched.length : 0
    },
    // 是否为「题干内联作答」的填空题：题型为填空且题干中确实留了空
    hasBlank() {
      return this.questionType == '2' && this.blankCount > 0
    },
    // 按填空标志把题干切成文本片段与空的交替序列
    titleSegments() {
      const segments = []
      const parts = (this.question.title || '').split(/(_{2,})/)
      let blankIndex = 0
      parts.forEach(part => {
        if (/^_{2,}$/.test(part)) {
          segments.push({ blank: true, index: blankIndex++ })
        } else if (part !== '') {
          segments.push({ blank: false, html: this.safe(part) })
        }
      })
      return segments
    }
  },
  watch: {
    // 按题干空数补齐答案条目，保证每个空都有对应的作答输入框（试题切换时重新对齐）
    question: {
      immediate: true,
      handler() {
        this.ensureBlankAnswers()
      }
    }
  },
  methods: {
    // 题干/选项来自题库富文本，渲染前统一清洗，避免 XSS
    safe(html) {
      return safeHtml(html)
    },
    // 剥掉小题题干开头人工录入的题号（如 "1."、"1、"、"(1)"），避免与外层自动序号重复；
    // 仅当题干开头的编号与当前小题序号一致时才剥掉，防止误删正文里的数字
    stripSubNo(title, index) {
      const n = index + 1
      const reg = new RegExp('^\\s*(?:[（(]\\s*' + n + '\\s*[)）]|' + n + '\\s*[、.．:：])\\s*')
      return (title || '').replace(reg, '')
    },
    // 判定小题是否按多选作答：题型9(A3/A4多选)恒为多选；
    // 题型8(A3/A4单选)中混入的多选小题由后端下发 multi 标记识别
    subIsMulti(subData) {
      if (String(this.questionType) === '9') {
        return true
      }
      return !!(subData && subData.multi === true)
    },
    // 选项组中已选中的字母（用于题干后方括号展示，如 A / AC）
    pickedLetters(options) {
      return (options || []).filter(o => o.answerFlag).map(o => o.seqCode).join('')
    },
    // 单选题：点击整行选中（同组互斥；已选中时再点保持不变，避免误点清空答案）
    chooseOption(options, option) {
      if (option.answerFlag) {
        return
      }
      options.forEach(o => { o.answerFlag = false })
      this.$set(option, 'answerFlag', true)
    },
    // 多选题：点击整行切换选中状态
    toggleOption(option) {
      this.$set(option, 'answerFlag', !option.answerFlag)
    },
    // A3/A4 小题选项：多选小题切换选中，单选小题同组互斥
    clickSubOption(choice, option) {
      if (this.subIsMulti(choice)) {
        this.$set(option, 'answerFlag', !option.answerFlag)
      } else {
        this.chooseOption(choice.options, option)
      }
    },
    // B1 配伍题：点击方框选项即记入该小题答案（单选，重复点击保持不变）
    chooseSeqCode(choice, seqCode) {
      this.$set(choice, 'examineeAnswer', seqCode)
    },
    // 题干为空时按空的数量补齐答案条目，并把作答字段初始化为空串，
    // 避免考生未作答的空在提交时丢失字段导致后端判分异常
    ensureBlankAnswers() {
      if (!this.hasBlank) {
        return
      }
      if (!Array.isArray(this.question.answers)) {
        this.$set(this.question, 'answers', [])
      }
      while (this.question.answers.length < this.blankCount) {
        this.question.answers.push({
          seqCode: (this.question.answers.length + 1) + '',
          answer: '',
          examineeAnswer: ''
        })
      }
      this.question.answers.forEach(answer => {
        if (answer.examineeAnswer == null) {
          this.$set(answer, 'examineeAnswer', '')
        }
      })
    }
  }
}
</script>

<style scoped>
/* ========== 题干文字 ========== */
.q-title {
  color: #3c4842;
  font-size: 14px;
  line-height: 2;
}

/* 题干/小题干后方的作答括号：括号内显示所选选项字母 */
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

/* ========== 选项容器 ========== */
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
  cursor: pointer;

  &:hover {
    background-color: #f8fcf9;
  }

  /* 选中选项：仅文字（字母 + 内容）呈主题绿色加粗，无外框无背景 */
  &.is-selected {
    .q-option-seqCode,
    .q-option-content {
      color: #30B08F;
      font-weight: 600;
    }
  }
}

/* ========== 选项两列排布（一行最多两个） ========== */
/* ========== 选项数据缺失提示 ========== */
.q-option-missing {
  margin-top: 6px;
  padding: 8px 12px;
  background: #fdf6ec;
  border: 1px solid #faecd8;
  border-radius: 4px;
  color: #e6a23c;
  font-size: 13px;
}

.q-options-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;

  > .q-item-contain {
    flex: 0 0 calc(50% - 8px);
    box-sizing: border-box;
    margin-top: 4px;
    margin-bottom: 4px;
    min-width: 0; /* 防止长文本撑破列宽 */
  }
}

/* ========== 选项字母（纯文字，不再使用圆形徽章） ========== */
.q-option-seqCode {
  flex-shrink: 0;
  margin-right: 6px;
  padding-top: 3px;
  color: #1a6b54;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.8;
}

.q-option-content {
  flex: 1;
  color: #3c4842;
  font-size: 14px;
  line-height: 1.8;
  padding-top: 3px;
}

/* ========== 整行可点击：复选框包含字母与选项内容 ========== */
.q-option-row {
  cursor: pointer;
}

/* 方框选择框常显：选中后绿色填充并打白色对勾 */
::v-deep .q-option-box {
  display: flex;
  align-items: flex-start;
  width: 100%;
  margin-right: 0;

  .el-checkbox__input {
    margin-top: 4px;
    margin-right: 8px;
  }

  .el-checkbox__inner {
    width: 16px;
    height: 16px;
    border-radius: 4px;
    border-color: #c9e3d8;
    transition: background-color .2s, border-color .2s;
  }

  .el-checkbox__inner::after {
    left: 4px;
    top: 2px;
    height: 8px;
  }

  .el-checkbox__inner:hover {
    border-color: #30B08F;
  }

  .el-checkbox__input.is-checked .el-checkbox__inner {
    background-color: #30B08F;
    border-color: #30B08F;
  }

  .el-checkbox__label {
    display: flex;
    align-items: flex-start;
    width: 100%;
    padding-left: 0;
    white-space: normal;
    line-height: 1.8;
    font-size: 14px;
    color: #3c4842;
  }
}

/* 富文本选项内图片不撑破两列布局 */
::v-deep .q-option-box .el-checkbox__label img {
  max-width: 100%;
}

/* ========== A3/A4 小题块 ========== */
.q-sub-block {
  margin-top: 10px;
}

.q-sub-title-line {
  margin-bottom: 4px;
  line-height: 2;
}

.q-sub-seq {
  font-weight: 600;
  color: #3c4842;
}

.q-multi-tag {
  margin-left: 8px;
  vertical-align: middle;
}

/* ========== B1 共用备选答案：灰底参考区块 ========== */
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

/* ========== B1 配伍题：方框选项作答 ========== */
.q-b1-answers {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.q-b1-choice {
  display: inline-flex;
  align-items: center;
  padding: 6px 16px 6px 10px;
  border: 1px solid #d6ede2;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: background-color .2s, border-color .2s;

  &:hover {
    border-color: #30B08F;
    background: #f8fcf9;
  }

  &.is-picked {
    border-color: #30B08F;
    background: #eef9f4;

    .q-choice-seq {
      color: #1a6b54;
    }
  }
}

.q-b1-choice.is-picked .q-choice-box {
  background: #30B08F;
  border-color: #30B08F;
}

.q-choice-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 16px;
  height: 16px;
  margin-right: 8px;
  border: 1px solid #c9e3d8;
  border-radius: 4px;
  background: #fff;
  color: #fff;
  font-size: 12px;
  line-height: 1;
  transition: background-color .2s, border-color .2s;
}

.q-choice-seq {
  color: #3c4842;
  font-size: 14px;
  font-weight: 600;
  line-height: 1;
}

/* ========== textarea 作答区域 ========== */
.question-option-content-input {
  margin-left: 0;
  margin-right: 0;
  width: 100%;
  max-width: 600px;

  ::v-deep .el-textarea__inner {
    border-radius: 8px;
    border-color: #d6ede2;
    transition: border-color .2s, box-shadow .2s;

    &:focus {
      border-color: #30B08F;
      box-shadow: 0 0 0 2px rgba(48, 176, 143, 0.1);
    }
  }
}

/* ========== 子题标题（病例分析/配伍题） ========== */
.question-sub-title {
  color: #4a5550;
  font-weight: 500;
}

/* ========== 判断题 radio 美化 ========== */
::v-deep .el-radio {
  margin-right: 20px;

  .el-radio__inner {
    transition: background-color .2s, border-color .2s, transform .2s;
  }

  &.is-checked {
    .el-radio__inner {
      transform: scale(1.1);
    }

    .el-radio__label {
      color: #1a6b54;
      font-weight: 500;
    }
  }
}

/* ========== 单选 radio 组（配伍题） ========== */
::v-deep .el-radio-group {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 4px 14px;

  .el-radio {
    margin-right: 0;
  }
}

/* ========== 题干内联填空输入框 ========== */
.blank-input {
  width: 120px;
  vertical-align: middle;
  margin: 0 2px;
}

.blank-input ::v-deep .el-input__inner {
  text-align: center;
  padding: 0 6px;
  border-radius: 6px;
  border-color: #d6ede2;
}

.blank-stem {
  line-height: 32px;
}
</style>
