<template>
  <div class="app-container exam-report">
    <!-- 顶部横幅 -->
    <div class="report-hero">
      <div class="hero-text">
        <div class="hero-title">统计报表</div>
        <div class="hero-sub">单场考试分析 · 跨考试汇总 · 成绩排名一目了然</div>
      </div>
    </div>
    <el-tabs v-model="activeTab" class="report-tabs" @tab-click="handleTabClick">
      <!-- ========== 单场考试统计 ========== -->
      <el-tab-pane label="单场考试统计" name="single">
        <!-- 考试选择器 -->
        <el-card shadow="hover" class="stat-card selector-card">
          <div class="selector-row">
            <span class="selector-label">选择考试</span>
            <el-select v-model="paperId" filterable placeholder="请选择考试" size="small" class="selector-select" @change="loadSingle">
              <el-option v-for="p in papers" :key="p.paperId" :label="p.paperName" :value="p.paperId" />
            </el-select>
            <el-tag v-if="currentPaper" size="small" type="info">满分 {{ currentPaper.paperScore > 0 ? currentPaper.paperScore : '未知' }}</el-tag>
            <el-tag v-if="currentPaper" size="small" type="warning">及格线 {{ passLine > 0 ? passLine : '满分未知' }}</el-tag>
            <el-tag v-if="currentPaper" size="small" :type="currentPaper.paperStatus === '1' ? 'success' : 'info'">
              {{ currentPaper.paperStatus === '1' ? '已发布' : '历史考试' }}
            </el-tag>
          </div>
        </el-card>

        <!-- 考试概况 + 分数段 -->
        <el-row :gutter="16">
          <el-col :span="24" :lg="14">
            <el-card shadow="hover" class="stat-card">
              <div slot="header" class="card-header"><b>考试概况</b></div>
              <div v-loading="overviewLoading" class="overview-grid">
                <div class="overview-item"><div class="num">{{ ov.expectedCount || 0 }}</div><div class="label">应考人数</div></div>
                <div class="overview-item"><div class="num">{{ ov.actualCount || 0 }}</div><div class="label">实考人数</div></div>
                <div class="overview-item"><div class="num">{{ absent }}</div><div class="label">缺考人数</div></div>
                <div class="overview-item"><div class="num">{{ ov.submitCount || 0 }}</div><div class="label">交卷人数</div></div>
                <div class="overview-item"><div class="num">{{ ov.nosubmitCount || 0 }}</div><div class="label">未交卷人数</div></div>
                <div class="overview-item"><div class="num">{{ ov.avgScore || 0 }}</div><div class="label">平均分</div></div>
                <div class="overview-item"><div class="num">{{ ov.maxScore || 0 }}</div><div class="label">最高分</div></div>
                <div class="overview-item"><div class="num">{{ ov.minScore || 0 }}</div><div class="label">最低分</div></div>
                <div class="overview-item"><div class="num">{{ ov.passCount || 0 }}</div><div class="label">及格人数</div></div>
                <div class="overview-item"><div class="num">{{ passLine > 0 ? passLine : '—' }}</div><div class="label">及格线</div></div>
              </div>
            </el-card>
          </el-col>
          <el-col :span="24" :lg="10">
            <el-card shadow="hover" class="stat-card">
              <div slot="header" class="card-header"><b>及格分数段分布</b><span class="card-sub">折算百分制</span></div>
              <div v-loading="overviewLoading" class="chart-box">
                <div ref="segChart" class="chart-el small" />
                <el-empty v-if="!hasSegmentData && !overviewLoading" description="暂无数据" :image-size="60" />
              </div>
            </el-card>
          </el-col>
        </el-row>

        <!-- 成绩排名 + 题目分析 -->
        <el-row :gutter="16" type="flex" class="equal-row">
          <el-col :span="24" :lg="14">
            <el-card shadow="hover" class="stat-card">
              <div slot="header" class="card-header"><b>考试成绩排名</b><span class="card-sub">按分数由高到低</span></div>
              <el-table v-if="rankList.length" v-loading="rankLoading" :data="rankList" size="small" height="420">
                <el-table-column label="排名" width="60" align="center">
                  <template slot-scope="scope">
                    <span v-if="scope.$index < 3" class="rank-badge" :class="'rank-' + (scope.$index + 1)">{{ scope.$index + 1 }}</span>
                    <span v-else class="rank-plain">{{ scope.$index + 1 }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="考生" prop="userName" min-width="80" :show-overflow-tooltip="true" />
                <el-table-column label="科室" prop="deptName" min-width="90" :show-overflow-tooltip="true" />
                <el-table-column label="得分" width="70" align="center">
                  <template slot-scope="scope"><span class="score-num">{{ scope.row.score }}</span></template>
                </el-table-column>
                <el-table-column label="折算百分制" width="90" align="center">
                  <template slot-scope="scope">{{ scope.row.pctScore != null ? scope.row.pctScore : '—' }}</template>
                </el-table-column>
                <el-table-column label="交卷时间" width="128" align="center">
                  <template slot-scope="scope">{{ formatTime(scope.row.submitTime) }}</template>
                </el-table-column>
              </el-table>
              <el-empty v-else-if="!rankLoading" description="该考试暂无交卷数据" :image-size="80" />
              <div v-else v-loading="rankLoading" style="height: 200px" />
            </el-card>
          </el-col>
          <el-col :span="24" :lg="10">
            <el-card shadow="hover" class="stat-card">
              <div slot="header" class="card-header"><b>题目分析</b><span class="card-sub">客观题</span></div>
              <el-tabs v-model="questionTab" @tab-click="loadQuestionStats">
                <el-tab-pane label="易错题 TOP10" name="wrong" />
                <el-tab-pane label="正确率 TOP10" name="right" />
              </el-tabs>
              <div v-loading="questionLoading" class="question-list">
                <div v-if="questionList.length" class="question-row" :key="idx" v-for="(q, idx) in questionList">
                  <span class="q-seq">{{ idx + 1 }}</span>
                  <el-tooltip :content="q.title" placement="top" :disabled="q.title.length < 22">
                    <span class="q-title">{{ q.title }}</span>
                  </el-tooltip>
                  <el-progress class="q-rate" :percentage="Number(q.rightRate) || 0" :stroke-width="8"
                    :format="() => q.rightRate + '%'" />
                  <span class="q-cnt">{{ q.rowsCnt }}人次</span>
                </div>
                <el-empty v-else-if="!questionLoading" description="暂无客观题作答数据" :image-size="60" />
              </div>
            </el-card>
          </el-col>
        </el-row>

        <!-- 科室平均分对比（本场） -->
        <el-card shadow="hover" class="stat-card">
          <div slot="header" class="card-header"><b>科室平均分对比</b><span class="card-sub">本场考试</span></div>
          <div v-loading="deptLoading" class="chart-box">
            <div ref="deptChart" class="chart-el" />
            <el-empty v-if="!deptList.length && !deptLoading" description="暂无数据" :image-size="60" />
          </div>
        </el-card>
      </el-tab-pane>

      <!-- ========== 跨考试汇总 ========== -->
      <el-tab-pane label="跨考试汇总" name="cross">
        <!-- 口径说明 + 排名依据 -->
        <el-card shadow="hover" class="stat-card">
          <div class="toolbar-row">
            <span class="report-tip">统计范围为已交卷（含强制收卷）的答卷记录；及格线为各试卷满分的 60%。</span>
            <div class="sort-switch">
              <span class="switch-label">排名依据</span>
              <el-radio-group v-model="sortType" size="mini" @change="loadUserStats">
                <el-radio-button label="avg">平均分</el-radio-button>
                <el-radio-button label="total">总分</el-radio-button>
              </el-radio-group>
            </div>
          </div>
        </el-card>

        <!-- 趋势 + 科室对比（跨考试） -->
        <el-row :gutter="16">
          <el-col :span="24" :lg="12">
            <el-card shadow="hover" class="stat-card">
              <div slot="header" class="card-header"><b>考试趋势</b><span class="card-sub">平均分 / 及格率</span></div>
              <div v-loading="trendLoading" class="chart-box">
                <div ref="trendChart" class="chart-el tall" />
                <el-empty v-if="!trendList.length && !trendLoading" description="暂无数据" :image-size="60" />
              </div>
            </el-card>
          </el-col>
          <el-col :span="24" :lg="12">
            <el-card shadow="hover" class="stat-card">
              <div slot="header" class="card-header"><b>科室平均分对比</b><span class="card-sub">全部考试汇总</span></div>
              <div v-loading="crossDeptLoading" class="chart-box">
                <div ref="crossDeptChart" class="chart-el tall" />
                <el-empty v-if="!crossDeptList.length && !crossDeptLoading" description="暂无数据" :image-size="60" />
              </div>
            </el-card>
          </el-col>
        </el-row>

        <!-- 人员历史成绩表 -->
        <el-card shadow="hover" class="stat-card">
          <div slot="header" class="card-header"><b>人员历史成绩</b><span class="card-sub">共 {{ userStatsList.length }} 人</span></div>
          <el-table v-if="userStatsList.length" v-loading="userLoading" :data="userStatsList" size="small" border stripe>
            <el-table-column label="排名" width="60" align="center">
              <template slot-scope="scope">
                <span v-if="scope.$index < 3" class="rank-badge" :class="'rank-' + (scope.$index + 1)">{{ scope.$index + 1 }}</span>
                <span v-else class="rank-plain">{{ scope.$index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="姓名" prop="userName" min-width="90" :show-overflow-tooltip="true" />
            <el-table-column label="科室" prop="deptName" min-width="110" :show-overflow-tooltip="true" />
            <el-table-column label="参考次数" prop="refCount" width="90" align="center" />
            <el-table-column label="平均分" width="90" align="center">
              <template slot-scope="scope"><span class="score-num">{{ scope.row.avgScore }}</span></template>
            </el-table-column>
            <el-table-column label="最高分" prop="maxScore" width="90" align="center" />
            <el-table-column label="最低分" prop="minScore" width="90" align="center" />
            <el-table-column label="及格次数" prop="passCount" width="90" align="center" />
            <el-table-column label="及格率" width="150" align="center">
              <template slot-scope="scope">
                <el-progress :percentage="Number(scope.row.passRate) || 0" :stroke-width="8"
                  :format="() => scope.row.passRate + '%'" />
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-else-if="!userLoading" description="暂无考试数据" :image-size="80" />
          <div v-else v-loading="userLoading" style="height: 160px" />
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import {
  getDashboardPapers, getExamOverview, getExamRank, getQuestionStats, getDeptCompare,
  getUserStats, getExamTrend, getDeptHistory
} from '@/api/paper/dashboard'

export default {
  name: 'Report',
  data() {
    return {
      activeTab: 'single',
      // ---- 单场考试统计 ----
      papers: [],
      paperId: null,
      overview: {},
      segments: {},
      rankList: [],
      questionTab: 'wrong',
      questionList: [],
      deptList: [],
      overviewLoading: false,
      rankLoading: false,
      questionLoading: false,
      deptLoading: false,
      segChart: null,
      deptChart: null,
      // ---- 跨考试汇总 ----
      crossLoaded: false,
      sortType: 'avg',
      userStatsList: [],
      trendList: [],
      crossDeptList: [],
      userLoading: false,
      trendLoading: false,
      crossDeptLoading: false,
      trendChart: null,
      crossDeptChart: null
    }
  },
  computed: {
    currentPaper() {
      return this.papers.find(p => p.paperId === this.paperId) || null
    },
    ov() {
      return this.overview || {}
    },
    passLine() {
      return Number(this.ov.passLine) || 0
    },
    absent() {
      const v = (Number(this.ov.expectedCount) || 0) - (Number(this.ov.actualCount) || 0)
      return Math.max(0, v)
    },
    hasSegmentData() {
      const s = this.segments || {}
      return ['segLow', 'seg60', 'seg70', 'seg80', 'seg90'].some(k => Number(s[k]) > 0)
    }
  },
  created() {
    this.loadPapers()
  },
  mounted() {
    window.addEventListener('resize', this.handleResize)
  },
  beforeDestroy() {
    this.destroyCharts()
  },
  deactivated() {
    // keep-alive 缓存页面时释放图表实例与监听，避免后台常驻
    this.destroyCharts()
  },
  activated() {
    window.addEventListener('resize', this.handleResize)
    this.$nextTick(() => {
      this.handleResize()
      // 从缓存恢复时图表实例已释放，需要按当前数据重新渲染
      if (!this.segChart && this.segments) this.renderSegChart()
      if (!this.deptChart && (this.deptList || []).length) this.renderDeptChart()
      if (!this.trendChart && (this.trendList || []).length) this.renderTrendChart()
      if (!this.crossDeptChart && (this.crossDeptList || []).length) this.renderCrossDeptChart()
    })
  },
  methods: {
    destroyCharts() {
      window.removeEventListener('resize', this.handleResize)
      ;['segChart', 'deptChart', 'trendChart', 'crossDeptChart'].forEach(k => {
        if (this[k]) { this[k].dispose(); this[k] = null }
      })
    },
    handleResize() {
      ;['segChart', 'deptChart', 'trendChart', 'crossDeptChart'].forEach(k => {
        if (this[k]) this[k].resize()
      })
    },
    /** tab 切换：跨考试汇总首次点击时才加载，图表在面板可见后渲染 */
    handleTabClick(tab) {
      if (tab.name === 'cross' && !this.crossLoaded) {
        this.crossLoaded = true
        this.loadUserStats()
        this.loadTrend()
        this.loadCrossDept()
      }
      this.$nextTick(() => this.handleResize())
    },
    // ========== 单场考试统计 ==========
    loadPapers() {
      getDashboardPapers().then(res => {
        this.papers = res.data || []
        // 优先定位到考试管理页带过来的 paperId
        const queryId = Number(this.$route.query.paperId)
        let first = queryId ? this.papers.find(p => Number(p.paperId) === queryId) : null
        if (!first) {
          first = this.papers.find(p => p.paperStatus === '1' && Number(p.submitCount) > 0) || this.papers[0]
        }
        if (first) {
          this.paperId = first.paperId
          this.loadSingle(first.paperId)
        }
      }).catch(() => {})
    },
    loadSingle() {
      if (!this.paperId) return
      this.loadOverview(this.paperId)
      this.loadRank(this.paperId)
      this.loadQuestionStats()
      this.loadDept(this.paperId)
    },
    loadOverview(paperId) {
      this.overviewLoading = true
      getExamOverview(paperId).then(res => {
        const data = res.data || {}
        this.overview = data.overview || {}
        this.segments = data.segments || {}
        this.renderSegChart()
      }).catch(() => {
        this.overview = {}
        this.segments = {}
      }).finally(() => { this.overviewLoading = false })
    },
    loadRank(paperId) {
      this.rankLoading = true
      getExamRank(paperId).then(res => {
        this.rankList = res.data || []
      }).catch(() => { this.rankList = [] }).finally(() => { this.rankLoading = false })
    },
    loadQuestionStats() {
      if (!this.paperId) return
      this.questionLoading = true
      const order = this.questionTab === 'wrong' ? 'asc' : 'desc'
      getQuestionStats(this.paperId, order).then(res => {
        this.questionList = res.data || []
      }).catch(() => { this.questionList = [] }).finally(() => { this.questionLoading = false })
    },
    loadDept(paperId) {
      this.deptLoading = true
      getDeptCompare(paperId).then(res => {
        this.deptList = res.data || []
        this.renderDeptChart()
      }).catch(() => { this.deptList = [] }).finally(() => { this.deptLoading = false })
    },
    // ========== 跨考试汇总 ==========
    loadUserStats() {
      this.userLoading = true
      getUserStats(this.sortType).then(res => {
        this.userStatsList = res.data || []
      }).catch(() => { this.userStatsList = [] }).finally(() => { this.userLoading = false })
    },
    loadTrend() {
      this.trendLoading = true
      getExamTrend().then(res => {
        // 仅保留有实际参考人数的场次，避免零值场次把趋势图拉成锯齿
        this.trendList = (res.data || []).filter(t => t.examTime && Number(t.submitCount) > 0)
        this.renderTrendChart()
      }).catch(() => { this.trendList = [] }).finally(() => { this.trendLoading = false })
    },
    loadCrossDept() {
      this.crossDeptLoading = true
      getDeptHistory().then(res => {
        this.crossDeptList = res.data || []
        this.renderCrossDeptChart()
      }).catch(() => { this.crossDeptList = [] }).finally(() => { this.crossDeptLoading = false })
    },
    // ========== 图表 ==========
    ensureChart(refName, key) {
      if (this[key]) return this[key]
      const el = this.$refs[refName]
      if (!el) return null
      this[key] = echarts.init(el)
      return this[key]
    },
    renderSegChart() {
      this.$nextTick(() => {
        const chart = this.ensureChart('segChart', 'segChart')
        if (!chart) return
        if (!this.hasSegmentData) { chart.clear(); return }
        const s = this.segments
        chart.setOption({
          grid: { left: 36, right: 12, top: 30, bottom: 24 },
          tooltip: { trigger: 'axis' },
          xAxis: { type: 'category', data: ['0-59', '60-69', '70-79', '80-89', '90-100'], axisLabel: { fontSize: 11 } },
          yAxis: { type: 'value', minInterval: 1 },
          series: [{
            type: 'bar', barWidth: '55%',
            itemStyle: {
              borderRadius: [6, 6, 0, 0],
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: '#2ba889' },
                { offset: 1, color: '#1a7f64' }
              ])
            },
            label: { show: true, position: 'top', fontSize: 11 },
            data: [Number(s.segLow) || 0, Number(s.seg60) || 0, Number(s.seg70) || 0, Number(s.seg80) || 0, Number(s.seg90) || 0]
          }]
        })
      })
    },
    // 科室平均分横向条形图：科室名在纵轴完整展示，前三名用主题色高亮
    buildDeptOption(list, extraLine) {
      const sorted = [...list].sort((a, b) => (Number(a.avgScore) || 0) - (Number(b.avgScore) || 0))
      const names = sorted.map(d => d.deptName)
      const top3 = new Set(
        [...list].sort((a, b) => (Number(b.avgScore) || 0) - (Number(a.avgScore) || 0)).slice(0, 3).map(d => d.deptName)
      )
      const barColor = name => top3.has(name)
        ? new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#1a7f64' }, { offset: 1, color: '#3ec69f' }])
        : new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#9cc3e8' }, { offset: 1, color: '#c9def3' }])
      return {
        grid: { left: 8, right: 44, top: 10, bottom: 10, containLabel: true },
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: params => {
            const row = sorted[params[0].dataIndex]
            const lines = [`${row.deptName}`, `平均分：${row.avgScore}`, `人数：${row.userCount}`]
            if (extraLine) lines.push(`参考人次：${row.refCount}`)
            return lines.join('<br/>')
          }
        },
        xAxis: { type: 'value', splitLine: { lineStyle: { type: 'dashed' } } },
        yAxis: {
          type: 'category',
          data: names,
          axisLabel: { fontSize: 12, color: '#303133' },
          axisTick: { show: false },
          axisLine: { show: false }
        },
        series: [{
          type: 'bar',
          barWidth: 16,
          itemStyle: { borderRadius: [0, 8, 8, 0] },
          label: { show: true, position: 'right', fontSize: 11, color: '#606266', formatter: '{c} 分' },
          data: sorted.map(d => ({ value: Number(d.avgScore) || 0, itemStyle: { color: barColor(d.deptName) } }))
        }]
      }
    },
    renderDeptChart() {
      this.$nextTick(() => {
        const chart = this.ensureChart('deptChart', 'deptChart')
        if (!chart) return
        if (!this.deptList.length) { chart.clear(); return }
        chart.setOption(this.buildDeptOption(this.deptList, false))
      })
    },
    renderTrendChart() {
      this.$nextTick(() => {
        const chart = this.ensureChart('trendChart', 'trendChart')
        if (!chart) return
        if (!this.trendList.length) { chart.clear(); return }
        chart.setOption({
          grid: { left: 44, right: 44, top: 36, bottom: 56 },
          tooltip: {
            trigger: 'axis',
            formatter: params => {
              const row = this.trendList[params[0].dataIndex]
              const lines = [row.paperName,
                `考试时间：${this.parseTime(row.examTime, '{y}-{m}-{d}')}`,
                `交卷人数：${row.submitCount}`,
                `平均分：${row.avgScore}`,
                `及格率：${row.passRate}%`]
              return lines.join('<br/>')
            }
          },
          legend: { data: ['平均分', '及格率'], top: 4 },
          xAxis: {
            type: 'category',
            data: this.trendList.map(t => t.paperName),
            axisLabel: { fontSize: 11, interval: 0, rotate: 30, formatter: v => (v.length > 8 ? v.slice(0, 8) + '…' : v) }
          },
          yAxis: [
            { type: 'value', name: '平均分', minInterval: 1 },
            { type: 'value', name: '及格率(%)', max: 100, axisLabel: { formatter: '{value}%' } }
          ],
          series: [
            {
              name: '平均分', type: 'line', smooth: true, yAxisIndex: 0,
              itemStyle: { color: '#1a7f64' },
              areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                  { offset: 0, color: 'rgba(26,127,100,0.25)' },
                  { offset: 1, color: 'rgba(26,127,100,0.02)' }
                ])
              },
              label: { show: true, position: 'top', fontSize: 10 },
              data: this.trendList.map(t => Number(t.avgScore) || 0)
            },
            {
              name: '及格率', type: 'line', smooth: true, yAxisIndex: 1,
              itemStyle: { color: '#5b8ff9' },
              data: this.trendList.map(t => Number(t.passRate) || 0)
            }
          ]
        })
      })
    },
    renderCrossDeptChart() {
      this.$nextTick(() => {
        const chart = this.ensureChart('crossDeptChart', 'crossDeptChart')
        if (!chart) return
        if (!this.crossDeptList.length) { chart.clear(); return }
        chart.setOption(this.buildDeptOption(this.crossDeptList, true))
      })
    },
    formatTime(t) {
      if (!t) return '—'
      return this.parseTime(t, '{y}-{m}-{d} {h}:{i}')
    }
  }
}
</script>

<style lang="scss" scoped>
.exam-report {
  // 顶部横幅
  .report-hero {
    background: linear-gradient(120deg, #1a7f64 0%, #2ba889 55%, #5b8ff9 130%);
    border-radius: 10px;
    padding: 22px 26px;
    margin-bottom: 14px;
    color: #fff;
    box-shadow: 0 6px 18px rgba(26, 127, 100, 0.22);
    .hero-title { font-size: 20px; font-weight: 700; letter-spacing: 1px; }
    .hero-sub { font-size: 12px; opacity: 0.85; margin-top: 4px; }
  }

  .report-tabs {
    ::v-deep .el-tabs__header {
      margin-bottom: 12px;
    }
  }

  .stat-card { border-radius: 8px; margin-bottom: 16px; }

  // 仅「排名表 + 题目分析」这一行需要等高（内部无图表，列表自适应滚动）
  .equal-row {
    align-items: stretch;
    flex-wrap: wrap;
    > .el-col { display: flex; }
    .stat-card {
      flex: 1;
      display: flex;
      flex-direction: column;
      ::v-deep .el-card__body { flex: 1; display: flex; flex-direction: column; min-height: 0; }
    }
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    min-height: 22px;
    font-size: 14px;
    .card-sub { font-size: 12px; color: #909399; font-weight: normal; }
  }

  .selector-card {
    .selector-row {
      display: flex;
      align-items: center;
      gap: 10px;
      flex-wrap: wrap;
      .selector-label { font-size: 14px; color: #606266; }
      .selector-select { width: 320px; max-width: 100%; }
    }
  }

  .toolbar-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 10px;
    .report-tip { font-size: 12px; color: #909399; }
    .sort-switch { display: flex; align-items: center; gap: 8px; .switch-label { font-size: 13px; color: #606266; } }
  }

  // ===== 前三名排名徽章（小巧渐变圆点，不占表格空间） =====
  .rank-badge {
    display: inline-block;
    width: 22px;
    height: 22px;
    line-height: 22px;
    border-radius: 50%;
    color: #fff;
    font-size: 12px;
    font-weight: bold;
    &.rank-1 {
      background: linear-gradient(135deg, #f7b500, #e69500);
      box-shadow: 0 2px 6px rgba(247, 181, 0, 0.4);
    }
    &.rank-2 {
      background: linear-gradient(135deg, #9aa5b5, #7d8797);
      box-shadow: 0 2px 6px rgba(125, 135, 151, 0.35);
    }
    &.rank-3 {
      background: linear-gradient(135deg, #d98b5f, #c07045);
      box-shadow: 0 2px 6px rgba(217, 139, 95, 0.35);
    }
  }

  .rank-plain { color: #909399; }
  .score-num { font-weight: bold; color: #1a7f64; }

  .overview-grid {
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    grid-auto-rows: 88px;
    gap: 10px;
    .overview-item {
      background: #f6f9f8;
      border-radius: 8px;
      border-top: 3px solid #cfe3dc;
      text-align: center;
      padding: 0 6px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
      &:hover {
        transform: translateY(-2px);
        box-shadow: 0 6px 14px rgba(26, 127, 100, 0.12);
        border-top-color: #1a7f64;
      }
      .num {
        font-size: 22px;
        font-weight: bold;
        color: #1a7f64;
        line-height: 1.3;
        max-width: 100%;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .label { font-size: 12px; color: #909399; margin-top: 2px; }
    }
  }

  .chart-box {
    position: relative;
    .chart-el { width: 100%; height: 280px; }
    .chart-el.small { height: 186px; }
    .chart-el.tall { height: 320px; }
    .el-empty { position: absolute; top: 0; left: 0; right: 0; padding: 40px 0; }
  }

  .question-list {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    .question-row {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 6px 0;
      border-bottom: 1px dashed #ebeef5;
      .q-seq { flex: none; width: 20px; color: #909399; font-size: 12px; text-align: center; }
      .q-title {
        flex: 1 1 40%;
        min-width: 0;
        font-size: 12px;
        color: #303133;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
      .q-rate { flex: 1 1 30%; min-width: 90px; }
      .q-cnt { flex: none; font-size: 11px; color: #c0c4cc; }
    }
  }
}

@media (max-width: 992px) {
  .exam-report .overview-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
