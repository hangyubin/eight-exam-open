<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="标题" prop="title">
        <el-input v-model="queryParams.title" placeholder="请输入标题" clearable @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="类型" prop="courseType">
        <el-select v-model="queryParams.courseType" placeholder="全部" clearable style="width: 120px">
          <el-option label="图文" value="1" />
          <el-option label="文档" value="2" />
          <el-option label="视频" value="3" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['learn:course:add']">新增</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="courseList">
      <el-table-column label="ID" align="center" prop="courseId" width="60" />
      <el-table-column label="标题" align="left" prop="title" show-overflow-tooltip />
      <el-table-column label="类型" align="center" prop="courseType" width="80">
        <template slot-scope="scope">{{ typeText(scope.row.courseType) }}</template>
      </el-table-column>
      <el-table-column label="简介" align="left" prop="intro" show-overflow-tooltip />
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'" size="small">{{ scope.row.status === '0' ? '正常' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['learn:course:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['learn:course:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="800px" append-to-body :close-on-click-modal="false">
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入课程标题" />
        </el-form-item>
        <el-form-item label="课程类型" prop="courseType">
          <el-radio-group v-model="form.courseType" @change="handleTypeChange">
            <el-radio label="1">图文</el-radio>
            <el-radio label="2">文档</el-radio>
            <el-radio label="3">视频</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="封面图">
          <image-upload v-model="form.coverUrl" :limit="1" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.intro" type="textarea" :rows="2" placeholder="请输入简介" />
        </el-form-item>
        <!-- 图文内容 -->
        <el-form-item v-if="form.courseType === '1'" label="内容" prop="content">
          <editor v-model="form.content" :height="300" />
        </el-form-item>
        <!-- 文档上传 -->
        <el-form-item v-if="form.courseType === '2'" label="文档文件" prop="fileUrl">
          <file-upload v-model="form.fileUrl" :limit="1" :fileSize="200" :fileType="['doc','docx','xls','xlsx','ppt','pptx','pdf','txt']" />
        </el-form-item>
        <!-- 视频上传 -->
        <el-form-item v-if="form.courseType === '3'" label="视频文件" prop="fileUrl">
          <file-upload v-model="form.fileUrl" :limit="1" :fileSize="500" :fileType="['mp4','avi','rmvb']" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio label="0">正常</el-radio>
            <el-radio label="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm" :loading="submitting">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listCourse, getCourse, addCourse, updateCourse, delCourse } from '@/api/learn/course'

export default {
  name: 'LearnCourse',
  data() {
    return {
      loading: true,
      submitting: false,
      showSearch: true,
      courseList: [],
      total: 0,
      queryParams: { pageNum: 1, pageSize: 10, title: undefined, courseType: undefined, status: undefined },
      dialogVisible: false,
      dialogTitle: '',
      form: {},
      rules: {
        title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
        courseType: [{ required: true, message: '请选择课程类型', trigger: 'change' }]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listCourse(this.queryParams).then(response => {
        this.courseList = response.rows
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
      this.$refs.queryForm.resetFields()
      this.handleQuery()
    },
    handleAdd() {
      this.reset()
      this.dialogTitle = '新增课程'
      this.dialogVisible = true
    },
    handleUpdate(row) {
      this.reset()
      getCourse(row.courseId).then(response => {
        this.form = response.data
        this.dialogTitle = '修改课程'
        this.dialogVisible = true
      })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        // 按课程类型校验必填内容
        if (this.form.courseType === '1' && !this.form.content) {
          this.$modal.msgError('请编辑图文内容')
          return
        }
        if ((this.form.courseType === '2' || this.form.courseType === '3') && !this.form.fileUrl) {
          this.$modal.msgError(this.form.courseType === '2' ? '请上传文档文件' : '请上传视频文件')
          return
        }
        this.submitting = true
        if (this.form.courseId != null) {
          updateCourse(this.form).then(() => {
            this.$modal.msgSuccess('修改成功')
            this.dialogVisible = false
            this.submitting = false
            this.getList()
          }).catch(() => { this.submitting = false })
        } else {
          addCourse(this.form).then(() => {
            this.$modal.msgSuccess('新增成功')
            this.dialogVisible = false
            this.submitting = false
            this.getList()
          }).catch(() => { this.submitting = false })
        }
      })
    },
    handleTypeChange() {
      // 切换类型时清理异类型内容，避免残留
      this.form.content = ''
      this.form.fileUrl = ''
    },
    handleDelete(row) {
      this.$modal.confirm('确认删除课程"' + row.title + '"？').then(() => {
        return delCourse(row.courseId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    cancel() {
      this.dialogVisible = false
      this.reset()
    },
    reset() {
      this.form = { courseId: null, title: '', courseType: '1', content: '', fileUrl: '', coverUrl: '', intro: '', status: '0' }
      if (this.$refs.form) this.$refs.form.resetFields()
    },
    typeText(type) {
      const map = { '1': '图文', '2': '文档', '3': '视频' }
      return map[type] || ''
    }
  }
}
</script>
