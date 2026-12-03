<template>
  <el-container class="layout-container">
    <div
      v-if="isMobile && mobileMenuVisible"
      class="mobile-menu-mask"
      @click="mobileMenuVisible = false"
    />

    <!-- 侧边栏 -->
    <el-aside
      :width="isMobile ? '220px' : (isCollapse ? '64px' : '220px')"
      class="layout-aside"
      :class="{ 'mobile-open': mobileMenuVisible }"
    >
      <div class="logo">
        <el-icon :size="24" color="#fff"><Setting /></el-icon>
        <span v-show="isMobile || !isCollapse">报修管理系统</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="!isMobile && isCollapse"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        :router="true"
        @select="handleMenuSelect"
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>工作台</template>
        </el-menu-item>

        <!-- 学生/教职工菜单 -->
        <template v-if="isStudent">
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
        <template v-if="isWorker">
          <el-menu-item index="/worker-orders">
            <el-icon><Tools /></el-icon>
            <template #title>维修接单</template>
          </el-menu-item>
        </template>

        <!-- 管理员菜单 -->
        <template v-if="isAdmin">
          <el-menu-item index="/my-orders">
            <el-icon><List /></el-icon>
            <template #title>工单调度管理</template>
          </el-menu-item>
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
    <el-container class="layout-body">
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleMenu">
            <Menu v-if="isMobile" />
            <Fold v-else-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-popover
            v-model:visible="notificationVisible"
            placement="bottom-end"
            :width="notificationPanelWidth"
            trigger="click"
            popper-class="notification-popover"
            @show="loadNotifications"
          >
            <template #reference>
              <el-badge
                :value="unreadCount"
                :hidden="unreadCount === 0"
                :max="99"
                class="notification-badge"
              >
                <el-button text circle class="notification-btn" aria-label="消息通知">
                  <el-icon :size="20"><Bell /></el-icon>
                </el-button>
              </el-badge>
            </template>

            <div class="notification-panel">
              <div class="notification-head">
                <strong>消息通知</strong>
                <el-button
                  link
                  type="primary"
                  :disabled="unreadCount === 0"
                  @click="markAllRead"
                >
                  全部已读
                </el-button>
              </div>

              <div v-loading="notificationLoading" class="notification-list">
                <el-empty
                  v-if="!notificationLoading && notifications.length === 0"
                  description="暂无消息"
                  :image-size="72"
                />
                <div
                  v-for="item in notifications"
                  :key="item.id"
                  class="notification-item"
                  :class="{ unread: item.isRead === 0 }"
                  role="button"
                  tabindex="0"
                  @click="openNotification(item)"
                  @keyup.enter="openNotification(item)"
                >
                  <span class="unread-dot" :class="{ visible: item.isRead === 0 }" />
                  <div class="notification-content">
                    <div class="notification-title-row">
                      <span class="notification-title">{{ item.title }}</span>
                      <span class="notification-time">{{ formatTime(item.createTime) }}</span>
                    </div>
                    <div class="notification-text">{{ item.content }}</div>
                  </div>
                </div>
              </div>
            </div>
          </el-popover>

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
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { notificationApi } from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)
const isMobile = ref(window.innerWidth <= 768)
const mobileMenuVisible = ref(false)
const notificationVisible = ref(false)
const notificationLoading = ref(false)
const notifications = ref([])
const unreadCount = ref(0)
let notificationTimer = null

const activeMenu = computed(() => route.path)
const notificationPanelWidth = computed(() => isMobile.value ? 340 : 380)

// 三端角色区分菜单：学生/教职工、维修人员、管理员
const isStudent = computed(() => userStore.role === 'STUDENT')
const isWorker = computed(() => userStore.role === 'WORKER')
const isAdmin = computed(() => userStore.role === 'ADMIN')

const currentTitle = computed(() => {
  for (const matchedRoute of route.matched) {
    if (matchedRoute.meta?.title) return matchedRoute.meta.title
  }
  return '首页'
})

function handleResize() {
  isMobile.value = window.innerWidth <= 768
  if (!isMobile.value) {
    mobileMenuVisible.value = false
  }
}

function toggleMenu() {
  if (isMobile.value) {
    mobileMenuVisible.value = !mobileMenuVisible.value
  } else {
    isCollapse.value = !isCollapse.value
  }
}

function handleMenuSelect() {
  if (isMobile.value) {
    mobileMenuVisible.value = false
  }
}

async function refreshUnreadCount() {
  try {
    const res = await notificationApi.unreadCount()
    unreadCount.value = Number(res.data?.count || 0)
  } catch (e) {
    // 登录失效由 Axios 拦截器统一处理，轮询失败时保持当前角标。
  }
}

async function loadNotifications() {
  notificationLoading.value = true
  try {
    const res = await notificationApi.list()
    notifications.value = res.data || []
  } catch (e) {
    notifications.value = []
  } finally {
    notificationLoading.value = false
  }
}

async function openNotification(item) {
  if (item.isRead === 0) {
    try {
      await notificationApi.markRead(item.id)
      item.isRead = 1
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch (e) {
      return
    }
  }

  notificationVisible.value = false
  if (item.relatedOrderId) {
    router.push(`/order-detail/${item.relatedOrderId}`)
  }
}

async function markAllRead() {
  try {
    await notificationApi.readAll()
    notifications.value.forEach(item => {
      item.isRead = 1
    })
    unreadCount.value = 0
    ElMessage.success('消息已全部标为已读')
  } catch (e) {
    // 错误提示已由 Axios 拦截器统一处理。
  }
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

async function handleCommand(command) {
  if (command === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  }
}

onMounted(() => {
  refreshUnreadCount()
  notificationTimer = window.setInterval(refreshUnreadCount, 30000)
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  if (notificationTimer) {
    window.clearInterval(notificationTimer)
  }
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.layout-container { height: 100vh; }

.layout-aside {
  background-color: #304156;
  transition: width 0.3s, transform 0.3s;
  overflow: hidden;
}

.layout-body {
  min-width: 0;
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

.header-left {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 16px;
}

.collapse-btn {
  cursor: pointer;
  flex: 0 0 auto;
  font-size: 20px;
  color: #606266;
}

.collapse-btn:hover { color: #409EFF; }

.header-right {
  display: flex;
  align-items: center;
  flex: 0 0 auto;
  gap: 18px;
}

.notification-badge {
  display: inline-flex;
}

.notification-btn {
  color: #606266;
}

.notification-btn:hover {
  color: #409EFF;
  background: #ecf5ff;
}

.notification-panel {
  margin: -4px;
}

.notification-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 4px 10px;
  border-bottom: 1px solid #ebeef5;
}

.notification-list {
  min-height: 120px;
  max-height: 380px;
  overflow-y: auto;
}

.notification-item {
  display: flex;
  gap: 10px;
  padding: 12px 6px;
  border-bottom: 1px solid #f2f3f5;
  cursor: pointer;
  outline: none;
}

.notification-item:last-child {
  border-bottom: none;
}

.notification-item:hover,
.notification-item:focus-visible {
  background: #f5f7fa;
}

.unread-dot {
  width: 7px;
  height: 7px;
  margin-top: 7px;
  flex: 0 0 auto;
  border-radius: 50%;
  background: transparent;
}

.unread-dot.visible {
  background: #f56c6c;
}

.notification-content {
  min-width: 0;
  flex: 1;
}

.notification-title-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.notification-title {
  font-size: 14px;
  color: #303133;
}

.notification-item.unread .notification-title {
  font-weight: 600;
}

.notification-time {
  flex: 0 0 auto;
  font-size: 12px;
  color: #a8abb2;
}

.notification-text {
  margin-top: 4px;
  color: #606266;
  font-size: 13px;
  line-height: 1.5;
  word-break: break-word;
}

.header-right .user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.user-name {
  max-width: 140px;
  overflow: hidden;
  color: #303133;
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.layout-main {
  min-width: 0;
  background: #f0f2f5;
}

.mobile-menu-mask {
  display: none;
}

@media (max-width: 768px) {
  .layout-aside {
    position: fixed;
    z-index: 2001;
    top: 0;
    bottom: 0;
    left: 0;
    transform: translateX(-100%);
  }

  .layout-aside.mobile-open {
    transform: translateX(0);
  }

  .mobile-menu-mask {
    display: block;
    position: fixed;
    z-index: 2000;
    inset: 0;
    background: rgba(0, 0, 0, 0.45);
  }

  .layout-header {
    height: 56px;
    padding: 0 12px;
  }

  .header-left {
    gap: 10px;
  }

  .header-right {
    gap: 10px;
  }

  .user-name {
    display: none;
  }

  .layout-main {
    padding: 12px;
  }
}
</style>
