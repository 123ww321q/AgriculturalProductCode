<template>
  <div>
    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="6">
        <el-card class="stat-card" shadow="never">
          <div class="stat-label">当前未处理异常 <el-icon color="#F56C6C"><Warning /></el-icon></div>
          <div class="stat-value text-red">{{ dashboard.totalPending }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="never">
          <div class="stat-label">高危预警数 (致命) <el-icon color="#F56C6C"><CircleCloseFilled /></el-icon></div>
          <div class="stat-value text-red">{{ dashboard.highRiskCount }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="never">
          <div class="stat-label">预警处理响应率 <el-icon color="#E6A23C"><CircleCheck /></el-icon></div>
          <div class="stat-value text-orange">{{ dashboard.handledRate }}%</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card" shadow="never">
          <div class="stat-label">平均响应耗时 <el-icon><Timer /></el-icon></div>
          <div class="stat-value">{{ dashboard.avgRespondTime }}</div>
        </el-card>
      </el-col>
    </el-row>

    <div class="page-card">
      <div class="card-title">
        <span>🚨 实时风险预警监控流</span>
        <el-button-group>
          <el-button size="small" type="primary" plain @click="fetchList" :icon="Refresh">刷新</el-button>
          <el-button size="small" type="danger" plain :icon="Tools">阈值策略</el-button>
        </el-button-group>
      </div>

      <el-table :data="list" border stripe v-loading="loading">
        <el-table-column label="优先级" width="100" align="center">
          <template #default="{ row }">
            <el-tag :class="getLevelClass(row.level)" effect="dark" size="small">
              {{ formatLevel(row.level) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="预警类型" width="130"></el-table-column>
        <el-table-column label="详情描述/关联批次" min-width="280">
          <template #default="{ row }">
            <div style="font-weight:bold; color:#303133;">{{ row.message }}</div>
            <div style="font-size:12px; color:#909399; margin-top:6px; display:flex; align-items:center; gap:5px;">
              <el-icon><Link /></el-icon> 溯源ID: <el-link type="primary" @click="toTrace(row.productId)" style="font-size:12px">{{ row.productId }}</el-link>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="责任处理人" width="130">
          <template #default="{ row }">
            <div style="display:flex; align-items:center; gap:8px;">
              <el-avatar :size="24" style="background:#409eff;">{{ (row.assignee||'?')[0] }}</el-avatar>
              <span style="font-size:13px;">{{ row.assignee || '待指派' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="处理进度" width="150">
          <template #default="{ row }">
            <el-steps :active="getStatusStep(row.status)" simple size="small" style="padding: 5px 8px; background: transparent;">
              <el-step title=""></el-step>
              <el-step title=""></el-step>
              <el-step title=""></el-step>
            </el-steps>
            <div style="font-size:10px; text-align:center; color:#909399; margin-top:3px;">{{ formatStatus(row.status) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="操作项" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'CLOSED'" type="primary" size="small" :icon="Edit" @click="openHandleDialog(row)">闭环干预</el-button>
            <el-tag v-else type="success" effect="plain" size="small"><el-icon><CircleCheck /></el-icon> 已存档</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="handleVisible" title="⚠️ 风险核实与整改意见录入" width="550px">
      <el-form :model="handleForm" label-width="90px">
        <el-form-item label="流转状态">
          <el-radio-group v-model="handleForm.status" size="small">
            <el-radio-button label="PROCESSING">介入调查中</el-radio-button>
            <el-radio-button label="CLOSED">风险排除并结案</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="跟进人员">
          <el-input v-model="handleForm.assignee" prefix-icon="User" placeholder="指派调查负责人"></el-input>
        </el-form-item>
        <el-form-item label="复盘意见">
          <el-input type="textarea" v-model="handleForm.note" rows="4" placeholder="请记录具体的核查过程、偏差原因分析及整改措施..."></el-input>
        </el-form-item>
        <el-form-item label="异常证据">
          <el-upload drag :action="uploadUrl" :on-success="onUploadSuccess" :limit="1">
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">上传现场图片、物流封签照片或整改报告PDF</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">返回列表</el-button>
        <el-button type="primary" @click="submitHandle" :loading="fbLoading" :icon="Promotion">更新状态并存证上链</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, Tools, Link, Edit, CircleCheck, Timer, Warning, CircleCloseFilled, UploadFilled, Promotion } from '@element-plus/icons-vue'
import { traceApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const list = ref([])
const dashboard = reactive({ totalPending: 0, highRiskCount: 0, handledRate: 0, avgRespondTime: '-' })
const handleVisible = ref(false)
const fbLoading = ref(false)
const handleForm = reactive({ id: null, status: 'PROCESSING', assignee: '', note: '', evidence: '' })

const uploadUrl = '/api/v1/trace/quality/upload-attachment'

const toTrace = (id) => {
  localStorage.setItem('traceId', id)
  router.push('/trace')
}

const fetchList = async () => {
  loading.value = true
  try {
    const [resL, resD] = await Promise.all([
      traceApi.getWarnings(),
      traceApi.getWarningDashboard()
    ])
    list.value = resL.data
    Object.assign(dashboard, resD.data)
  } catch (e) {
    console.error("同步预警看板失败")
  } finally {
    loading.value = false
  }
}

const openHandleDialog = (row) => {
  Object.assign(handleForm, {
    id: row.id,
    status: row.status === 'PENDING' ? 'PROCESSING' : row.status,
    assignee: userStore.fullName,
    note: row.handleNote || '',
    evidence: ''
  })
  handleVisible.value = true
}

const submitHandle = async () => {
  if (!handleForm.note) return ElMessage.warning('请填写处理或复盘意见')
  fbLoading.value = true
  try {
    await traceApi.processWarning(handleForm.id, handleForm)
    ElMessage.success('异常已同步区块链存证，状态更新成功')
    handleVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error('流程更新失败')
  } finally {
    fbLoading.value = false
  }
}

const getLevelClass = (l) => l === 'FATAL' ? 'level-fatal' : (l === 'SERIOUS' ? 'level-serious' : 'level-normal')
const formatLevel = (l) => l === 'FATAL' ? '致命' : (l === 'SERIOUS' ? '严重' : '一般')
const formatStatus = (s) => s === 'PENDING' ? '未启动' : (s === 'PROCESSING' ? '整改中' : '异常排除')
const getStatusStep = (s) => s === 'PENDING' ? 1 : (s === 'PROCESSING' ? 2 : 3)

const onUploadSuccess = (res) => {
  handleForm.evidence = res.fileName
  ElMessage.success('证据文件已挂载')
}

onMounted(fetchList)
</script>

<style scoped>
.stat-card {
  border-radius: 8px;
  border: none;
  transition: 0.3s;
  height: 110px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.stat-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stat-value {
  font-size: 26px;
  font-weight: bold;
  color: #303133;
}

.text-red { color: #F56C6C; }
.text-orange { color: #E6A23C; }

.level-fatal { background-color: #fef0f0; color: #f56c6c; border: 1px solid #fde2e2; }
.level-serious { background-color: #fdf6ec; color: #e6a23c; border: 1px solid #faecd8; }
.level-normal { background-color: #ecf5ff; color: #409eff; border: 1px solid #d9ecff; }
</style>
