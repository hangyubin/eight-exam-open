<template>
  <div class="portal-learn" v-loading="loading">
    <div class="portal-header">
      <h2>在线学习</h2>
      <p class="portal-tip">选择课程开始学习，支持图文、文档和视频课程</p>
    </div>
    <el-empty v-if="!loading && courseList.length === 0" description="暂无课程"></el-empty>
    <div class="learn-grid">
      <el-card
        v-for="item in courseList"
        :key="item.courseId"
        class="course-card"
        shadow="hover"
        :body-style="{ padding: '0' }"
        @click.native="openCourse(item)"
      >
        <div class="course-cover">
          <img v-if="item.coverUrl" :src="resolveUrl(item.coverUrl)" alt="封面" />
          <div v-else class="cover-placeholder">
            <i :class="coverIcon(item.courseType)" />
            <span>{{ typeText(item.courseType) }}</span>
          </div>
          <span class="course-type-tag">{{ typeText(item.courseType) }}</span>
        </div>
        <div class="course-body">
          <h3 class="course-title">{{ item.title }}</h3>
          <p class="course-intro">{{ item.intro || '暂无简介' }}</p>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import { publicListCourse } from '@/api/learn/course'

export default {
  name: 'PortalLearn',
  data() {
    return {
      loading: true,
      courseList: []
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      publicListCourse({}).then(response => {
        this.courseList = response.data || []
        this.loading = false
      })
    },
    openCourse(item) {
      this.$router.push('/portal/learn/detail/' + item.courseId)
    },
    resolveUrl(url) {
      if (!url) return ''
      if (/^(https?:|data:|blob:)/.test(url)) return url
      if (url.indexOf(process.env.VUE_APP_BASE_API) === 0) return url
      return process.env.VUE_APP_BASE_API + url
    },
    typeText(type) {
      const map = { '1': '图文', '2': '文档', '3': '视频' }
      return map[type] || ''
    },
    coverIcon(type) {
      const map = { '1': 'el-icon-document', '2': 'el-icon-folder', '3': 'el-icon-video-camera' }
      return map[type] || 'el-icon-reading'
    }
  }
}
</script>

<style lang="scss" scoped>
.portal-learn {
  max-width: 1200px;
  margin: 0 auto;
}
.portal-header {
  text-align: center;
  margin-bottom: 20px;
  h2 { margin: 0 0 6px; color: #1a6b54; }
  .portal-tip { color: #909399; font-size: 13px; margin: 0; }
}
.learn-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  justify-content: flex-start;
}
.course-card {
  width: 280px;
  cursor: pointer;
  border-radius: 10px;
  transition: transform 0.25s;
  &:hover { transform: translateY(-4px); }
}
.course-cover {
  position: relative;
  height: 160px;
  overflow: hidden;
  background: linear-gradient(135deg, #e3f7f0, #cdefe2);
  img { width: 100%; height: 100%; object-fit: cover; }
  .cover-placeholder {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #8c9bb1;
    i { font-size: 48px; margin-bottom: 8px; }
    span { font-size: 14px; }
  }
  .course-type-tag {
    position: absolute;
    top: 8px;
    right: 8px;
    background: rgba(48, 176, 143, 0.85);
    color: #fff;
    font-size: 12px;
    padding: 2px 8px;
    border-radius: 10px;
  }
}
.course-body {
  padding: 12px 16px;
  .course-title {
    font-size: 15px;
    margin: 0 0 8px;
    color: #303133;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .course-intro {
    font-size: 13px;
    color: #909399;
    margin: 0;
    line-height: 1.5;
    overflow: hidden;
    text-overflow: ellipsis;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }
}
</style>
