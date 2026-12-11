import router from './router'
import store from './store'
import { Message } from 'element-ui'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { isRelogin } from '@/utils/request'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register']

// 视为"系统首页占位"的地址：登录后落到这些地址时，需按角色改投默认首页
const DEFAULT_ENTRY_PATHS = ['/', '/login', '/system/home']

// 动态路由只生成一次，避免无角色账号反复触发 GetInfo
let routeGenerated = false

/**
 * 拼出完整路径：子路由在若依里多为相对路径（如 'user'），需与父级拼接
 */
function joinPath(parentPath, path) {
  if (!path) {
    return parentPath || '/'
  }
  if (path.charAt(0) === '/') {
    return path
  }
  if (!parentPath || parentPath === '/') {
    return '/' + path
  }
  return parentPath + '/' + path
}

/**
 * 从动态路由中找出第一个可访问的叶子路由（返回绝对路径）
 * （用于后台角色：这些角色可能没有“系统概况”菜单，/system/home 并不存在）
 */
function firstAccessiblePath(routes, parentPath) {
  for (const route of routes || []) {
    if (route.hidden) {
      continue
    }
    const fullPath = joinPath(parentPath, route.path)
    if (route.children && route.children.length) {
      const childPath = firstAccessiblePath(route.children, fullPath)
      if (childPath) {
        return childPath
      }
    } else if (route.path && route.path !== '*' && !route.redirect) {
      return fullPath
    }
  }
  return ''
}

/** 根路径被重定向到不存在的地址时会落到 /404，这里还原出原始意图 */
function entryIntent(to) {
  if (to.path === '/404' && to.redirectedFrom && to.redirectedFrom.path === '/') {
    return '/'
  }
  return to.path
}

/**
 * 计算登录后的落地页：
 * - 考生/无角色账号去考试门户 /portal/list；
 * - 后台角色优先去第一个可访问菜单（有系统概况菜单即为 /system/home），
 *   避免首页菜单被移除后 /system/home 不存在导致 404。
 */
function resolveEntryPath(targetPath) {
  if (DEFAULT_ENTRY_PATHS.indexOf(targetPath) === -1) {
    return targetPath
  }
  const roles = store.getters.roles || []
  if (roles.includes('examinee') || roles.length === 0) {
    return '/portal/list'
  }
  return firstAccessiblePath(store.getters.sidebarRouters) || '/portal/list'
}

router.beforeEach((to, from, next) => {
  NProgress.start()
  if (getToken()) {
    to.meta.title && store.dispatch('settings/setTitle', to.meta.title)
    /* has token */
    if (store.getters.roles.length === 0 && !routeGenerated) {
      isRelogin.show = true
      store.dispatch('GetInfo').then(() => {
        isRelogin.show = false
        store.dispatch('GenerateRoutes').then(accessRoutes => {
          router.addRoutes(accessRoutes)
          routeGenerated = true
          next({ path: resolveEntryPath(entryIntent(to)), query: to.query, replace: true })
        }).catch(() => {
          // 菜单加载失败：复位登录态，回到登录页重新走一轮，避免卡在空白页
          isRelogin.show = false
          routeGenerated = false
          store.dispatch('LogOut').then(() => {
            Message.error('加载菜单失败，请重新登录')
            next({ path: '/login' })
          })
        })
      }).catch(err => {
        isRelogin.show = false
        routeGenerated = false
        store.dispatch('LogOut').then(() => {
          Message.error(err && err.message ? err.message : '登录状态已失效，请重新登录')
          next({ path: '/login' })
        })
      })
    } else if (store.getters.roles.length === 0) {
      /* 无角色账号：不再重复拉取用户信息，直接放行/改投门户 */
      if (DEFAULT_ENTRY_PATHS.indexOf(entryIntent(to)) !== -1) {
        next({ path: '/portal/list', replace: true })
      } else {
        next()
      }
    } else if (DEFAULT_ENTRY_PATHS.indexOf(entryIntent(to)) !== -1) {
      /* 首页占位地址：按角色改投真实可访问的页面，避免 404 */
      const targetPath = resolveEntryPath(entryIntent(to))
      if (targetPath === to.path) {
        next()
      } else {
        next({ path: targetPath, query: to.query, replace: true })
      }
    } else {
      next()
    }
  } else {
    // 没有token（退出登录后），下次登录需重新生成动态路由
    routeGenerated = false
    if (whiteList.indexOf(to.path) !== -1) {
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
