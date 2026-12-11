import request from '@/utils/request'

// 查询课程列表（管理端）
export function listCourse(query) {
  return request({
    url: '/learn/course/list',
    method: 'get',
    params: query
  })
}

// 查询课程详细（管理端）
export function getCourse(courseId) {
  return request({
    url: '/learn/course/' + courseId,
    method: 'get'
  })
}

// 新增课程
export function addCourse(data) {
  return request({
    url: '/learn/course',
    method: 'post',
    data: data
  })
}

// 修改课程
export function updateCourse(data) {
  return request({
    url: '/learn/course',
    method: 'put',
    data: data
  })
}

// 删除课程
export function delCourse(courseId) {
  return request({
    url: '/learn/course/' + courseId,
    method: 'delete'
  })
}

// 查询已发布课程列表（考生端）
export function publicListCourse(query) {
  return request({
    url: '/learn/course/publicList',
    method: 'get',
    params: query
  })
}

// 查询课程详情（考生端）
export function publicCourse(courseId) {
  return request({
    url: '/learn/course/public/' + courseId,
    method: 'get'
  })
}
