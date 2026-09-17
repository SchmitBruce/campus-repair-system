<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '220px'" class="layout-aside">
      <div class="logo">
        <el-icon :size="24" color="#fff"><Setting /></el-icon>
        <span v-show="!isCollapse">报修管理系统</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        :router="true"
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>工作台</template>
        </el-menu-item>

        <!-- 学生菜单 -->
        <template v-if="showStudentMenus">
          <el-menu-item index="/order-submit">
            <el-icon><DocumentAdd /></el-icon>
            <template #title>提交报修</template>
          </el-menu-item>
          <el-menu-item index="/my-orders">
            <el-icon><List /></el-icon>
            <template #title>我的工单</template>
          </el-menu-item>
        </template>

        <!-- 维修人员菜单 -->
        <template v-if="showWorkerMenus">
          <el-menu-item index="/worker-orders">
            <el-icon><Tools /></el-icon>
            <template #title>维修接单</template>
          </el-menu-item>
        </template>

        <!-- 管理员菜单 -->
        <template v-if="isAdmin">
          <el-sub-menu index="/admin">
            <template #title>
              <el-icon><User /></el-icon>
              <span>系统管理</span>
            </template>
            <el-menu-item index="/admin-users">用户管理</el-menu-item>
            <el-menu-item index="/building-manage">楼栋管理</el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/statistics">
            <el-icon><DataAnalysis /></el-icon>
            <template #title>统计分析</template>
          </el-menu-item>
        </template>

        <el-menu-item index="/profile">
          <el-icon><UserFilled /></el-icon>
          <template #title>个人中心</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 主区域 -->
    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32">{{ userStore.userInfo.realName?.charAt(0) || 'U' }}</el-avatar>
              <span class="user-name">{{ userStore.userInfo.realName || '用户' }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)

const activeMenu = computed(() => route.path)

const isAdmin = computed(() => userStore.role === 'ADMIN' || userStore.role === 'OPERATOR')
const showStudentMenus = computed(() => userStore.role === 'STUDENT')
const showWorkerMenus = computed(() => userStore.role === 'WORKER' || isAdmin.value)

const currentTitle = computed(() => {
  for (const route of route.matched) {
    if (route.meta?.title) return route.meta.title
  }
  return '首页'
})

async function handleCommand(command) {
  if (command === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  }
}
</script>

<style scoped>
.layout-container { height: 100vh; }

.layout-aside {
  background-color: #304156;
  transition: width 0.3s;
  overflow: hidden;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background-color: #2b3a4c;
}

.logo span {
  color: #fff;
  font-size: 16px;
  white-space: nowrap;
}

.el-menu {
  border-right: none;
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.08);
  padding: 0 20px;
}

.header-left { display: flex; align-items: center; gap: 16px; }

.collapse-btn {
  cursor: pointer;
  font-size: 20px;
  color: #606266;
}

.collapse-btn:hover { color: #409EFF; }

.header-right .user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.user-name { font-size: 14px; color: #303133; }

.layout-main { background: #f0f2f5; }
</style>

