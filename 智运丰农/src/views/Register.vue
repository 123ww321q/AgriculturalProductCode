<template>
  <div class="register-container">
    <el-card class="register-card">
      <h2 class="title">📝 用户注册</h2>
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="请输入登录账号"></el-input>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码"></el-input>
        </el-form-item>
        <el-form-item label="真实姓名">
          <el-input v-model="form.fullName" placeholder="请输入真实姓名"></el-input>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role" style="width: 100%;">
            <el-option label="农场主" value="FARMER"></el-option>
            <el-option label="质检员" value="INSPECTOR"></el-option>
            <el-option label="物流专员" value="LOGISTICS"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width: 100%;" @click="handleRegister" :loading="loading">立即注册</el-button>
        </el-form-item>
        <div class="links">
          <el-link type="primary" @click="$router.push('/login')">已有账号？去登录</el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'

const router = useRouter()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  fullName: '',
  role: 'FARMER'
})

const handleRegister = async () => {
  if (!form.username || !form.password || !form.fullName) {
    return ElMessage.error('请填写完整信息')
  }
  loading.value = true
  try {
    await authApi.register(form)
    ElMessage.success('注册成功')
    setTimeout(() => router.push('/login'), 1000)
  } catch (err) {
    console.error(err)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-container {
  background: #2d3a4b;
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  margin: 0;
}

.register-card {
  width: 450px;
  padding: 20px;
  border-radius: 8px;
}

.title {
  text-align: center;
  color: #333;
  margin-bottom: 20px;
}

.links {
  text-align: right;
}
</style>
