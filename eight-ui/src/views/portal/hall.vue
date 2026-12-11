<template>
  <div class="portal-hall">
    <div class="portal-header">
      <h2>考试大厅</h2>
      <p class="portal-tip">请按时完成考试，考试期间请勿离开考试页面</p>
    </div>
    <div v-loading="loading" class="portal-cards">
      <el-empty v-if="!loading && paperList.length === 0" description="暂无可参加的考试"></el-empty>
      <el-card v-for="item in paperList" :key="item.id" class="exam-card" shadow="hover">
        <div slot="header" class="exam-card-header">
          <span class="exam-title">{{ item.paperName }}</span>
          <span class="exam-tags">
            <el-tag :type="timeTagType(item)" size="small">{{ timeText(item) }}</el-tag>
            <el-tag :type="statusTagType(item.gradeStatus)" size="small">{{ statusText(item.gradeStatus) }}</el-tag>
          </span>
        </div>
        <div class="exam-card-body">
          <!-- 已判分：卡片中央红色显示本人得分，分数下方双横线 -->
          <div v-if="String(item.gradeStatus) === '2' && item.myScore != null" class="exam-myscore">
            <span class="score-num">{{ item.myScore }}</span>
            <span class="score-lines"><i></i><i></i></span>
          </div>
          <div class="exam-meta">
            <span>时长：{{ item.duration }} 分钟</span>
            <span>总分：{{ item.paperScore }}</span>
          </div>
          <div class="exam-meta">
            <span>开始：{{ parseTime(item.beginTime) || '不限' }}</span>
            <span>结束：{{ parseTime(item.endTime) || '不限' }}</span>
          </div>
        </div>
        <div class="exam-card-footer">
          <!-- 已交卷/已判分：只允许查看答卷，不允许再次作答 -->
          <el-button v-if="isSubmitted(item)" type="success" size="small" plain @click="viewRecord(item)">查看答卷</el-button>
          <el-button v-else type="primary" size="small" :disabled="timeState(item) !== 'open'" @click="enterExam(item)">
            {{ enterButtonText(item) }}
          </el-button>
        </div>
      </el-card>
    </div>
    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script>
import { listPaperExam } from '@/api/paper/paper'

export default {
  name: 'PortalHall',
  data() {
    return {
      loading: true,
      paperList: [],
      total: 0,
      queryParams: {
        pageNum: 1,
        pageSize: 12
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listPaperExam(this.queryParams).then(response => {
        this.paperList = response.rows
        this.total = response.total
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    enterExam(row) {
      this.$router.push('/examcenter/examInfo/paper/' + row.id)
    },
    /** 是否已交卷：已交卷(1)/已判分(2) 不允许再次作答 */
    isSubmitted(row) {
      return ['1', '2'].includes(String(row.gradeStatus));
    },
    isExamOpen(row) {
      return this.timeState(row) === 'open';
    },
    /** 兼容 "yyyy-MM-dd HH:mm:ss"（Safari/iOS 需转成 / 分隔格式） */
    parseTimeValue(value) {
      if (!value) return 0;
      return Date.parse(String(value).replace(/-/g, '/'));
    },
    /** 考试时间状态：before 未开始 / open 可考 / after 已结束；任务试卷(2)不限时间 */
    timeState(row) {
      if (String(row.paperType) === '2') return 'open';
      const now = Date.now();
      const begin = this.parseTimeValue(row.beginTime);
      const end = this.parseTimeValue(row.endTime);
      if (begin && now < begin) return 'before';
      if (end && now > end) return 'after';
      return 'open';
    },
    timeText(row) {
      // 任务试卷长期开放，不随时间窗变化
      if (String(row.paperType) === '2') return '长期开放';
      return { before: '未开始', open: '进行中', after: '已结束' }[this.timeState(row)];
    },
    timeTagType(row) {
      return { before: 'info', open: 'success', after: 'info' }[this.timeState(row)];
    },
    enterButtonText(row) {
      return { before: '未开放', open: '进入考试', after: '已结束' }[this.timeState(row)];
    },
    viewRecord(row) {
      // 考试未结束时不允许查看答卷明细（任务试卷无结束时间，交卷后即可查看）
      if (String(row.paperType) !== '2' && this.timeState(row) !== 'after') {
        this.$message.warning('考试结束后才能查看答卷明细')
        return
      }
      this.$router.push('/examcenter/recordInfo/paper/' + row.id)
    },
    statusText(status) {
      const map = { '0': '未交卷', '1': '已交卷', '2': '已判分' }
      return map[status] || '未交卷'
    },
    statusTagType(status) {
      const map = { '0': 'info', '1': 'warning', '2': 'success' }
      return map[status] || 'info'
    }
  }
}
</script>

<style lang="scss" scoped>
/* 已判分卡片中央的红色得分（仿试卷红笔批分样式） */
.exam-myscore {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin: 4px 0 10px;

  .score-num {
    font-size: 30px;
    font-weight: 700;
    color: #e64545;
    line-height: 1.1;
    font-family: "Helvetica Neue", Arial, sans-serif;
    font-style: italic; /* 仿手写红笔批分，略微倾斜 */
    transform: rotate(-2deg);
  }

  .score-lines {
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-top: 5px;

    i {
      display: block;
      width: 76px;
      height: 2px;
      background: #e64545;
      border-radius: 1px;
      transform: rotate(-4deg); /* 双横线带斜度，仿红笔手绘 */

      & + i {
        margin-top: 4px;
        transform: rotate(-4deg) translateX(2px); /* 第二条略微错位，更自然 */
      }
    }
  }
}

.portal-hall {
  max-width: 1100px;
  margin: 0 auto;
  animation: fade-in 0.4s ease;
}

@keyframes fade-in {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.portal-header {
  position: relative;
  overflow: hidden;
  margin-bottom: 20px;
  padding: 22px 26px;
  background: linear-gradient(135deg, #1a6b54 0%, #2a9a7c 100%);
  border-radius: 12px;
  box-shadow: 0 6px 20px rgba(26, 107, 84, 0.18);

  /* 右上/右下装饰水印圆 */
  &::before,
  &::after {
    content: '';
    position: absolute;
    border-radius: 50%;
    pointer-events: none;
  }

  &::before {
    width: 170px;
    height: 170px;
    right: -45px;
    top: -80px;
    background: rgba(255, 255, 255, 0.07);
  }

  &::after {
    width: 100px;
    height: 100px;
    right: 96px;
    bottom: -62px;
    background: rgba(255, 255, 255, 0.05);
  }

  h2 {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: center;
    margin: 0 0 8px 0;
    color: #ffffff;
    font-size: 22px;
    font-weight: 700;
    letter-spacing: 1px;

    /* 标题左侧白色竖条装饰 */
    &::before {
      content: '';
      display: inline-block;
      width: 4px;
      height: 20px;
      margin-right: 10px;
      border-radius: 2px;
      background: rgba(255, 255, 255, 0.85);
    }
  }

  .portal-tip {
    position: relative;
    z-index: 1;
    margin: 0;
    padding-left: 14px;
    font-size: 13px;
    color: rgba(255, 255, 255, 0.82);
    letter-spacing: 0.3px;
  }
}

.portal-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.exam-card {
  width: calc(50% - 8px);
  box-sizing: border-box;
  border-radius: 12px;
  border: 1px solid #eef2f0;
  transition: transform 0.25s ease, box-shadow 0.25s ease, border-color 0.25s ease;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(26, 107, 84, 0.12);
    border-color: #d6ede2;
  }

  ::v-deep .el-card__header {
    padding: 14px 18px;
    background: #fafcfb;
    border-bottom: 1px solid #eef2f0;
  }

  ::v-deep .el-card__body {
    padding: 14px 18px;
  }
}

.exam-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .exam-title {
    font-weight: 600;
    font-size: 15px;
    color: #1a6b54;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    flex: 1;
    margin-right: 10px;
  }

  .exam-tags {
    flex-shrink: 0;
    display: flex;
    gap: 6px;
  }
}

.exam-card-body {
  .exam-meta {
    display: flex;
    justify-content: space-between;
    font-size: 13px;
    color: #6b7a72;
    margin-bottom: 6px;

    span:first-child {
      color: #3c4842;
      font-weight: 500;
    }
  }
}

.exam-card-footer {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
