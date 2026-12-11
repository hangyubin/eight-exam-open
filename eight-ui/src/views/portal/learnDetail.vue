<template>
  <div class="learn-detail" v-loading="loading">
    <div class="detail-header">
      <el-button icon="el-icon-back" size="small" @click="goBack">返回</el-button>
      <h2 class="detail-title">{{ course.title }}</h2>
      <el-tag size="small" type="info">{{ typeText(course.courseType) }}</el-tag>
    </div>

    <div v-if="course.courseId" class="detail-body">
      <div v-if="course.intro" class="detail-intro">{{ course.intro }}</div>

      <!-- 图文 -->
      <div v-if="course.courseType === '1'" class="content-rich" v-html="safeContent(course.content)"></div>

      <!-- 文档 -->
      <div v-else-if="course.courseType === '2'" class="content-doc">
        <div v-if="course.fileUrl" class="doc-viewer">
          <iframe v-if="isPdf(course.fileUrl)" :src="resolveUrl(course.fileUrl)" frameborder="0" class="doc-iframe"></iframe>
          <div v-else class="doc-card">
            <i class="el-icon-document doc-card-icon" />
            <p class="doc-card-name">{{ fileName(course.fileUrl) }}</p>
            <p class="doc-card-tip">该文档格式不支持在线预览，请下载后查看</p>
          </div>
          <a :href="resolveUrl(course.fileUrl)" target="_blank" rel="noopener" class="doc-download">
            <el-button icon="el-icon-download" type="primary" size="small">下载文档</el-button>
          </a>
        </div>
        <el-empty v-else description="暂无文档"></el-empty>
      </div>

      <!-- 视频 -->
      <div v-else-if="course.courseType === '3'" class="content-video">
        <video v-if="course.fileUrl" :src="resolveUrl(course.fileUrl)" controls class="video-player">您的浏览器不支持视频播放</video>
        <el-empty v-else description="暂无视频"></el-empty>
      </div>
    </div>
  </div>
</template>

<script>
import { publicCourse } from '@/api/learn/course'
import { safeHtml } from '@/utils/safeHtml'

export default {
  name: 'PortalLearnDetail',
  data() {
    return {
      loading: true,
      course: {}
    }
  },
  computed: {
    courseId() {
      return this.$route.params.id
    }
  },
  created() {
    this.loadCourse()
  },
  methods: {
    loadCourse() {
      this.loading = true
      publicCourse(this.courseId).then(response => {
        this.course = response.data || {}
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    goBack() {
      this.$router.push('/portal/learn')
    },
    typeText(type) {
      const map = { '1': '图文', '2': '文档', '3': '视频' }
      return map[type] || ''
    },
    safeContent(html) {
      return safeHtml(html)
    },
    resolveUrl(url) {
      if (!url) return ''
      if (/^(https?:|data:|blob:)/.test(url)) return url
      if (url.indexOf(process.env.VUE_APP_BASE_API) === 0) return url
      return process.env.VUE_APP_BASE_API + url
    },
    isPdf(url) {
      return !!url && url.toLowerCase().split('?')[0].endsWith('.pdf')
    },
    fileName(url) {
      if (!url) return ''
      const seg = url.split('?')[0].split('/').pop()
      try { return decodeURIComponent(seg) } catch (e) { return seg }
    }
  }
}
</script>

<style lang="scss" scoped>
.learn-detail {
  max-width: 900px;
  margin: 0 auto;
}
.detail-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  .detail-title {
    margin: 0 12px;
    font-size: 20px;
    color: #1a6b54;
    flex: 1;
  }
}
.detail-intro {
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 6px;
  color: #606266;
  font-size: 14px;
  line-height: 1.8;
  margin-bottom: 20px;
}
.content-rich {
  padding: 20px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  line-height: 1.8;
  ::v-deep img { max-width: 100%; }
}
.doc-viewer {
  text-align: center;
  .doc-iframe {
    width: 100%;
    height: 600px;
    border: 1px solid #ebeef5;
    border-radius: 8px;
  }
  .doc-card {
    padding: 48px 24px;
    background: #f5f7fa;
    border: 1px dashed #dcdfe6;
    border-radius: 8px;
    text-align: center;
    .doc-card-icon {
      font-size: 56px;
      color: #409eff;
    }
    .doc-card-name {
      margin: 12px 0 4px;
      font-size: 15px;
      color: #303133;
      word-break: break-all;
    }
    .doc-card-tip {
      margin: 0;
      font-size: 13px;
      color: #909399;
    }
  }
  .doc-download {
    display: inline-block;
    margin-top: 16px;
  }
}
.video-player {
  width: 100%;
  max-height: 500px;
  border-radius: 8px;
  background: #000;
}
</style>
