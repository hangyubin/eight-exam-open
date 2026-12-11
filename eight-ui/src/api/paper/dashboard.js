import request from '@/utils/request'

// 首页看板：考试选择器选项（答卷表驱动，含历史试卷兜底）
export function getDashboardPapers() {
  return request({
    url: '/paper/dashboard/papers',
    method: 'get'
  })
}

// 首页看板：单场考试概况 + 分数段分布
export function getExamOverview(paperId) {
  return request({
    url: '/paper/dashboard/examOverview',
    method: 'get',
    params: { paperId }
  })
}

// 首页看板：单场考生排名（分数降序）
export function getExamRank(paperId, limit) {
  return request({
    url: '/paper/dashboard/examRank',
    method: 'get',
    params: { paperId, limit: limit || 100 }
  })
}

// 首页看板：题目正确率排行（order=desc）/ 易错题（order=asc）
export function getQuestionStats(paperId, order, limit) {
  return request({
    url: '/paper/dashboard/questionStats',
    method: 'get',
    params: { paperId, order, limit: limit || 10 }
  })
}

// 首页看板：单场科室平均分对比
export function getDeptCompare(paperId) {
  return request({
    url: '/paper/dashboard/deptCompare',
    method: 'get',
    params: { paperId }
  })
}

// 统计报表：人员历史成绩汇总（跨考试）
export function getUserStats(sort) {
  return request({
    url: '/paper/dashboard/userStats',
    method: 'get',
    params: { sort: sort || 'avg' }
  })
}

// 统计报表：考试趋势（每场平均分/及格率）
export function getExamTrend() {
  return request({
    url: '/paper/dashboard/trend',
    method: 'get'
  })
}

// 统计报表：跨考试科室对比
export function getDeptHistory() {
  return request({
    url: '/paper/dashboard/deptHistory',
    method: 'get'
  })
}
