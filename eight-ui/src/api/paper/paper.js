import request from '@/utils/request'

// 查询考试试卷列表
export function listPaper(query) {
  return request({
    url: '/paper/paper/list',
    method: 'get',
    params: query
  })
}

// 查询考试试卷列表
export function listPaperExam(query) {
  return request({
    url: '/paper/exam/list',
    method: 'get',
    params: query
  })
}

// 查询考试试卷列表
export function listPaperRecord(query) {
  return request({
    url: '/paper/exam/record',
    method: 'get',
    params: query
  })
}

// 查询考试试卷详细
export function getPaper(id) {
  return request({
    url: '/paper/paper/' + id,
    method: 'get'
  })
}

// 查询考试试卷详细
export function getExamInfo(id) {
  return request({
    url: '/paper/exam/' + id,
    method: 'get'
  })
}


// 考生获取答卷判分后详细信息
export function getExamDetail(id) {
  return request({
    url: '/paper/exam/getExamDetail/' + id,
    method: 'get'
  })
}

// 提交答卷
export function submitPaper(id,data) {
  return request({
    url: '/paper/exam/submitPaper/' + id,
    method: 'post',
    data: data
  })
}

// 暂存答卷（断网/误关页面恢复用）
export function tempPaper(id,data) {
  return request({
    url: '/paper/exam/tempPaper/' + id,
    method: 'post',
    data: data
  })
}



// 新增考试试卷
export function addPaper(data) {
  return request({
    url: '/paper/paper',
    method: 'post',
    data: data
  })
}

// 修改考试试卷
export function updatePaper(data) {
  return request({
    url: '/paper/paper/updatePaper',
    method: 'post',
    data: data
  })
}

// 修改试卷基本信息
export function editPaper(data) {
  return request({
    url: '/paper/paper',
    method: 'put',
    data: data
  })
}

// 试卷审题审核（通过/驳回）
export function auditPaper(data) {
  return request({
    url: '/paper/paper/audit',
    method: 'post',
    data: data
  })
}

// 创建考试试卷
export function createPaper(data) {
  return request({
    url: '/paper/paper/createPaper',
    method: 'post',
    data: data
  })
}


// 删除考试试卷
export function delPaper(id) {
  return request({
    url: '/paper/paper/' + id,
    method: 'delete'
  })
}

// 复制试卷
export function copyPaper(id) {
  return request({
    url: '/paper/paper/copyPaper/' + id,
    method: 'get'
  })
}

// 获取抽题组卷试题
export function getQuestions(data) {
  return request({
    url: '/paper/paper/getQuestions',
    method: 'post',
    data: data
  })
}

// 抽题组卷预览各题型可用题量
export function countQuestions(data) {
  return request({
    url: '/paper/paper/countQuestions',
    method: 'post',
    data: data
  })
}


// 导出对应试卷所有考生考试列表
export function exportPapers(id) {
  return request({
    url: '/paper/paper/exportPapers/' + id,
    method: 'get'
  })
}

// 导出对应试卷所有考生考试进度监测
export function exportMonitor(uuid) {
  return request({
    url: '/paper/paper/exportMonitor/' + uuid,
    method: 'get'
  })
}

// 下载导出文件
export function downLoadExport(uuid) {
  return request({
    url: '/paper/paper/downLoadExport/' + uuid,
    method: 'get'
  })
}

// 切屏上报（防作弊），duration 为本次切屏时长（秒）
export function reportSwitch(paperId, duration) {
  return request({
    url: '/paper/exam/reportSwitch/' + paperId,
    method: 'post',
    params: { duration: duration || 0 }
  })
}

// 监考：查询某试卷全部考生答卷状态（含未交卷）
export function listMonitorExaminee(paperId) {
  return request({
    url: '/paper/exam/monitor/' + paperId,
    method: 'get'
  })
}

// 考试管理：试卷列表（含考生数/平均分/及格率统计）
export function listPaperManage(query) {
  return request({
    url: '/paper/exam/manageList',
    method: 'get',
    params: query
  })
}

// 管理员查看指定考生答卷详情（含题目、作答、正确答案、得分）
export function viewAnswerSheet(paperId, userId) {
  return request({
    url: '/paper/exam/viewAnswerSheet/' + paperId + '/' + userId,
    method: 'get'
  })
}

// 强制收卷
export function forceSubmit(paperId, userId) {
  return request({
    url: '/paper/exam/forceSubmit/' + paperId + '/' + userId,
    method: 'post'
  })
}

// 退回重答
export function rollback(paperId, userId) {
  return request({
    url: '/paper/exam/rollback/' + paperId + '/' + userId,
    method: 'post'
  })
}
// 查询生效公告（scene=login 登录弹窗；scene=exam 考前必读）
export function getActiveNotices(scene) {
  return request({
    url: '/paper/notice/active',
    method: 'get',
    params: { scene }
  })
}
