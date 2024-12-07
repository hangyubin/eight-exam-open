<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="试卷编号" prop="id">
        <el-input
          v-model="queryParams.id"
          placeholder="请输入试卷编号"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="名称" prop="paperName">
        <el-input
          v-model="queryParams.paperName"
          placeholder="请输入名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="paperList">
      <el-table-column label="试卷编号" align="center" prop="id" />
      <el-table-column label="名称" align="center" prop="paperName" />
      <el-table-column label="开始时间" align="center" prop="beginTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.beginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="结束时间" align="center" prop="endTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.endTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="时长分钟" align="center" prop="duration" />
      <el-table-column label="总分" align="center" prop="paperScore" />
      <el-table-column label="试卷类型" align="center" prop="paperType">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_type" :value="scope.row.paperType"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="mark">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.grade_status" :value="scope.row.gradeStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button 
            size="mini"
            type="text"
            icon="el-icon-circle-check"
            v-hasPermi="['paper:exam:list']"
            @click="getPaperInfo(scope.row)"
          >考试</el-button>
          <el-button v-if="scope.row.gradeStatus =='2'"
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
import { listPaperExam} from "@/api/paper/paper";

export default {
  name: "Exam",
  dicts: ['question_type','paper_status','paper_type','grade_status'],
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
      paperList: [], 
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        deptId: null,
        depts: null,
        paperName: null,
        beginTime: null,
        endTime: null,
        duration: null,
        paperScore: null,
        status: null,
        paperType: null,
        composeType: null,
        grades: null,
      },
      // 表单参数
      form: {},
      questionForm: {},
      // 表单校验
      rules: {
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询考试试卷列表 */
    getList() {
      this.loading = true;
      listPaperExam(this.queryParams).then(response => {
        this.paperList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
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
    /** 参加考试 */
    getPaperInfo: function(row) {
      const id = row.id;
      this.$router.push("/exam/examInfo/paper/" + id);
    },
    /** 阅卷明细 */
    handleMark: function(row) {
      const id = row.id;
      this.$router.push("/exam/recordInfo/paper/" + id);
    }
  }
};
</script>
