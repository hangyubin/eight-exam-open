<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="试卷编号" prop="paperId">
        <el-input
          v-model="queryParams.paperId"
          placeholder="试卷编号"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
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

    <el-table v-loading="loading" :data="examineeList">
      <el-table-column label="答卷编号" align="center" prop="id" />
      <el-table-column label="试卷编号" align="center" prop="paperId" />
      <el-table-column label="试卷" align="center" prop="paperName" />
      <el-table-column v-if="viewAll" label="考生" align="center" prop="nickName" />
      <el-table-column v-if="viewAll" label="账号" align="center" prop="userName" />
      <el-table-column v-if="viewAll" label="科室" align="center" prop="deptName" />
      <el-table-column label="答卷状态" align="center" prop="status">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.grade_status" :value="scope.row.status"/>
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
      <el-table-column label="总得分" align="center" prop="totalScore" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleMark(scope.row)"
            v-hasPermi="['paper:exam:record']"
          >明细</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script>
import { listPaperRecord} from "@/api/paper/paper";

export default {
  name: "Examinee",
  dicts: ['grade_status'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 考生答卷总表格数据
      examineeList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        paperId: null,
        paperName: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
      }
    };
  },
  created() {
    this.getList();
  },
  computed: {
    /** 管理员或监考可查看全部考生答卷记录（与后端判定一致） */
    viewAll() {
      const permissions = this.$store.state.user.permissions || [];
      return permissions.includes('paper:exam:forceSubmit') || permissions.includes('*:*:*');
    }
  },
  methods: {
    /** 查询考生答卷总列表 */
    getList() {
      this.loading = true;
      listPaperRecord(this.queryParams).then(response => {
        this.examineeList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: null,
        paperId: null,
        paperName: null,
      };
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length!==1
      this.multiple = !selection.length
    },
    /** 答卷明细（管理员携带考生ID，可查看他人答卷并导出） */
    handleMark: function(row) {
      const query = this.viewAll && row.userId ? { userId: row.userId, nickName: row.nickName } : {};
      this.$router.push({ path: "/examcenter/recordInfo/paper/" + row.paperId, query: query });
    }
  }
};
</script>
