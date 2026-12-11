<template>
  <div class="portal-score">
    <div class="portal-header">
      <h2>我的成绩</h2>
      <p class="portal-tip">查询历次考试的成绩与答卷状态</p>
    </div>
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch">
      <el-form-item label="试卷名称" prop="paperName">
        <el-input
          v-model="queryParams.paperName"
          placeholder="试卷名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="recordList" border>
      <el-table-column label="试卷名称" align="center" prop="paperName" show-overflow-tooltip />
      <el-table-column label="得分" align="center" width="110">
        <template slot-scope="scope">
          <span class="score-cell" :class="scoreClass(scope.row)">{{ scope.row.totalScore }}</span>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" align="center" prop="submitTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.submitTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="判分时间" align="center" prop="gradeTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.gradeTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="120">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="viewDetail(scope.row)">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>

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
import { listPaperRecord } from '@/api/paper/paper'

export default {
  name: 'PortalScore',
  data() {
    return {
      loading: true,
      showSearch: true,
      recordList: [],
      total: 0,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        paperName: null
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listPaperRecord(this.queryParams).then(response => {
        this.recordList = response.rows
        this.total = response.total
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    viewDetail(row) {
      // 考试未结束时不允许查看答卷明细（无结束时间的长期考试除外）
      const endTime = row.endTime ? Date.parse(String(row.endTime).replace(/-/g, '/')) : NaN
      if (!isNaN(endTime) && endTime > Date.now()) {
        this.$message.warning('考试结束后才能查看答卷明细')
        return
      }
      this.$router.push('/examcenter/recordInfo/paper/' + row.paperId)
    },
    scoreClass(row) {
      const score = parseFloat(row.totalScore) || 0;
      const passLine = parseFloat(row.passLine);
      if (!isNaN(passLine) && passLine > 0) {
        // 按试卷满分 60% 折算的及格线判断，避免不同满分的试卷用同一套阈值
        if (score >= passLine) return score >= passLine * 1.2 ? 'score-high' : 'score-mid';
        return 'score-low';
      }
      if (score >= 80) return 'score-high';
      if (score >= 60) return 'score-mid';
      return 'score-low';
    }
  }
}
</script>

<style lang="scss" scoped>
.portal-score {
  max-width: 1100px;
  margin: 0 auto;
  animation: fade-in 0.4s ease;
}

@keyframes fade-in {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.portal-header {
  margin-bottom: 18px;
  padding: 18px 22px;
  background: linear-gradient(135deg, #ffffff 0%, #f5faf8 100%);
  border-radius: 12px;
  border: 1px solid #d6ede2;
  box-shadow: 0 2px 12px rgba(26, 107, 84, 0.06);

  h2 {
    margin: 0 0 6px 0;
    color: #1a6b54;
    font-size: 20px;
    font-weight: 700;
  }

  .portal-tip {
    margin: 0;
    font-size: 13px;
    color: #6b7a72;
  }
}

.score-cell {
  font-weight: 700;
  font-size: 15px;
  padding: 2px 12px;
  border-radius: 14px;
  display: inline-block;
}
.score-high {
  color: #fff;
  background: linear-gradient(135deg, #30B08F, #2a9a7c);
}
.score-mid {
  color: #fff;
  background: linear-gradient(135deg, #e6a23c, #ebb563);
}
.score-low {
  color: #fff;
  background: linear-gradient(135deg, #f56c6c, #f78989);
}

::v-deep .el-table {
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid #eef2f0;

  th.el-table__cell {
    background: #f5faf8;
    color: #1a6b54;
    font-weight: 600;
    border-bottom: 2px solid #d6ede2;
  }

  .el-table__row:hover > td {
    background: #f0faf5 !important;
  }
}
</style>
