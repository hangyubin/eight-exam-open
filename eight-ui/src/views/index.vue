<template>
  <div class="dashboard-editor-container">

    <!-- 系统概况页头 -->
    <div class="overview-card">
      <div class="overview-left">
        <div class="overview-title">系统概况</div>
        <div class="overview-sub">欢迎回来，{{ userName }} · {{ today }}</div>
      </div>
      <svg-icon icon-class="dashboard" class-name="overview-icon" />
    </div>

    <panel-group :stats="stats" />

    <el-row :gutter="16" type="flex" class="stat-row">
      <!-- 题型分布 -->
      <el-col :xs="24" :lg="14">
        <el-card shadow="hover" class="stat-card">
          <div slot="header" class="card-header"><b>题型分布</b><span class="card-sub">共 {{ stats.questions }} 道试题</span></div>
          <div v-if="typeStats.length" class="type-grid">
            <div v-for="(t, idx) in typeStats" :key="t.code" class="type-chip" :class="{ 'type-zero': t.total === 0 }">
              <div class="type-name">{{ t.name }}</div>
              <div class="type-num" :style="{ color: typeColor(idx) }">{{ t.total }}</div>
              <div class="type-bar">
                <div class="type-bar-inner" :style="{ width: barWidth(t.total), background: typeColor(idx) }" />
              </div>
            </div>
          </div>
          <div v-else class="empty-tip">暂无数据</div>
        </el-card>
      </el-col>
      <!-- 服务器概况（仅管理员） -->
      <el-col v-if="isAdmin" :xs="24" :lg="10">
        <el-card shadow="hover" class="stat-card">
          <div slot="header" class="card-header">
            <b>服务器概况</b><span class="card-sub">{{ serverInfo.osName }}</span>
            <span class="live-badge"><i class="dot" />实时</span>
          </div>
          <div v-if="serverLoaded" class="server-grid">
            <div class="server-item">
              <div class="server-label">CPU 使用率</div>
              <el-progress :percentage="serverInfo.cpu" :stroke-width="10" :width="74" type="circle" :color="progressColor" class="server-progress" />
            </div>
            <div class="server-item">
              <div class="server-label">内存使用率</div>
              <el-progress :percentage="serverInfo.mem" :stroke-width="10" :width="74" type="circle" :color="progressColor" class="server-progress" />
            </div>
            <div class="server-item">
              <div class="server-label">磁盘占用</div>
              <el-progress :percentage="serverInfo.disk" :stroke-width="10" :width="74" type="circle" :color="progressColor" class="server-progress" />
            </div>
            <div class="server-item">
              <div class="server-label">运行时长</div>
              <div class="server-runtime">
                <svg-icon icon-class="time" class-name="runtime-icon" />
                <div class="runtime-text">{{ serverInfo.runTime }}</div>
              </div>
            </div>
          </div>
          <div v-else v-loading="true" class="server-loading" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 在线用户（仅管理员） -->
    <el-card v-if="isAdmin" shadow="hover" class="stat-card online-card">
      <div slot="header" class="card-header">
        <b>在线用户</b><span class="card-sub">当前 {{ onlineList.length }} 人在线</span>
        <el-button class="header-btn" size="mini" icon="el-icon-refresh" @click="loadOnline">刷新</el-button>
      </div>
      <el-table :data="onlineList" size="small" max-height="300" stripe class="online-table">
        <el-table-column label="用户" min-width="150">
          <template slot-scope="scope">
            <div class="user-cell">
              <span class="user-avatar">{{ (scope.row.nickName || scope.row.userName || '?').charAt(0).toUpperCase() }}</span>
              <span class="user-name">
                {{ scope.row.nickName || scope.row.userName }}
                <span v-if="scope.row.nickName && scope.row.userName" class="user-account">{{ scope.row.userName }}</span>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template>
            <span class="online-badge"><i class="dot" />在线</span>
          </template>
        </el-table-column>
        <el-table-column label="登录 IP" min-width="170" :show-overflow-tooltip="true">
          <template slot-scope="scope">
            <span class="ip-text">{{ scope.row.ipaddr }}</span>
            <span v-if="showLocation(scope.row.loginLocation)" class="loc-text">（{{ scope.row.loginLocation }}）</span>
          </template>
        </el-table-column>
        <el-table-column label="浏览器" prop="browser" min-width="100" :show-overflow-tooltip="true" />
        <el-table-column label="登录时间" prop="loginTime" min-width="140">
          <template slot-scope="scope">
            <span class="time-cell">{{ parseTime(scope.row.loginTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template slot-scope="scope">
            <el-button v-hasPermi="['monitor:online:forceLogout']" size="mini" type="text" icon="el-icon-delete" class="logout-btn" @click="handleForceLogout(scope.row)">强退</el-button>
          </template>
        </el-table-column>
        <div slot="empty">
          <div class="table-empty">
            <svg-icon icon-class="peoples" class-name="empty-icon" />
            <div>暂无在线用户</div>
          </div>
        </div>
      </el-table>
    </el-card>

    <!-- 登录公告弹窗：仅提示未读过的公告，关闭后不再弹出 -->
    <el-dialog title="通知公告" :visible.sync="noticeOpen" width="560px" :close-on-click-modal="false" append-to-body>
      <div v-for="item in noticeList" :key="item.noticeId" class="notice-item">
        <div class="notice-item-title">{{ item.noticeTitle }}</div>
        <div class="notice-item-content" v-html="safe(item.noticeContent)"></div>
      </div>
      <div slot="footer">
        <el-button type="primary" @click="closeNotice">知道了</el-button>
      </div>
    </el-dialog>

  </div>
</template>

<script>
import PanelGroup from './dashboard/PanelGroup'
import { listRepo } from '@/api/paper/repo'
import { listQuestion } from '@/api/paper/question'
import { listPaper, getActiveNotices } from '@/api/paper/paper'
import { allocatedUserList, listRole } from '@/api/system/role'
import { list as listOnline, forceLogout } from '@/api/monitor/online'
import { getServer } from '@/api/monitor/server'
import { safeHtml } from '@/utils/safeHtml'

/* 题型配色（柔和医疗风） */
const TYPE_COLORS = ['#1a7f64', '#5b8ff9', '#e69500', '#9254de', '#36a3f7', '#f4516c',
  '#34bfa3', '#7986cb', '#d98b5f', '#26c6da', '#ef6c00', '#66bb6a']

/* 后端返回的容量是带单位的字符串（如 "26.0 GB"），先换算成字节再比较，避免 GB/MB/KB 混算 */
function toBytes(size) {
  if (typeof size === 'number') return size
  const matched = /^([\d.]+)\s*(B|KB|MB|GB|TB|PB)$/i.exec(String(size || '').trim())
  if (!matched) return 0
  const units = { B: 1, KB: 1024, MB: 1024 ** 2, GB: 1024 ** 3, TB: 1024 ** 4, PB: 1024 ** 5 }
  return parseFloat(matched[1]) * units[matched[2].toUpperCase()]
}

export default {
  name: 'Index',
  components: { PanelGroup },
  data() {
    return {
      userName: this.$store.getters.name,
      stats: { examinees: 0, papers: 0, repos: 0, questions: 0 },
      typeStats: [],
      serverLoaded: false,
      serverTimer: null,
      serverInfo: { osName: '', cpu: 0, mem: 0, disk: 0, runTime: '—' },
      onlineList: [],
      noticeOpen: false,
      noticeList: []
    }
  },
  computed: {
    isAdmin() {
      return this.$store.getters.roles.includes('admin')
    },
    today() {
      const d = new Date()
      const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
      return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${week}`
    },
    maxTypeTotal() {
      return Math.max(...this.typeStats.map(t => t.total), 1)
    }
  },
  created() {
    this.loadStats()
    this.loadTypeStats()
    if (this.isAdmin) {
      this.loadServer()
      this.loadOnline()
      /* 服务器概况每 5 秒轮询一次，实时刷新 */
      this.serverTimer = setInterval(this.loadServer, 5000)
    }
    this.loadNotices()
  },
  beforeDestroy() {
    this.stopServerPolling()
  },
  deactivated() {
    // keep-alive 缓存时停止轮询，避免页面不可见仍持续请求
    this.stopServerPolling()
  },
  activated() {
    if (this.isAdmin && !this.serverTimer) {
      this.loadServer()
      this.serverTimer = setInterval(this.loadServer, 5000)
    }
  },
  methods: {
    safe(html) {
      return safeHtml(html)
    },
    stopServerPolling() {
      if (this.serverTimer) {
        clearInterval(this.serverTimer)
        this.serverTimer = null
      }
    },
    typeColor(idx) {
      return TYPE_COLORS[idx % TYPE_COLORS.length]
    },
    barWidth(total) {
      return Math.round(total / this.maxTypeTotal * 100) + '%'
    },
    /* 进度条颜色：>80% 红色告警，>60% 橙色关注，其余主题绿 */
    progressColor(pct) {
      if (pct > 80) return '#f56c6c'
      if (pct > 60) return '#e6a23c'
      return '#1a7f64'
    },
    /* 登录公告：拉取生效中的通知/公告，过滤本地已读，弹出未读部分 */
    loadNotices() {
      getActiveNotices('login').then(res => {
        const dismissed = JSON.parse(localStorage.getItem('exam_notice_dismissed') || '[]')
        this.noticeList = (res.data || []).filter(n => dismissed.indexOf(n.noticeId) === -1)
        this.noticeOpen = this.noticeList.length > 0
      }).catch(() => {})
    },
    /* 关闭公告并记录已读，避免每次登录重复弹出 */
    closeNotice() {
      const dismissed = JSON.parse(localStorage.getItem('exam_notice_dismissed') || '[]')
      this.noticeList.forEach(n => {
        if (dismissed.indexOf(n.noticeId) === -1) {
          dismissed.push(n.noticeId)
        }
      })
      localStorage.setItem('exam_notice_dismissed', JSON.stringify(dismissed))
      this.noticeOpen = false
    },
    /* 用现有分页接口的 total 作为真实统计；无权限（考生角色登录）时静默置 0 */
    loadStats() {
      const count = (promise, key) => promise
        .then(res => { this.stats[key] = res.total || 0 })
        .catch(() => { this.stats[key] = 0 })
      // 应考人数按角色 key=examinee 动态取角色 id，避免生产库角色 id 变动后统计失真
      listRole({ pageNum: 1, pageSize: 100 }).then(res => {
        const role = (res.rows || []).find(r => r.roleKey === 'examinee')
        if (role) {
          count(allocatedUserList({ roleId: role.roleId, pageNum: 1, pageSize: 1 }), 'examinees')
        } else {
          this.stats.examinees = 0
        }
      }).catch(() => { this.stats.examinees = 0 })
      count(listPaper({ pageNum: 1, pageSize: 1 }), 'papers')
      count(listQuestion({ pageNum: 1, pageSize: 1 }), 'questions')
      // 题库列表接口不分页（返回 data 数组而非 total），按数组长度统计
      listRepo().then(res => {
        this.stats.repos = Array.isArray(res.data) ? res.data.length : (res.total || 0)
      }).catch(() => { this.stats.repos = 0 })
    },
    /* 各题型数量：以 question_type 字典启用的题型为准（与试题管理下拉一致），
       复用试题分页接口的 total；无试题权限的角色不展示 */
    loadTypeStats() {
      if (!this.$auth.hasPermi('paper:question:list')) return
      this.getDicts('question_type').then(res => {
        const types = (res.data || []).filter(d => d.status === '0')
        return Promise.all(types.map(d =>
          listQuestion({ pageNum: 1, pageSize: 1, questionType: d.dictValue })
            .then(r => ({ code: d.dictValue, name: d.dictLabel, total: r.total || 0 }))
            .catch(() => ({ code: d.dictValue, name: d.dictLabel, total: 0 }))
        ))
      }).then(list => { this.typeStats = list || [] }).catch(() => {})
    },
    /* 服务器概况：CPU/内存/磁盘/运行时长 */
    loadServer() {
      getServer().then(res => {
        const d = res.data || {}
        const mem = d.mem || {}
        const jvm = d.jvm || {}
        // 磁盘占用：取容量最大的挂载点（真实系统盘 / 数据盘）的使用率。
        // 原实现把所有挂载点的 parseFloat 结果直接相加，把 GB、MB、KB 混算在一起，
        // 再叠加 /dev/shm、/run 等 tmpfs 虚拟分区，导致占用率严重失真（显示 100%）。
        const diskFile = (d.sysFiles || [])
          .map(f => ({ total: toBytes(f.total), usage: Number(f.usage) }))
          .filter(f => f.total > 0 && !isNaN(f.usage))
          .sort((a, b) => b.total - a.total)[0]
        const disk = diskFile ? Math.min(100, Math.max(0, Math.round(diskFile.usage))) : 0
        this.serverInfo = {
          osName: (d.sys && d.sys.osName) || '',
          cpu: Math.round((d.cpu && d.cpu.used) || 0),
          mem: Math.round(mem.usage != null ? mem.usage : (mem.total ? mem.used / mem.total * 100 : 0)),
          disk: disk,
          runTime: jvm.runTime || '—'
        }
        this.serverLoaded = true
      }).catch(() => {})
    },
    /* 在线用户列表 */
    loadOnline() {
      listOnline().then(res => {
        this.onlineList = res.rows || []
      }).catch(() => {})
    },
    /* 地点标签仅在外网解析出真实省市时显示，内网IP/未知等笼统文案隐藏 */
    showLocation(location) {
      return location && ['内网IP', '未知', 'XX XX'].indexOf(location) === -1
    },
    /* 强退在线用户 */
    handleForceLogout(row) {
      this.$confirm('确认强退用户「' + (row.nickName || row.userName) + '」吗？', '警告', { type: 'warning' }).then(() => {
        return forceLogout(row.tokenId)
      }).then(() => {
        this.$modal.msgSuccess('强退成功')
        this.loadOnline()
      }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.dashboard-editor-container {
  padding: 24px;
  background-color: rgb(240, 242, 245);
  min-height: calc(100vh - 84px);
}

/* ===== 页头 ===== */
.overview-card {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(120deg, #1a7f64 0%, #2ba685 60%, #3ec69f 100%);
  border-radius: 10px;
  color: #fff;
  padding: 22px 28px;
  margin-bottom: 18px;
  box-shadow: 4px 4px 24px rgba(26, 127, 100, .25);

  /* 装饰圆 */
  &::before, &::after {
    content: '';
    position: absolute;
    border-radius: 50%;
    background: rgba(255, 255, 255, .08);
  }
  &::before { width: 180px; height: 180px; right: -40px; top: -80px; }
  &::after { width: 110px; height: 110px; right: 130px; bottom: -60px; }

  .overview-title {
    font-size: 21px;
    font-weight: bold;
    letter-spacing: 1px;
    margin-bottom: 6px;
  }

  .overview-sub {
    font-size: 13px;
    opacity: .88;
  }

  .overview-icon {
    position: relative;
    z-index: 1;
    font-size: 42px;
    opacity: .9;
    margin-right: 60px;
  }
}

/* ===== 题型分布 / 服务器概况：同行等高 ===== */
.stat-row {
  align-items: stretch;

  .el-col { display: flex; }

  .stat-card {
    flex: 1;
    display: flex;
    flex-direction: column;

    ::v-deep .el-card__body {
      flex: 1;
      display: flex;
      flex-direction: column;
      justify-content: center;
    }
  }
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 10px;

  .card-header {
    display: flex;
    align-items: center;

    /* 主题色小竖条 */
    &::before {
      content: '';
      width: 4px;
      height: 15px;
      border-radius: 2px;
      background: linear-gradient(180deg, #1a7f64, #3ec69f);
      margin-right: 8px;
    }

    b { font-size: 15px; }
    .card-sub { margin-left: 10px; font-size: 12px; color: #909399; }
    .header-btn { margin-left: auto; }

    /* 实时刷新指示 */
    .live-badge {
      margin-left: auto;
      display: inline-flex;
      align-items: center;
      font-size: 12px;
      color: #1a7f64;
      background: #e8f5f0;
      border-radius: 10px;
      padding: 1px 10px;
      font-weight: normal;

      .dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: #34bfa3;
        margin-right: 5px;
        animation: pulse 1.6s infinite;
      }
    }
  }
}

/* ===== 题型分布 ===== */
.type-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(118px, 1fr));
  gap: 12px;
  align-content: center;

  .type-chip {
    background: #fafcfb;
    border: 1px solid #e8f1ed;
    border-radius: 10px;
    padding: 12px 10px 10px;
    text-align: center;
    transition: transform .2s, box-shadow .2s, border-color .2s;

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 6px 16px rgba(26, 127, 100, .14);
      border-color: #bcd9cf;
    }

    &.type-zero { opacity: .42; }

    .type-name {
      font-size: 12px;
      color: #606266;
      margin-bottom: 4px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .type-num {
      font-size: 22px;
      font-weight: 700;
      line-height: 1.3;
      font-variant-numeric: tabular-nums;
    }

    .type-bar {
      height: 4px;
      border-radius: 2px;
      background: #edf3f0;
      margin-top: 8px;
      overflow: hidden;

      .type-bar-inner {
        height: 100%;
        border-radius: 2px;
        transition: width .6s ease;
      }
    }
  }
}

.empty-tip { color: #909399; font-size: 13px; padding: 8px 0; }

/* ===== 服务器概况 ===== */
.server-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  grid-auto-rows: 1fr;
  gap: 10px;

  .server-item {
    background: #fafcfb;
    border: 1px solid #e8f1ed;
    border-radius: 10px;
    padding: 12px 6px;
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;

    .server-label {
      font-size: 12px;
      color: #909399;
      margin-bottom: 8px;
    }

    .server-progress {
      ::v-deep .el-progress__text {
        font-size: 14px !important;
        font-weight: 700;
        color: #303133;
      }
    }

    .server-runtime {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 74px;

      .runtime-icon {
        font-size: 24px;
        color: #1a7f64;
        margin-bottom: 8px;
      }

      .runtime-text {
        font-size: 13px;
        font-weight: 700;
        color: #303133;
        line-height: 1.4;
      }
    }
  }
}

.server-loading { height: 130px; }

/* ===== 在线用户表 ===== */
.online-card {
  .online-table {
    border-radius: 8px;

    ::v-deep th.el-table__cell {
      background: #f4faf7;
      color: #303133;
      font-weight: 600;
    }

    ::v-deep .el-table__row td.el-table__cell {
      padding: 8px 0;
    }
  }

  .user-cell {
    display: flex;
    align-items: center;

    .user-avatar {
      flex-shrink: 0;
      width: 26px;
      height: 26px;
      line-height: 26px;
      border-radius: 50%;
      text-align: center;
      color: #fff;
      font-size: 12px;
      font-weight: 700;
      background: linear-gradient(135deg, #1a7f64, #3ec69f);
      margin-right: 8px;
    }

    .user-name {
      font-weight: 600;
      color: #303133;
      display: flex;
      flex-direction: column;
      line-height: 1.3;
    }

    .user-account {
      font-weight: 400;
      font-size: 11px;
      color: #909399;
    }
  }

  .online-badge {
    display: inline-flex;
    align-items: center;
    font-size: 12px;
    color: #1a7f64;
    background: #e8f5f0;
    border-radius: 10px;
    padding: 1px 10px;

    .dot {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: #34bfa3;
      margin-right: 5px;
      animation: pulse 1.6s infinite;
    }
  }

  .time-cell { color: #606266; }

  .ip-text { font-weight: 600; color: #303133; }
  .loc-text { color: #909399; font-size: 12px; }

  .logout-btn { color: #f4516c; }

  .table-empty {
    padding: 18px 0;
    color: #909399;
    font-size: 13px;

    .empty-icon { font-size: 34px; color: #c9dfd7; margin-bottom: 8px; }
  }
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(52, 191, 163, .5); }
  70% { box-shadow: 0 0 0 5px rgba(52, 191, 163, 0); }
  100% { box-shadow: 0 0 0 0 rgba(52, 191, 163, 0); }
}

.notice-item {
  margin-bottom: 16px;

  .notice-item-title {
    font-size: 15px;
    font-weight: bold;
    margin-bottom: 6px;
  }

  .notice-item-content {
    font-size: 14px;
    line-height: 1.7;
    color: #444;
  }
}
</style>
