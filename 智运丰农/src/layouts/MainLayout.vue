<template>
  <div class="layout-container">
    <aside class="aside-menu">
      <div class="logo-box">🛡️ 溯源管理系统</div>
      <el-menu :default-active="activeMenu" text-color="#606266" active-text-color="#1890ff" router>
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <span>系统首页</span>
        </el-menu-item>
        <el-menu-item index="/product">
          <el-icon><Box /></el-icon>
          <span>产品与批次管理</span>
        </el-menu-item>
        <el-menu-item index="/source">
          <el-icon><Grape /></el-icon>
          <span>源头与生产管理</span>
        </el-menu-item>
        <el-menu-item index="/logistics">
          <el-icon><Van /></el-icon>
          <span>流转与仓储管理</span>
        </el-menu-item>
        <el-menu-item index="/quality">
          <el-icon><Checked /></el-icon>
          <span>质量与检测管理</span>
        </el-menu-item>
        <el-menu-item index="/trace">
          <el-icon><Search /></el-icon>
          <span>溯源查询与展示</span>
        </el-menu-item>
        <el-menu-item index="/stats">
          <el-icon><Histogram /></el-icon>
          <span>统计分析与报表</span>
        </el-menu-item>
        <el-menu-item index="/warning">
          <el-icon><Bell /></el-icon>
          <span>异常与预警管理</span>
        </el-menu-item>
        <el-menu-item index="/system">
          <el-icon><Setting /></el-icon>
          <span>系统与权限管理</span>
        </el-menu-item>
      </el-menu>
    </aside>

    <div class="main-container">
      <header class="header-bar">
        <div class="header-title">{{ pageTitle }}</div>
        <div class="header-user">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar size="small" style="background:#1890ff; margin-right:8px">
                {{ userStore.fullName ? userStore.fullName[0] : 'A' }}
              </el-avatar>
              {{ userStore.fullName }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout" style="color:#f5222d">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content-body">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const pageTitle = computed(() => {
  const titles = {
    '/dashboard': '系统首页',
    '/product': '产品与批次管理',
    '/source': '源头与生产管理',
    '/logistics': '流转与仓储管理',
    '/quality': '质量与检测管理',
    '/trace': '溯源查询与展示',
    '/stats': '统计分析与报表',
    '/warning': '异常与预警管理',
    '/system': '系统与权限管理'
  }
  return titles[route.path] || '溯源管理系统'
})

const handleCommand = (command) => {
  if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.header-title {
  font-size: 18px;
  font-weight: 500;
}

.header-user {
  display: flex;
  align-items: center;
}

.user-info {
  cursor: pointer;
  display: flex;
  align-items: center;
}
</style>
