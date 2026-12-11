import request from '@/utils/request'

// 获取题库树（练习用）
export function practiceRepoTree() {
  return request({
    url: '/paper/practice/repoTree',
    method: 'get'
  })
}

// 查询练习试题列表
export function practiceList(query) {
  return request({
    url: '/paper/practice/list',
    method: 'get',
    params: query
  })
}

// 获取试题详情（含答案解析）
export function practiceQuestion(id) {
  return request({
    url: '/paper/practice/' + id,
    method: 'get'
  })
}
