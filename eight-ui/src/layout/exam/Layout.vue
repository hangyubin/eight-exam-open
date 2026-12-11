<template>
  <div class="exam-app-wrapper">
    <div class="exam-navbar">
      <div class="exam-brand">
        <i class="el-icon-s-check brand-icon" />
        <span class="exam-logo" @click="goHall">爱考医院考试系统</span>
      </div>
      <div class="exam-nav-menu">
        <span
          class="exam-nav-item"
          :class="{ active: isActive('/portal/list') }"
          @click="goHall"
        >
          <i class="el-icon-collection-tags" />考试大厅
        </span>
        <span
          class="exam-nav-item"
          :class="{ active: isActive('/portal/practice') }"
          @click="goPractice"
        >
          <i class="el-icon-edit-outline" />题库练习
        </span>
        <span
          class="exam-nav-item"
          :class="{ active: isActive('/portal/learn') }"
          @click="goLearn"
        >
          <i class="el-icon-reading" />在线学习
        </span>
        <span
          class="exam-nav-item"
          :class="{ active: isActive('/portal/score') }"
          @click="goScore"
        >
          <i class="el-icon-document-checked" />我的成绩
        </span>
      </div>
      <div class="exam-user">
        <el-dropdown trigger="click" @command="handleCommand">
          <div class="exam-user-info">
            <div class="exam-avatar-ring">
              <img :src="avatar" class="exam-avatar" alt="avatar" />
            </div>
            <span class="exam-username">{{ name }}</span>
            <i class="el-icon-caret-bottom" />
          </div>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item command="profile" icon="el-icon-user">个人中心</el-dropdown-item>
            <el-dropdown-item command="logout" divided icon="el-icon-switch-button">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </div>
    </div>
    <div class="exam-main">
      <transition name="fade-slide" mode="out-in">
        <router-view />
      </transition>
    </div>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'

export default {
  name: 'ExamLayout',
  computed: {
    ...mapGetters(['name', 'avatar'])
  },
  methods: {
    isActive(path) {
      const current = this.$route.path
      if (current === path) return true
      return current.startsWith(path + '/') && path !== '/portal'
    },
    goHall() {
      this.$router.push('/portal/list')
    },
    goScore() {
      this.$router.push('/portal/score')
    },
    goPractice() {
      this.$router.push('/portal/practice')
    },
    goLearn() {
      this.$router.push('/portal/learn')
    },
    handleCommand(command) {
      if (command === 'logout') {
        this.$store.dispatch('LogOut').then(() => {
          this.$router.push('/login')
        })
      } else if (command === 'profile') {
        /* 考生端个人中心挂在 /portal 下（考生布局），/user/profile 属于管理端布局 */
        this.$router.push('/portal/profile')
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.exam-app-wrapper {
  height: 100%;
  width: 100%;
  background: linear-gradient(180deg, #eef2f7 0%, #f5f7fa 100%);
}

.exam-navbar {
  display: flex;
  align-items: center;
  height: 56px;
  padding: 0 24px;
  background: linear-gradient(90deg, #1a6b54 0%, #30B08F 100%);
  color: #fff;
  position: sticky;
  top: 0;
  z-index: 100;
  box-shadow: 0 2px 8px rgba(26, 107, 84, 0.25);
}

.exam-brand {
  display: flex;
  align-items: center;
  .brand-icon {
    font-size: 22px;
    color: #a7f0da;
    margin-right: 8px;
  }
}

.exam-logo {
  font-size: 18px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  letter-spacing: 1px;
}

.exam-nav-menu {
  display: flex;
  align-items: center;
  margin-left: 48px;
  flex: 1;
}

.exam-nav-item {
  margin-right: 28px;
  font-size: 14px;
  cursor: pointer;
  color: #c8ece0;
  padding: 6px 14px;
  border-radius: 16px;
  transition: all 0.25s ease;
  i {
    margin-right: 5px;
  }
  &:hover {
    color: #fff;
    background: rgba(255, 255, 255, 0.12);
  }
  &.active {
    color: #fff;
    background: rgba(255, 255, 255, 0.2);
    font-weight: 600;
  }
}

.exam-user {
  display: flex;
  align-items: center;
}

.exam-user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  outline: none;
  padding: 4px 8px;
  border-radius: 20px;
  transition: background 0.25s ease;
  &:hover {
    background: rgba(255, 255, 255, 0.12);
  }
}

.exam-avatar-ring {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  padding: 2px;
  background: linear-gradient(135deg, #7fe0c4, #30B08F);
  margin-right: 8px;
  .exam-avatar {
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
    border: 2px solid #2a9a7c;
  }
}

.exam-username {
  font-size: 14px;
  margin-right: 4px;
}

.exam-main {
  padding: 20px;
  min-height: calc(100vh - 56px);
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}
.fade-slide-enter {
  opacity: 0;
  transform: translateY(12px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-12px);
}
</style>
