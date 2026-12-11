<template>
  <div class="portal-practice">
    <div class="portal-header">
      <h2>题库练习</h2>
      <p class="portal-tip">选择章节和题型，开始刷题练习，每题可即时查看答案解析</p>
    </div>
    <el-row :gutter="20" class="practice-body">
      <el-col :span="6" :xs="24">
        <el-card shadow="never" class="tree-card">
          <div slot="header" class="card-header-text">题库章节</div>
          <el-input
            v-model="repoName"
            placeholder="搜索题库"
            clearable
            size="small"
            prefix-icon="el-icon-search"
            style="margin-bottom: 12px"
          />
          <div class="tree-wrap">
            <el-tree
              ref="tree"
              :data="repoOptions"
              :props="defaultProps"
              :expand-on-click-node="false"
              :filter-node-method="filterNode"
              node-key="id"
              default-expand-all
              highlight-current
              @node-click="handleNodeClick"
            />
          </div>
        </el-card>
      </el-col>
      <el-col :span="18" :xs="24">
        <el-card shadow="never" class="filter-card">
          <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="68px">
            <el-form-item label="章节">
              <el-input v-model="queryParams.sectionName" placeholder="请在左侧选择" disabled style="width: 200px" />
            </el-form-item>
            <el-form-item label="题型">
              <el-select v-model="queryParams.questionType" placeholder="全部题型" clearable style="width: 160px">
                <el-option
                  v-for="dict in dict.type.question_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="难度">
              <el-select v-model="queryParams.level" placeholder="全部难度" clearable style="width: 140px">
                <el-option
                  v-for="dict in dict.type.question_level"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="顺序">
              <el-radio-group v-model="queryParams.mode">
                <el-radio-button label="random">随机</el-radio-button>
                <el-radio-button label="order">顺序</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="el-icon-caret-right" @click="startPractice">开始练习</el-button>
            </el-form-item>
          </el-form>
          <div class="practice-hint">
            <i class="el-icon-info" />
            <span v-if="queryParams.sectionId">已选章节：{{ queryParams.sectionName }}</span>
            <span v-else>未选择章节（将练习全部试题）</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { practiceRepoTree } from '@/api/paper/practice'

export default {
  name: 'PortalPractice',
  dicts: ['question_type', 'question_level'],
  data() {
    return {
      repoName: '',
      repoOptions: [],
      defaultProps: { children: 'children', label: 'label' },
      queryParams: {
        sectionId: undefined,
        sectionName: '',
        questionType: undefined,
        level: undefined,
        mode: 'random'
      }
    }
  },
  watch: {
    repoName(val) {
      this.$refs.tree.filter(val)
    }
  },
  created() {
    this.getRepoTree()
  },
  methods: {
    getRepoTree() {
      practiceRepoTree().then(response => {
        this.repoOptions = response.data
      }).catch(() => {
        this.repoOptions = []
      })
    },
    filterNode(value, data) {
      if (!value) return true
      return data.label.indexOf(value) !== -1
    },
    handleNodeClick(data) {
      this.queryParams.sectionId = data.id
      this.queryParams.sectionName = data.label
    },
    startPractice() {
      const query = {}
      if (this.queryParams.sectionId) {
        query.sectionId = this.queryParams.sectionId
        query.sectionName = this.queryParams.sectionName
      }
      if (this.queryParams.questionType) {
        query.questionType = this.queryParams.questionType
      }
      if (this.queryParams.level) {
        query.level = this.queryParams.level
      }
      query.mode = this.queryParams.mode
      this.$router.push({ path: '/portal/practice/answer', query })
    }
  }
}
</script>

<style lang="scss" scoped>
.portal-practice {
  max-width: 1200px;
  margin: 0 auto;
}
.portal-header {
  text-align: center;
  margin-bottom: 20px;
  h2 { margin: 0 0 6px; color: #1a6b54; }
  .portal-tip { color: #909399; font-size: 13px; margin: 0; }
}
.practice-body {
  min-height: 480px;
}
.tree-card, .filter-card {
  border-radius: 8px;
  border: 1px solid #ebeef5;
  .card-header-text {
    font-weight: 600;
    color: #303133;
  }
}
.tree-wrap {
  max-height: 420px;
  overflow-y: auto;
}
.practice-hint {
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
  i { margin-right: 4px; }
}
</style>
