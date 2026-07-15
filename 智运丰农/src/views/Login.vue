<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2 class="title">🌱 系统登录</h2>
      <el-form :model="form" label-width="0">
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User"></el-input>
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock" @keyup.enter="handleLogin"></el-input>
        </el-form-item>
        <el-button type="primary" style="width: 100%;" @click="handleLogin" :loading="loading">登录</el-button>
        <div class="links">
          <el-link type="primary" @click="$router.push('/register')">没有账号？去注册</el-link>
          <br>
          <el-link type="success" @click="$router.push('/consumer')" style="margin-top: 5px;">我是消费者，仅查询</el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const form = reactive({
  username: '',
  password: ''
})

const handleLogin = async () => {
  if (!form.username || !form.password) {
    return ElMessage.error('请输入用户名和密码')
  }
  loading.value = true
  try {
    const res = await authApi.login(form)
    userStore.setUser(res.data)
    ElMessage.success('登录成功')
    setTimeout(() => router.push('/dashboard'), 1000)
  } catch (err) {
    console.error(err)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  background: #2d3a4b;
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  margin: 0;
}

.login-card {
  width: 400px;
  padding: 20px;
  border-radius: 8px;
}

.title {
  text-align: center;
  color: #333;
  margin-bottom: 20px;
}

.links {
  margin-top: 10px;
  text-align: right;
}
</style>
