<template>
  <div class="app-container">
    <!-- 搜索 -->
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="试卷名称" prop="paperName">
        <el-input
          v-model="queryParams.paperName"
          placeholder="请输入试卷名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="试卷状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable>
          <el-option
            v-for="dict in dict.type.paper_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="试卷类型" prop="paperType">
        <el-select v-model="queryParams.paperType" placeholder="全部类型" clearable>
          <el-option
            v-for="dict in dict.type.paper_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          :disabled="!selectedPaperId"
          @click="handleExport"
          v-hasPermi="['paper:exam:exportExaminee']"
        >导出成绩</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="paperList" @row-click="handleRowClick" :highlight-current-row="true">
      <el-table-column label="编号" align="center" prop="id" width="70" />
      <el-table-column label="试卷名称" align="center" prop="paperName" min-width="160" :show-overflow-tooltip="true" />
      <el-table-column label="类型" align="center" prop="paperType" width="90">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_type" :value="scope.row.paperType" />
        </template>
      </el-table-column>
      <el-table-column label="考试时间" align="center" min-width="230">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.beginTime) }} ~ {{ parseTime(scope.row.endTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="时长" align="center" prop="duration" width="70">
        <template slot-scope="scope">{{ scope.row.duration }}分</template>
      </el-table-column>
      <el-table-column label="满分" align="center" prop="paperScore" width="70" />
      <el-table-column label="状态" align="center" prop="status" width="90">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="180" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-monitor"
            @click.stop="handleMonitor(scope.row)"
            v-hasPermi="['paper:exam:forceSubmit']"
          >监考</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-data-analysis"
            @click.stop="handleViewStats(scope.row)"
            v-hasPermi="['paper:report:list']"
          >统计</el-button>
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

    <!-- 监考：查看该试卷全部考生答卷状态，支持强制收卷/退回重答 -->
    <el-dialog :title="'监考 - ' + monitorPaperName" :visible.sync="monitorOpen" width="80%" append-to-body @close="stopMonitorTimer">
      <el-table v-loading="monitorLoading" :data="monitorList" size="mini" border>
        <el-table-column label="考生" align="center" prop="nickName" :show-overflow-tooltip="true" />
        <el-table-column label="账号" align="center" prop="userName" :show-overflow-tooltip="true" />
        <el-table-column label="部门" align="center" prop="deptName" :show-overflow-tooltip="true" />
        <el-table-column label="答卷状态" align="center" width="100">
          <template slot-scope="scope">
            <dict-tag :options="dict.type.grade_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="交卷时间" align="center" prop="submitTime" width="160">
          <template slot-scope="scope">
            <span>{{ formatSubmitTime(scope.row.submitTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="得分" align="center" prop="totalScore" width="80" />
        <el-table-column label="切屏" align="center" prop="switchCount" width="70" />
        <el-table-column label="切屏时长" align="center" width="90">
          <template slot-scope="scope">
            <span v-if="scope.row.switchDuration">{{ formatSwitchDuration(scope.row.switchDuration) }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="强制收卷" align="center" width="90">
          <template slot-scope="scope">
            <span v-if="scope.row.forceSubmit == '1'">是</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="160" class-name="small-padding fixed-width">
          <template slot-scope="scope">
            <el-button
              v-if="scope.row.status == '0'"
              size="mini"
              type="text"
              icon="el-icon-alarm-clock"
              @click="handleForceSubmit(scope.row)"
              v-hasPermi="['paper:exam:forceSubmit']"
            >强制收卷</el-button>
            <el-button
              v-if="scope.row.status != '0'"
              size="mini"
              type="text"
              icon="el-icon-refresh-left"
              @click="handleRollback(scope.row)"
              v-hasPermi="['paper:exam:rollback']"
            >退回重答</el-button>
          </template>
        </el-table-column>
      </el-table>
      <span slot="footer" class="dialog-footer">
        <el-button @click="monitorOpen = false">关 闭</el-button>
        <span class="monitor-refresh-tip">每 10 秒自动刷新<template v-if="monitorRefreshTime"> · 上次更新 {{ monitorRefreshTime }}</template></span>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { listPaperManage, listMonitorExaminee, forceSubmit, rollback } from "@/api/paper/paper";

export default {
  name: "ExamManage",
  dicts: ['paper_status', 'paper_type', 'grade_status'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 试卷列表
      paperList: [],
      // 当前选中的试卷（用于导出成绩）
      selectedPaperId: null,
      // 监考弹窗
      monitorOpen: false,
      monitorLoading: false,
      monitorPaperId: null,
      monitorPaperName: '',
      monitorList: [],
      monitorTimer: null,
      monitorRefreshTime: '',
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        paperName: null,
        status: null,
        paperType: null
      }
    };
  },
  created() {
    this.getList();
  },
  beforeDestroy() {
    this.stopMonitorTimer();
  },
  methods: {
    /** 交卷时间格式化，空值显示 - */
    formatSubmitTime(value) {
      if (!value) return '-';
      return this.parseTime(value, '{y}-{m}-{d} {h}:{i}:{s}');
    },
    /** 秒数格式化为「X分X秒」 */
    formatSwitchDuration(sec) {
      sec = Math.max(0, sec || 0);
      const m = Math.floor(sec / 60);
      const s = sec % 60;
      return m > 0 ? (m + '分' + s + '秒') : (s + '秒');
    },
    /** 查询考试管理列表 */
    getList() {
      this.loading = true;
      // 翻页/查询后当前列表已变化，重置选中项，避免导出上一页选中的试卷
      this.selectedPaperId = null;
      listPaperManage(this.queryParams).then(response => {
        this.paperList = response.rows;
        this.total = response.total;
        this.loading = false;
      }).catch(() => {
        this.loading = false;
      });
    },
    /** 搜索 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    /** 点击行：记录当前试卷，供导出成绩使用 */
    handleRowClick(row) {
      this.selectedPaperId = row.id;
    },
    /** 跳转到统计报表页（定位到该试卷的单场次统计） */
    handleViewStats(row) {
      this.$router.push({ path: '/paper/report', query: { paperId: row.id } });
    },
    /** 导出该试卷的考生答卷 */
    handleExport() {
      if (!this.selectedPaperId) {
        this.$modal.msgWarning('请先点击选择一行试卷');
        return;
      }
      // 校验选中试卷仍在当前列表中，防止翻页后导出到上一页的试卷
      if (!this.paperList.some(item => item.id === this.selectedPaperId)) {
        this.$modal.msgWarning('所选试卷已不在当前列表，请重新选择');
        this.selectedPaperId = null;
        return;
      }
      this.download('/paper/exam/exportExaminee', {
        paperId: this.selectedPaperId
      }, `考生答卷_${this.selectedPaperId}_${new Date().getTime()}.xlsx`);
    },
    /** 打开监考弹窗 */
    handleMonitor(row) {
      this.monitorPaperId = row.id;
      this.monitorPaperName = row.paperName;
      this.monitorOpen = true;
      this.getMonitorList();
      // 开启实时轮询：每 10 秒静默刷新考生状态（切屏/交卷即时可见）
      this.stopMonitorTimer();
      this.monitorTimer = setInterval(() => {
        this.getMonitorList(true);
      }, 10000);
    },
    /** 停止监考轮询 */
    stopMonitorTimer() {
      if (this.monitorTimer) {
        clearInterval(this.monitorTimer);
        this.monitorTimer = null;
      }
    },
    /** 查询该试卷全部考生答卷状态（含未交卷）；silent=true 静默刷新不闪 loading */
    getMonitorList(silent) {
      if (!silent) this.monitorLoading = true;
      listMonitorExaminee(this.monitorPaperId).then(response => {
        this.monitorList = response.data || [];
        this.monitorLoading = false;
        this.monitorRefreshTime = new Date().toLocaleTimeString();
      }).catch(() => {
        this.monitorLoading = false;
      });
    },
    /** 强制收卷 */
    handleForceSubmit(row) {
      const name = row.nickName || row.userName;
      this.$modal.confirm('确认强制收取考生「' + name + '」的试卷？收卷后系统自动判分。').then(() => {
        return forceSubmit(this.monitorPaperId, row.userId);
      }).then(() => {
        this.$modal.msgSuccess("已强制收卷");
        this.getMonitorList();
        this.getList();
      }).catch(() => {});
    },
    /** 退回重答：仅已交卷(1)/已判分(2)可操作，二次确认避免误清成绩 */
    handleRollback(row) {
      const name = row.nickName || row.userName;
      if (!['1', '2'].includes(String(row.status))) {
        this.$modal.msgWarning('该考生尚未交卷，无需退回重答');
        return;
      }
      const tip = String(row.status) === '2'
        ? '考生「' + name + '」已判分，退回将清空其答卷与成绩，确认继续？'
        : '确认退回考生「' + name + '」的答卷？将清空其暂存答案，需重新作答。';
      this.$modal.confirm(tip).then(() => {
        return rollback(this.monitorPaperId, row.userId);
      }).then(() => {
        this.$modal.msgSuccess("已退回重答");
        this.getMonitorList();
        this.getList();
      }).catch(() => {});
    }
  }
};
</script>

<style lang="scss" scoped>
.monitor-refresh-tip {
  margin-left: 12px;
  font-size: 12px;
  color: #6b7a72;
}
</style>
