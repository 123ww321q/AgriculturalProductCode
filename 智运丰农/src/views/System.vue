<template>
  <div class="page-card" style="min-height: 80vh;">
    <el-tabs v-model="activeTab" tab-position="left" style="height: 100%;">

      <el-tab-pane label="🛡️ 个人安全设置" name="profile">
        <h3 style="margin-top:0">当前账户信息</h3>
        <el-descriptions border :column="1" style="max-width: 800px;">
          <el-descriptions-item label="登录账号">{{ userStore.user.username }}</el-descriptions-item>
          <el-descriptions-item label="真实姓名">{{ userStore.fullName }}</el-descriptions-item>
          <el-descriptions-item label="所属权限"><el-tag size="small">{{ userStore.role }}</el-tag></el-descriptions-item>
          <el-descriptions-item label="电子手写签名">
            <div class="signature-display">
              <img v-if="userStore.user.signature" :src="'/uploads/sigs/'+userStore.user.signature" class="signature-img">
              <el-icon v-else size="30" color="#999"><Edit /></el-icon>
            </div>
            <el-upload :action="uploadUrl" :show-file-list="false" :on-success="onSigSuccess">
              <el-button type="primary" size="small" :icon="Edit">上传/更新个人签名</el-button>
            </el-upload>
            <p style="font-size:12px; color:#999; margin-top:10px;">该签名将自动加盖在您录入的质检报告 PDF 中，确保数据合规可追溯。</p>
          </el-descriptions-item>
          <el-descriptions-item label="登录密码">
            <el-button type="primary" link :icon="Lock">修改登录密码</el-button>
          </el-descriptions-item>
        </el-descriptions>
      </el-tab-pane>

      <el-tab-pane label="👤 全员账号管理" name="users" v-if="userStore.isAdmin">
        <div style="margin-bottom:20px; display:flex; justify-content:space-between;">
          <el-button type="primary" :icon="Plus" @click="userVisible = true">新增系统员工</el-button>
          <el-input placeholder="搜索账号/姓名" v-model="userQuery" style="width: 250px;" clearable>
            <template #append><el-button :icon="Search"></el-button></template>
          </el-input>
        </div>
        <el-table :data="filteredUsers" border stripe>
          <el-table-column prop="username" label="账号" width="120"></el-table-column>
          <el-table-column prop="fullName" label="姓名" width="120"></el-table-column>
          <el-table-column label="角色权限">
            <template #default="{ row }"><el-tag size="small">{{ row.role }}</el-tag></template>
          </el-table-column>
          <el-table-column label="账号状态" width="100">
            <template #default="{ row }">
              <span class="status-dot" :class="row.status==='ENABLED'?'dot-enabled':'dot-disabled'"></span>
              {{ row.status === 'ENABLED' ? '正常' : '禁用' }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <el-button size="small" link type="primary" @click="resetPwd(row)">重置密码</el-button>
              <el-button size="small" link :type="row.status==='ENABLED'?'danger':'success'" @click="toggleUser(row)">
                {{ row.status === 'ENABLED' ? '禁用账号' : '启用账号' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="🔑 权限分配中心" name="perms" v-if="userStore.isAdmin">
        <h3>功能访问权限矩阵</h3>
        <el-row :gutter="40">
          <el-col :span="8">
            <el-table :data="roleList" border highlight-current-row>
              <el-table-column prop="name" label="角色名称"></el-table-column>
            </el-table>
          </el-col>
          <el-col :span="16">
            <div style="background:#f8f9fa; padding:20px; border-radius:8px;">
              <h4 style="margin-top:0">配置菜单访问权限</h4>
              <el-tree :data="permTree" show-checkbox node-key="id" default-expand-all></el-tree>
              <el-button type="primary" style="margin-top:20px;" :icon="Check">保存角色配置</el-button>
            </div>
          </el-col>
        </el-row>
      </el-tab-pane>

      <el-tab-pane label="📜 安全审计日志" name="logs" v-if="userStore.isAdmin">
        <el-table :data="sysLogs" border stripe size="small">
          <el-table-column prop="time" label="操作时间" width="180"></el-table-column>
          <el-table-column prop="operator" label="经手人" width="120"></el-table-column>
          <el-table-column prop="module" label="模块" width="150"></el-table-column>
          <el-table-column prop="content" label="行为描述"></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="⚙️ 系统参数字典" name="dict" v-if="userStore.isAdmin">
        <el-alert title="警告：修改系统字典将影响全系统的下拉选项，请谨慎操作。" type="warning" show-icon style="margin-bottom:20px"></el-alert>
        <el-row :gutter="20">
          <el-col :span="12">
            <div style="border:1px solid #ebeef5; padding:15px; border-radius: 4px;">
              <h5>农产品品类字典</h5>
              <el-tag closable style="margin-right:10px;">水果</el-tag>
              <el-tag closable style="margin-right:10px;">蔬菜</el-tag>
              <el-tag closable style="margin-right:10px;">肉禽</el-tag>
              <el-button size="small" :icon="Plus" circle style="margin-left:10px"></el-button>
            </div>
          </el-col>
          <el-col :span="12">
            <div style="border:1px solid #ebeef5; padding:15px; border-radius: 4px;">
              <h5>备份与还原</h5>
              <el-button type="primary" :icon="FolderChecked">立即执行全量数据备份</el-button>
              <div style="margin-top:10px; font-size:12px; color:#999;">上次自动备份时间：2025-12-22 04:00:00</div>
            </div>
          </el-col>
        </el-row>
      </el-tab-pane>

    </el-tabs>
  </div>

  <el-dialog v-model="userVisible" title="录入新系统员工" width="450px">
    <el-form :model="userForm" label-width="80px">
      <el-form-item label="员工姓名"><el-input v-model="userForm.fullName" placeholder="如：李工"></el-input></el-form-item>
      <el-form-item label="登录账号"><el-input v-model="userForm.username" placeholder="手机号或拼音"></el-input></el-form-item>
      <el-form-item label="初始角色">
        <el-select v-model="userForm.role" placeholder="请选择职位权限" style="width: 100%;">
          <el-option label="农场主 (FARMER)" value="FARMER"></el-option>
          <el-option label="质检员 (INSPECTOR)" value="INSPECTOR"></el-option>
          <el-option label="物流专员 (LOGISTICS)" value="LOGISTICS"></el-option>
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="userVisible = false">取消</el-button>
      <el-button type="primary" @click="addUser">确认开通</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Lock, Plus, Search, Check, FolderChecked } from '@element-plus/icons-vue'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const activeTab = ref('profile')
const userList = ref([])
const sysLogs = ref([])
const userVisible = ref(false)
const userQuery = ref('')
const userForm = reactive({ username: '', fullName: '', role: 'FARMER' })

const uploadUrl = '/api/v1/trace/quality/upload-attachment'

const roleList = ref([
  { name: '超级管理员', code: 'ADMIN' },
  { name: '基地负责人', code: 'FARMER' },
  { name: '品质检测员', code: 'INSPECTOR' }
])

const permTree = ref([
  { id: 1, label: '全流程管理', children: [{ id: 4, label: '源头录入' }, { id: 5, label: '物流打点' }] },
  { id: 2, label: '质量检测库', children: [{ id: 6, label: '报告审核' }, { id: 7, label: '异常处理' }] },
  { id: 3, label: '系统管理中心' }
])

const filteredUsers = computed(() => {
  if (!userQuery.value) return userList.value
  const q = userQuery.value.toLowerCase()
  return userList.value.filter(u => u.username?.toLowerCase().includes(q) || u.fullName?.toLowerCase().includes(q))
})

const fetchData = async () => {
  if (userStore.isAdmin) {
    try {
      const res = await authApi.getUsers()
      userList.value = res.data
    } catch (e) {
      userList.value = [
        { id: 1, username: 'admin', fullName: '张总', role: 'ADMIN', status: 'ENABLED', phone: '13800000000' },
        { id: 2, username: 'farmer_01', fullName: '王农场', role: 'FARMER', status: 'ENABLED', phone: '13911112222' }
      ]
    }
    sysLogs.value = [
      { time: '2025-12-22 10:30', operator: 'admin', module: '用户管理', content: '重置了员工[王农场]的登录密码' },
      { time: '2025-12-22 09:45', operator: 'admin', module: '质检模块', content: '审核通过了批次 BATCH-176639 的报告' }
    ]
  }
}

const toggleUser = async (row) => {
  try {
    await authApi.toggleUser(row.id)
    row.status = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
    ElMessage.success('操作成功')
  } catch (e) {
    ElMessage.info('本地演示：状态已变更')
    row.status = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  }
}

const resetPwd = (row) => {
  ElMessageBox.confirm(`确定重置 ${row.fullName} 的密码为 123456 吗？`, '警告', { type: 'warning' })
    .then(async () => {
      await authApi.resetPwd(row.id)
      ElMessage.success('密码已重置')
    }).catch(() => {})
}

const onSigSuccess = (res) => {
  userStore.user.signature = res.fileName
  userStore.setUser(userStore.user)
  ElMessage.success('电子签名已更新并同步')
}

const addUser = () => {
  userList.value.push({ ...userForm, status: 'ENABLED', id: Date.now() })
  userVisible.value = false
  ElMessage.success('账号已成功开通')
}

onMounted(fetchData)
</script>

<style scoped>
.signature-display {
  width: 200px;
  height: 100px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
  overflow: hidden;
}

.signature-img {
  max-width: 100%;
  max-height: 100%;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
  margin-right: 5px;
}

.dot-enabled { background-color: #67C23A; }
.dot-disabled { background-color: #F56C6C; }
</style>
