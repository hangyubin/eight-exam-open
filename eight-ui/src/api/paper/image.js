import request from '@/utils/request'

// 查询考生镜像采集明细列表
export function listImage(query) {
  return request({
    url: '/exam/image/list',
    method: 'get',
    params: query
  })
}

// 查询考生镜像采集明细详细
export function getImage(id) {
  return request({
    url: '/exam/image/' + id,
    method: 'get'
  })
}

// 删除考生镜像采集明细
export function delImage(id) {
  return request({
    url: '/exam/image/' + id,
    method: 'delete'
  })
}
