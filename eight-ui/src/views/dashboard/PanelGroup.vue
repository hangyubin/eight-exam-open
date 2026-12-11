<template>
  <el-row :gutter="16" class="panel-group">
    <el-col :xs="12" :sm="12" :lg="6" class="card-panel-col">
      <div class="card-panel" @click="goTo('/system/user', 'system:user:list')">
        <div class="card-panel-icon-wrapper icon-people">
          <svg-icon icon-class="peoples" class-name="card-panel-icon" />
        </div>
        <div class="card-panel-description">
          <div class="card-panel-text">
            考生
          </div>
          <count-to :start-val="0" :end-val="stats.examinees" :duration="2600" class="card-panel-num" />
        </div>
      </div>
    </el-col>
    <el-col :xs="12" :sm="12" :lg="6" class="card-panel-col">
      <div class="card-panel" @click="goTo('/paper/paper', 'paper:paper:list')">
        <div class="card-panel-icon-wrapper icon-message">
          <svg-icon icon-class="documentation" class-name="card-panel-icon" />
        </div>
        <div class="card-panel-description">
          <div class="card-panel-text">
            试卷
          </div>
          <count-to :start-val="0" :end-val="stats.papers" :duration="3000" class="card-panel-num" />
        </div>
      </div>
    </el-col>
    <el-col :xs="12" :sm="12" :lg="6" class="card-panel-col">
      <div class="card-panel" @click="goTo('/paper/repo', 'paper:repo:list')">
        <div class="card-panel-icon-wrapper icon-money">
          <svg-icon icon-class="tree-table" class-name="card-panel-icon" />
        </div>
        <div class="card-panel-description">
          <div class="card-panel-text">
            题库
          </div>
          <count-to :start-val="0" :end-val="stats.repos" :duration="3200" class="card-panel-num" />
        </div>
      </div>
    </el-col>
    <el-col :xs="12" :sm="12" :lg="6" class="card-panel-col">
      <div class="card-panel" @click="goTo('/paper/question', 'paper:question:list')">
        <div class="card-panel-icon-wrapper icon-shopping">
          <svg-icon icon-class="list" class-name="card-panel-icon" />
        </div>
        <div class="card-panel-description">
          <div class="card-panel-text">
            试题
          </div>
          <count-to :start-val="0" :end-val="stats.questions" :duration="3600" class="card-panel-num" />
        </div>
      </div>
    </el-col>
  </el-row>
</template>

<script>
import CountTo from 'vue-count-to'

export default {
  components: {
    CountTo
  },
  props: {
    stats: {
      type: Object,
      default: () => ({ examinees: 0, papers: 0, repos: 0, questions: 0 })
    }
  },
  methods: {
    /* 统计卡片作为快捷入口：有对应菜单权限才跳转，无权限（如考生角色）不响应 */
    goTo(path, perm) {
      if (this.$auth.hasPermi(perm)) {
        this.$router.push(path)
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.panel-group {
  margin-top: 4px;
  margin-bottom: 16px;

  .card-panel-col {
    margin-bottom: 16px;
  }

  .card-panel {
    height: 108px;
    font-size: 12px;
    position: relative;
    overflow: hidden;
    color: #666;
    background: #fff;
    border-radius: 10px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, .06);
    cursor: pointer;
    display: flex;
    align-items: center;
    transition: transform .25s ease, box-shadow .25s ease;

    &:hover {
      transform: translateY(-4px);
      box-shadow: 0 8px 24px rgba(0, 0, 0, .1);
    }

    &:active {
      transform: translateY(-1px);
    }

    .card-panel-icon-wrapper {
      flex-shrink: 0;
      width: 56px;
      height: 56px;
      margin: 0 18px 0 22px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      transition: transform .25s ease;
    }

    .card-panel:hover .card-panel-icon-wrapper {
      transform: scale(1.06);
    }

    .icon-people { background: linear-gradient(135deg, #36d1dc, #5b86e5); }
    .icon-message { background: linear-gradient(135deg, #36a3f7, #6c92f4); }
    .icon-money { background: linear-gradient(135deg, #f4516c, #f9806b); }
    .icon-shopping { background: linear-gradient(135deg, #34bfa3, #7ad3a0); }

    .card-panel-icon {
      font-size: 26px;
    }

    .card-panel-description {
      flex: 1;
      min-width: 0;
      font-weight: bold;
      margin-right: 18px;

      .card-panel-text {
        line-height: 18px;
        color: rgba(0, 0, 0, 0.45);
        font-size: 14px;
        margin-bottom: 10px;
      }

      .card-panel-num {
        font-size: 26px;
        color: #303133;
      }
    }
  }
}

@media (max-width:550px) {
  .card-panel-description {
    display: none;
  }

  .card-panel {
    justify-content: center;

    .card-panel-icon-wrapper {
      width: 100% !important;
      height: 100% !important;
      margin: 0 !important;
      border-radius: 10px;

      .card-panel-icon {
        display: block;
        margin: 0 auto;
        float: none !important;
        font-size: 40px;
      }
    }
  }
}
</style>
