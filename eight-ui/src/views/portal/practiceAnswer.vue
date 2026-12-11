<template>
  <div class="practice-answer" v-loading="loading">
    <div class="pa-header">
      <el-button icon="el-icon-back" size="small" @click="goBack">返回</el-button>
      <span class="pa-progress">第 {{ currentIndex + 1 }} / {{ questionList.length }} 题</span>
      <el-tag size="small" :type="resultTag" class="pa-result">{{ resultText }}</el-tag>
    </div>

    <el-empty v-if="!loading && questionList.length === 0" description="没有符合条件的试题"></el-empty>

    <div v-if="questionList.length > 0 && currentQuestion" class="pa-body">
      <el-card shadow="never" class="question-card">
        <div slot="header" class="q-card-header">
          <el-tag size="small" type="info">{{ typeName(currentQuestion.questionType) }}</el-tag>
          <span class="q-repo"><i class="el-icon-collection-tag"></i> {{ repoPath }}</span>
          <el-rate :value="currentQuestion.level" :max="3" disabled size="small" class="q-level" />
        </div>

        <!-- 题干（B1题的标题即共用选项汇总，由下方共用备选答案区块展示，避免重复）；
             单选题题干后方括号内显示所选字母 -->
        <div v-if="currentQuestion.questionType !== '7'" class="q-title">
          <span v-html="safe(currentQuestion.title)"></span>
          <span v-if="['0', '11'].includes(currentQuestion.questionType)" class="q-stem-blank">（<em>{{ userChoice || '　' }}</em>）</span>
        </div>

        <!-- 单选题 type=0/11（无选择框，点击整行作答，选中整行高亮） -->
        <div v-if="['0', '11'].includes(currentQuestion.questionType)" class="q-options">
          <div v-for="option in currentQuestion.options" :key="option.seqCode" class="q-option"
               :class="{ 'is-selected': userChoice === option.seqCode, 'is-disabled': submitted }"
               @click="chooseSingle(option.seqCode)">
            <span class="q-opt-seq">{{ option.seqCode }}、</span>
            <span class="q-opt-content" v-html="safe(option.content)"></span>
          </div>
        </div>

        <!-- 多选题 type=1（无选择框，点击整行切换选中，选中整行高亮） -->
        <div v-else-if="currentQuestion.questionType === '1'" class="q-options">
          <div v-for="option in currentQuestion.options" :key="option.seqCode" class="q-option"
               :class="{ 'is-selected': userMulti.includes(option.seqCode), 'is-disabled': submitted }"
               @click="toggleMulti(userMulti, option.seqCode)">
            <span class="q-opt-seq">{{ option.seqCode }}、</span>
            <span class="q-opt-content" v-html="safe(option.content)"></span>
          </div>
        </div>

        <!-- 判断题 type=10 -->
        <div v-else-if="currentQuestion.questionType === '10'" class="q-tf">
          <el-radio-group v-model="userTrueFalse" :disabled="submitted">
            <el-radio label="1">正确</el-radio>
            <el-radio label="0">错误</el-radio>
          </el-radio-group>
        </div>

        <!-- 填空题 type=2-6 -->
        <div v-else-if="['2','3','4','5','6'].includes(currentQuestion.questionType)" class="q-fill">
          <el-input
            v-for="(answer, idx) in currentQuestion.answers"
            :key="idx"
            v-model="userFill[idx]"
            type="textarea"
            :rows="2"
            :disabled="submitted"
            :placeholder="'第 ' + (idx + 1) + ' 空'"
            style="margin-bottom: 8px;"
          />
        </div>

        <!-- B1题 type=7（共用备选答案，逐小题单选作答） -->
        <div v-else-if="currentQuestion.questionType === '7'" class="q-b1">
          <div class="q-b1-options">
            <div class="q-b1-options-header">共用备选答案</div>
            <div v-for="option in currentQuestion.options" :key="option.seqCode" class="q-b1-option">
              <span class="q-opt-seq">{{ option.seqCode }}、</span>
              <span class="q-opt-content" v-html="safe(option.content)"></span>
            </div>
          </div>
          <div v-for="(choice, idx) in currentQuestion.choices" :key="idx" class="q-sub-item">
            <div class="q-sub-title-line">
              <span class="q-sub-seq">{{ idx + 1 }}、</span>
              <span class="q-sub-title" v-html="safe(stripSubNo(choice.title, idx))"></span>
            </div>
            <!-- B1 小题作答：方框选项，选中后框内打勾并整块高亮 -->
            <div class="q-b1-answers">
              <div v-for="option in currentQuestion.options" :key="option.seqCode" class="q-b1-choice"
                   :class="{ 'is-picked': userB1[idx] === option.seqCode, 'is-disabled': submitted }"
                   @click="chooseB1(idx, option.seqCode)">
                <span class="q-choice-box"><i v-if="userB1[idx] === option.seqCode" class="el-icon-check"></i></span>
                <span class="q-choice-seq">{{ option.seqCode }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- A3A4题 type=8/9（逐小题作答；组内正确答案数>1的小题按多选渲染，兼容单选题组中混入多选小题的情况） -->
        <div v-else-if="currentQuestion.questionType === '8' || currentQuestion.questionType === '9'" class="q-a3">
          <div v-for="(sub, idx) in currentQuestion.questions" :key="idx" class="q-sub-item">
            <div class="q-sub-title-line">
              <span class="q-sub-seq">{{ idx + 1 }}、</span>
              <span class="q-sub-title" v-html="safe(sub.title)"></span>
              <span class="q-stem-blank">（<em>{{ subPickedLetters(idx) || '　' }}</em>）</span>
              <el-tag v-if="currentQuestion.questionType === '9' || isMultiSub(sub)" size="mini" type="warning" class="q-multi-tag">多选</el-tag>
            </div>
            <div v-if="currentQuestion.questionType === '9' || isMultiSub(sub)" class="q-options">
              <div v-for="option in sub.options" :key="option.seqCode" class="q-option"
                   :class="{ 'is-selected': userA3Multi[idx].includes(option.seqCode), 'is-disabled': submitted }"
                   @click="toggleMulti(userA3Multi[idx], option.seqCode)">
                <span class="q-opt-seq">{{ option.seqCode }}、</span>
                <span class="q-opt-content" v-html="safe(option.content)"></span>
              </div>
            </div>
            <div v-else class="q-options">
              <div v-for="option in sub.options" :key="option.seqCode" class="q-option"
                   :class="{ 'is-selected': userA3Single[idx] === option.seqCode, 'is-disabled': submitted }"
                   @click="chooseA3Single(idx, option.seqCode)">
                <span class="q-opt-seq">{{ option.seqCode }}、</span>
                <span class="q-opt-content" v-html="safe(option.content)"></span>
              </div>
            </div>
          </div>
        </div>

        <!-- 提交结果 + 答案解析（可点击「隐藏答案」收起） -->
        <div v-if="submitted && showAnswer" class="q-result-block">
          <div v-if="isChoice || currentQuestion.questionType === '10'" class="q-answer-line">
            <span class="q-label">正确答案：</span>
            <span class="q-answer">{{ correctText }}</span>
          </div>
          <!-- B1：逐小题展示正确答案 -->
          <template v-if="currentQuestion.questionType === '7'">
            <div v-for="(choice, idx) in currentQuestion.choices" :key="'ans'+idx" class="q-answer-line">
              <span class="q-label">第 {{ idx + 1 }} 题答案：</span>
              <span class="q-answer">{{ choice.answer }}</span>
              <span v-if="choice.explain" class="q-sub-explain">解析：{{ choice.explain }}</span>
            </div>
          </template>
          <!-- A3A4：逐小题展示正确答案 -->
          <template v-if="currentQuestion.questionType === '8' || currentQuestion.questionType === '9'">
            <div v-for="(sub, idx) in currentQuestion.questions" :key="'ans'+idx" class="q-answer-line">
              <span class="q-label">第 {{ idx + 1 }} 题答案：</span>
              <span class="q-answer">{{ subCorrectText(sub) }}</span>
              <span v-if="sub.explain" class="q-sub-explain">解析：{{ sub.explain }}</span>
            </div>
          </template>
          <div v-if="currentQuestion.explain" class="q-explain-line">
            <span class="q-label">解析：</span><span v-html="safe(currentQuestion.explain)"></span>
          </div>
        </div>

        <div class="q-action">
          <el-button v-if="!submitted" type="primary" size="small" @click="submitAnswer">提交答案</el-button>
          <el-button v-else type="warning" size="small" @click="showAnswer = !showAnswer">
            {{ showAnswer ? '隐藏答案' : '查看答案' }}
          </el-button>
        </div>
      </el-card>

      <div class="pa-nav">
        <el-button :disabled="currentIndex === 0" icon="el-icon-arrow-left" size="small" @click="prevQuestion">上一题</el-button>
        <el-button :disabled="currentIndex === questionList.length - 1" type="primary" size="small" @click="nextQuestion">
          下一题<i class="el-icon-arrow-right el-icon--right" />
        </el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { practiceList, practiceQuestion } from '@/api/paper/practice'
import { safeHtml } from '@/utils/safeHtml'

export default {
  name: 'PortalPracticeAnswer',
  dicts: ['question_type'],
  data() {
    return {
      loading: true,
      questionList: [],
      currentIndex: 0,
      currentQuestion: null,
      showAnswer: false,
      submitted: false,
      result: null, // 'correct' | 'wrong' | 'partial'
      userChoice: '',
      userMulti: [],
      userTrueFalse: '',
      userFill: [],
      userB1: [],
      userA3Single: [],
      userA3Multi: []
    }
  },
  computed: {
    // 题库归属面包屑：根题库与章节同名（或其一为空）时只显示一个，避免出现“ / 执业医师”
    repoPath() {
      const q = this.currentQuestion
      if (!q) return ''
      const repo = (q.repoName || '').trim()
      const section = (q.sectionName || '').trim()
      if (repo && section && repo !== section) return repo + ' / ' + section
      return repo || section || '未分类'
    },
    queryParams() {
      const q = {}
      if (this.$route.query.sectionId) q.sectionId = this.$route.query.sectionId
      if (this.$route.query.questionType) q.questionType = this.$route.query.questionType
      if (this.$route.query.level) q.level = this.$route.query.level
      // 默认随机：未明确选择顺序模式时，由后端按rand()从全题库随机抽题
      if (this.$route.query.mode !== 'order') q.random = true
      return q
    },
    isChoice() {
      return ['0', '1', '11'].includes(this.currentQuestion && this.currentQuestion.questionType)
    },
    correctSeqCodes() {
      if (!this.currentQuestion) return []
      return (this.currentQuestion.options || [])
        .filter(o => o.answerFlag)
        .map(o => o.seqCode)
        .sort()
    },
    correctText() {
      const q = this.currentQuestion
      if (!q) return ''
      if (q.questionType === '10') return q.answerFlag === '1' ? '正确' : '错误'
      return this.correctSeqCodes.join('、') || '无'
    },
    resultTag() {
      if (!this.submitted) return 'info'
      if (this.result === 'correct') return 'success'
      if (this.result === 'partial') return 'warning'
      return 'danger'
    },
    resultText() {
      if (!this.submitted) return '未作答'
      if (this.result === 'correct') return '✓ 答对了'
      if (this.result === 'partial') return '部分正确'
      return '✗ 答错了'
    }
  },
  created() {
    this.loadList()
  },
  methods: {
    loadList() {
      this.loading = true
      practiceList(this.queryParams).then(response => {
        // 随机练习由后端order by rand()返回，无需前端再洗牌
        this.questionList = response.data || []
        this.loading = false
        if (this.questionList.length > 0) {
          this.currentIndex = 0
          this.loadQuestion(this.questionList[0].id)
        }
      }).catch(() => {
        this.loading = false
      })
    },
    loadQuestion(id) {
      this.showAnswer = false
      this.submitted = false
      this.result = null
      this.userChoice = ''
      this.userMulti = []
      this.userTrueFalse = ''
      this.userFill = []
      this.userB1 = []
      this.userA3Single = []
      this.userA3Multi = []
      this.currentQuestion = null
      practiceQuestion(id).then(response => {
        this.currentQuestion = response.data
        if (this.currentQuestion && this.currentQuestion.answers) {
          this.userFill = new Array(this.currentQuestion.answers.length).fill('')
        }
        if (this.currentQuestion && this.currentQuestion.choices) {
          this.userB1 = new Array(this.currentQuestion.choices.length).fill('')
        }
        if (this.currentQuestion && this.currentQuestion.questions) {
          this.userA3Single = new Array(this.currentQuestion.questions.length).fill('')
          this.userA3Multi = this.currentQuestion.questions.map(() => [])
        }
      }).catch(() => {
        this.$message.error('试题加载失败，请稍后重试')
      })
    },
    submitAnswer() {
      const q = this.currentQuestion
      if (!q) return
      const t = q.questionType
      let correct = false
      let partial = false
      if (['0', '11'].includes(t)) {
        if (!this.userChoice) return this.$message.warning('请选择答案')
        correct = this.correctSeqCodes.join('') === this.userChoice
      } else if (t === '1') {
        if (this.userMulti.length === 0) return this.$message.warning('请至少选择一个选项')
        correct = this.correctSeqCodes.join(',') === [...this.userMulti].sort().join(',')
      } else if (t === '10') {
        if (!this.userTrueFalse) return this.$message.warning('请选择答案')
        correct = (q.answerFlag === '1' ? '1' : '0') === this.userTrueFalse
      } else if (['2', '3', '4', '5', '6'].includes(t)) {
        const answers = q.answers || []
        let correctCount = 0
        answers.forEach((a, i) => {
          const ua = (this.userFill[i] || '').trim().toLowerCase()
          const ca = (a.answer || '').trim().toLowerCase()
          if (ua && ca && ua === ca) correctCount++
        })
        correct = correctCount === answers.length && answers.length > 0
      } else if (t === '7') {
        // B1配伍题：逐小题比对所选字母与标准答案
        const choices = q.choices || []
        if (choices.some((c, i) => !this.userB1[i])) return this.$message.warning('请完成所有小题作答')
        let correctCount = 0
        choices.forEach((c, i) => {
          if ((this.userB1[i] || '') === (c.answer || '').trim().toUpperCase()) correctCount++
        })
        correct = correctCount === choices.length && choices.length > 0
        partial = !correct && correctCount > 0
      } else if (t === '8') {
        // A3A4单选题：逐小题比对；组内正确答案数>1的小题按多选比对（单选题组可能混入多选小题）
        const subs = q.questions || []
        for (let i = 0; i < subs.length; i++) {
          if (this.isMultiSub(subs[i])) {
            if (!(this.userA3Multi[i] || []).length) return this.$message.warning('请完成所有小题作答')
          } else if (!this.userA3Single[i]) {
            return this.$message.warning('请完成所有小题作答')
          }
        }
        let correctCount = 0
        subs.forEach((s, i) => {
          const codes = (s.options || []).filter(o => o.answerFlag).map(o => o.seqCode).sort()
          if (this.isMultiSub(s)) {
            const userCodes = [...(this.userA3Multi[i] || [])].sort()
            if (codes.length && codes.join(',') === userCodes.join(',')) correctCount++
          } else if (codes.length && codes.join('') === this.userA3Single[i]) {
            correctCount++
          }
        })
        correct = correctCount === subs.length && subs.length > 0
        partial = !correct && correctCount > 0
      } else if (t === '9') {
        // A3A4多选题：逐小题比对所选字母集合
        const subs = q.questions || []
        if (subs.some((s, i) => !(this.userA3Multi[i] || []).length)) return this.$message.warning('请完成所有小题作答')
        let correctCount = 0
        subs.forEach((s, i) => {
          const codes = (s.options || []).filter(o => o.answerFlag).map(o => o.seqCode).sort().join(',')
          const userCodes = [...(this.userA3Multi[i] || [])].sort().join(',')
          if (codes && codes === userCodes) correctCount++
        })
        correct = correctCount === subs.length && subs.length > 0
        partial = !correct && correctCount > 0
      }
      this.result = correct ? 'correct' : (partial ? 'partial' : 'wrong')
      this.submitted = true
      this.showAnswer = true
    },
    // 单选题：点击整行选中该选项（提交后锁定不可改）
    chooseSingle(seqCode) {
      if (this.submitted) return
      this.userChoice = seqCode
    },
    // 多选题：点击整行切换该选项选中状态
    toggleMulti(list, seqCode) {
      if (this.submitted) return
      const i = list.indexOf(seqCode)
      if (i >= 0) {
        list.splice(i, 1)
      } else {
        list.push(seqCode)
      }
    },
    // B1 配伍题：点击方框选项即记入该小题答案（单选）
    chooseB1(idx, seqCode) {
      if (this.submitted) return
      this.$set(this.userB1, idx, seqCode)
    },
    // A3/A4 单选小题：点击整行选中该选项
    chooseA3Single(idx, seqCode) {
      if (this.submitted) return
      this.$set(this.userA3Single, idx, seqCode)
    },
    // A3/A4 小题已选字母（用于小题干后方括号展示，多选按字母序拼接）
    subPickedLetters(idx) {
      const sub = (this.currentQuestion.questions || [])[idx]
      if (!sub) return ''
      if (this.currentQuestion.questionType === '9' || this.isMultiSub(sub)) {
        return [...(this.userA3Multi[idx] || [])].sort().join('')
      }
      return this.userA3Single[idx] || ''
    },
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
    subCorrectText(sub) {
      return (sub.options || []).filter(o => o.answerFlag).map(o => o.seqCode).sort().join('、') || '无'
    },
    // 是否按多选处理：题型9(A3A4多选)恒为多选；题型8(A3A4单选)中混入的多选小题
    // 由后端按正确选项数下发 multi 标记识别（只表示单/多选，不泄露正确答案个数）
    isMultiSub(sub) {
      if (!this.currentQuestion) {
        return false
      }
      if (this.currentQuestion.questionType === '9') {
        return true
      }
      return !!(sub && sub.multi === true)
    },
    prevQuestion() {
      if (this.currentIndex > 0) {
        this.currentIndex--
        this.loadQuestion(this.questionList[this.currentIndex].id)
      }
    },
    nextQuestion() {
      if (this.currentIndex < this.questionList.length - 1) {
        this.currentIndex++
        this.loadQuestion(this.questionList[this.currentIndex].id)
      }
    },
    goBack() {
      this.$router.push('/portal/practice')
    },
    typeName(type) {
      const arr = this.dict.type.question_type
      if (!arr) return ''
      const found = arr.find(d => d.value === type)
      return found ? found.label : ''
    }
  }
}
</script>

<style lang="scss" scoped>
.practice-answer {
  max-width: 900px;
  margin: 0 auto;
}
.pa-header {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
  .pa-progress {
    margin-left: 16px;
    font-size: 14px;
    color: #606266;
    font-weight: 600;
  }
  .pa-result { margin-left: 16px; }
}
.question-card {
  border-radius: 8px;
  border: 1px solid #ebeef5;
  .q-card-header {
    display: flex;
    align-items: center;
    gap: 12px;
    .q-repo { margin-left: auto; font-size: 12px; color: #909399; white-space: nowrap; i { margin-right: 2px; } }
  }
}
.q-title {
  font-size: 16px;
  line-height: 1.8;
  color: #303133;
  margin-bottom: 16px;
}
/* 题干/小题干后方的作答括号：括号内显示所选选项字母 */
.q-stem-blank {
  margin-left: 6px;
  color: #1a6b54;
  font-weight: 600;

  em {
    display: inline-block;
    min-width: 1.2em;
    font-style: normal;
    text-align: center;
    color: #30B08F;
  }
}
.q-options { margin-bottom: 16px; }

/* 选项整行可点：方框选择框 + 字母 + 内容；选中后整行高亮 */
.q-option {
  display: flex;
  align-items: flex-start;
  padding: 8px 12px;
  margin-top: 4px;
  margin-bottom: 4px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color .2s;

  &:hover {
    background-color: #f8fcf9;
  }

  /* 选中选项：文字呈主题绿色加粗，无外框无背景 */
  &.is-selected {
    .q-opt-seq,
    .q-opt-content { color: #30B08F; font-weight: 600; }
  }

  &.is-disabled {
    cursor: default;

    &:not(.is-selected):hover {
      background-color: transparent;
    }
  }
}

/* 方框选择框：选中后绿色填充并打白色对勾 */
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

.q-opt-seq { flex-shrink: 0; margin-right: 2px; padding-top: 3px; font-weight: 600; color: #1a6b54; line-height: 1.8; }
.q-opt-content { flex: 1; padding-top: 3px; line-height: 1.8; color: #3c4842; }
.q-tf .el-radio { margin-right: 24px; }
.q-sub-item {
  padding: 10px 0;
  border-top: 1px dashed #ebeef5;
  &:first-child { border-top: none; }
}
.q-sub-seq { font-weight: 600; color: #303133; }
.q-sub-title { line-height: 1.8; }
/* B1 配伍题：方框选项作答（与考试页一致） */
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

  .q-choice-box { margin-top: 0; }

  &:hover {
    border-color: #30B08F;
    background: #f8fcf9;
  }

  &.is-picked {
    border-color: #30B08F;
    background: #eef9f4;

    .q-choice-box {
      background: #30B08F;
      border-color: #30B08F;
    }

    .q-choice-seq { color: #1a6b54; }
  }

  &.is-disabled {
    cursor: default;

    &:not(.is-picked):hover {
      border-color: #d6ede2;
      background: #fff;
    }
  }
}
.q-choice-seq {
  color: #3c4842;
  font-size: 14px;
  font-weight: 600;
  line-height: 1;
}
.q-sub-explain { margin-left: 12px; color: #909399; font-size: 13px; }
/* B1共用备选答案：灰底参考区块，与可点击作答区视觉区分，避免干扰 */
.q-b1-options {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px 16px;
  margin-bottom: 8px;
  .q-b1-options-header {
    font-size: 13px;
    font-weight: 600;
    color: #909399;
    margin-bottom: 6px;
  }
  .q-b1-option { padding: 3px 0; line-height: 1.8; }
}
.q-multi-tag { margin-left: 8px; vertical-align: middle; }
.q-answer-line {
  margin-top: 8px;
  padding: 8px 12px;
  background: #f0f9ff;
  border-radius: 4px;
  border-left: 3px solid #409eff;
  .q-label { color: #909399; font-size: 13px; margin-right: 4px; }
  .q-answer { color: #f56c6c; font-weight: 600; }
}
.q-explain-line {
  margin-top: 8px;
  padding: 8px 12px;
  background: #fdf6ec;
  border-radius: 4px;
  border-left: 3px solid #e6a23c;
  .q-label { color: #909399; font-size: 13px; }
  line-height: 1.8;
}
.q-result-block { margin-top: 16px; }
.q-action {
  margin-top: 20px;
  text-align: center;
}
.pa-nav {
  display: flex;
  justify-content: space-between;
  margin-top: 16px;
}
</style>
