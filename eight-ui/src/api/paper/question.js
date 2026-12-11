import request from '@/utils/request'

// 查询试题管理列表
export function listQuestion(query) {
  return request({
    url: '/paper/question/list',
    method: 'get',
    params: query
  })
}

// 查询试题管理详细
export function getQuestion(id) {
  return request({
    url: '/paper/question/' + id,
    method: 'get'
  })
}

// 编辑选择题
export function editChoice(data) {
  return request({
    url: '/paper/question/editChoice',
    method: 'post',
    data: data
  })
}

// 编辑主观题
export function editAnswer(data) {
  return request({
    url: '/paper/question/editAnswer',
    method: 'post',
    data: data
  })
}

// 编辑B1题
export function editB1(data) {
  return request({
    url: '/paper/question/editB1',
    method: 'post',
    data: data
  })
}

// 编辑A3A4题
export function editA3A4(data) {
  return request({
    url: '/paper/question/editA3A4',
    method: 'post',
    data: data
  })
}

// 编辑判断题
export function editTF(data) {
  return request({
    url: '/paper/question/editTF',
    method: 'post',
    data: data
  })
}

// 修改试题管理
export function updateQuestion(data) {
  return request({
    url: '/paper/question',
    method: 'put',
    data: data
  })
}

// 删除试题管理
export function delQuestion(id) {
  return request({
    url: '/paper/question/' + id,
    method: 'delete'
  })
}

// 批量清除指定题库章节（含子章节）下的全部试题
export function clearQuestions(sectionId) {
  return request({
    url: '/paper/question/clear/' + sectionId,
    method: 'delete'
  })
}

// 一键清空整个题库（所有章节的试题）
export function clearAllQuestions() {
  return request({
    url: '/paper/question/clearAll',
    method: 'delete'
  })
}

// 查询清除按钮可用状态所需的数量（allCount 全库、sectionCount 选中章节含子章节）
export function clearStat(sectionId) {
  return request({
    url: '/paper/question/clearStat',
    method: 'get',
    params: { sectionId }
  })
}


// 查询题库下拉树结构
export function repoTreeSelect() {
  return request({
    url: '/paper/question/repoTree',
    method: 'get'
  })
}

// 试题导入进度监测
export function importMonitor(uuid) {
  return request({
    url: '/paper/question/importMonitor/'+uuid,
    method: 'get'
  })
}