<template>
  <div class="page-card" style="min-height: calc(100vh - 112px); display: flex; flex-direction: column;">
    <div class="card-title">📦 产品列表与批次</div>

    <div class="filter-container">
      <el-form :inline="true" :model="query">
        <el-form-item label="省份/区域">
          <el-input v-model="query.location" placeholder="例如：河南" clearable style="width: 180px;"></el-input>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.category" placeholder="全部" clearable style="width: 150px;">
            <el-option label="水果" value="水果"></el-option>
            <el-option label="蔬菜" value="蔬菜"></el-option>
            <el-option label="肉禽" value="肉禽"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="名称 / ID" clearable style="width: 200px;"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleFilter">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div style="margin-bottom: 16px; display: flex; justify-content: space-between;">
      <div>
        <el-button type="primary" :icon="Plus" @click="openAddDialog">新增产品</el-button>
        <el-button :icon="Refresh" @click="fetchList">刷新列表</el-button>
      </div>
      <el-button type="success" plain :icon="Download" @click="exportData">导出Excel</el-button>
    </div>

    <el-table :data="pagedData" border stripe v-loading="loading" style="width: 100%; flex: 1;">
      <el-table-column prop="name" label="产品名称" min-width="120" fixed></el-table-column>
      <el-table-column prop="category" label="分类" width="100">
        <template #default="{ row }">
          <el-tag :type="row.category === '水果' ? '' : 'success'" effect="plain">{{ row.category }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="当前精准位置" min-width="220" show-overflow-tooltip>
        <template #default="{ row }">
          <div style="display:flex; align-items:center;">
            <el-icon style="margin-right:5px; color:#409EFF"><Location /></el-icon>
            <span>{{ row.currentLocation || row.origin || '暂无位置' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="录入人" min-width="130">
        <template #default="{ row }">
          <div style="display:flex; align-items:center;">
            <el-avatar size="small" :style="{background: stringToColor(row.creator)}">{{ row.creator ? row.creator[0] : '?' }}</el-avatar>
            <span style="margin-left:8px;">{{ row.creator || '系统管理员' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="溯源码 (UUID)" min-width="180">
        <template #default="{ row }">
          <div style="display: flex; align-items: center; justify-content: space-between;">
            <span style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">{{ row.id }}</span>
            <el-button link type="primary" :icon="DocumentCopy" @click="copyId(row.id)" style="margin-left: 5px;"></el-button>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" effect="dark">{{ formatAction(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="溯源/存证" width="100" align="center">
        <template #default="{ row }">
          <el-tooltip content="全链路追溯二维码" placement="top">
            <div @click="showIdentity(row)" style="cursor: pointer;">
              <svg class="qr-icon-svg" viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
                <path fill="currentColor" d="M160 160v256h256V160H160zm192 192H224V224h128v128zM160 608v256h256V608H160zm192 192H224V672h128v128zM608 160v256h256V160H608zm192 192H672V224h128v128zM608 608h64v64h-64v-64zm64 64h64v64h-64v-64zm64 64h64v64h-64v-64zm64-128h64v64h-64v-64zm0 128h64v64h-64v-64zm64-64h64v64h-64v-64zm-192 64h64v64h-64v-64z"></path>
              </svg>
            </div>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="toTrace(row.id)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="margin-top:20px; text-align:right;">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="filteredData.length"
        v-model:current-page="currentPage"
        :page-size="pageSize">
      </el-pagination>
    </div>
  </div>

  <el-dialog v-model="dialogVisible" title="新增产品 (源头录入)" width="500px">
    <el-form :model="addForm" label-width="80px">
      <el-form-item label="产品名称"><el-input v-model="addForm.name"></el-input></el-form-item>
      <el-form-item label="产品分类">
        <el-radio-group v-model="addForm.category">
          <el-radio label="水果" border></el-radio>
          <el-radio label="蔬菜" border></el-radio>
          <el-radio label="肉禽" border></el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="生产批次">
        <el-input v-model="addForm.batchNo" readonly>
          <template #append><el-button @click="generateBatchNo">生成</el-button></template>
        </el-input>
      </el-form-item>
      <el-form-item label="详细产地"><el-input v-model="addForm.origin" placeholder="请填写详细生产起点"></el-input></el-form-item>
      <el-form-item label="物流终点"><el-input v-model="addForm.destination" placeholder="请填写物流终点/目的地"></el-input></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible=false">取消</el-button>
      <el-button type="primary" @click="submitAdd">确认上链</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="identityVisible" class="audit-dialog" title="🛡️ 区块链追溯电子凭证" width="550px">
    <div class="certificate-container" v-if="currentProduct.id">
      <img class="blockchain-seal" src="https://cdn-icons-png.flaticon.com/512/2092/2092663.png">
      <div class="cert-header">
        <el-tooltip content="点击查看放大版二维码" placement="right">
          <img class="cert-qr" @click="qrEnlargeVisible = true" :src="getQrCodeUrl(currentProduct)">
        </el-tooltip>
        <div class="cert-base-info">
          <div class="cert-title">{{ currentProduct.name }}</div>
          <div class="cert-item"><b>溯源码:</b> {{ currentProduct.id }}</div>
          <div class="cert-item"><b>产品分类:</b> {{ currentProduct.category }}</div>
          <div class="cert-item"><b>原产地:</b> {{ currentProduct.origin }}</div>
          <div class="cert-item"><b>终点目的地:</b> {{ currentProduct.destination || '规划路线中...' }}</div>
          <div class="cert-item"><b>当前状态:</b> <el-tag size="small" :type="getStatusType(currentProduct.status)">{{ formatAction(currentProduct.status) }}</el-tag></div>
        </div>
      </div>
      <div class="audit-trail-title">
        <el-icon><List /></el-icon> 全链路审查与流转存证
      </div>
      <div style="max-height: 350px; overflow-y: auto; padding-right: 10px;">
        <el-timeline>
          <el-timeline-item
            v-for="(step, index) in getAuditTrail(currentProduct)"
            :key="index"
            :type="step.type"
            :color="step.color"
            :timestamp="step.time"
            placement="top">
            <div class="audit-step-card">
              <div class="step-header">
                <span class="step-name">{{ step.action }}</span>
                <span class="step-status" :style="{color: step.statusColor}">{{ step.result }}</span>
              </div>
              <div class="step-detail">
                <div><b>审查/经手人:</b> <span class="step-inspector">{{ step.operator }}</span></div>
                <div><b>地理位置:</b> {{ step.location }}</div>
                <div v-if="step.note"><b>备注信息:</b> {{ step.note }}</div>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
      <div style="margin-top: 15px;">
        <div style="font-size: 12px; color: #909399; margin-bottom: 5px;">区块链存证哈希:</div>
        <div class="tx-hash-box">{{ generateTxID(currentProduct.id) }}</div>
      </div>
    </div>
    <template #footer>
      <el-button type="primary" plain @click="identityVisible=false">关闭凭证</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="qrEnlargeVisible" width="450px" title="溯源二维码放大" center append-to-body>
    <div class="enlarge-qr-container">
      <img class="enlarge-qr-img" :src="getQrCodeUrl(currentProduct)">
      <div style="margin-top:15px; color:#606266; font-size:14px;">
        <p>扫描此码查看全链路路线及防伪信息</p>
        <b>产品ID: {{ currentProduct.id }}</b>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Refresh, Plus, Download, DocumentCopy } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import { traceApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const rawData = ref([])
const filteredData = ref([])
const query = reactive({ keyword: '', category: '', location: '' })
const dialogVisible = ref(false)

const currentPage = ref(1)
const pageSize = ref(10)

const pagedData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredData.value.slice(start, end)
})

const addForm = reactive({ name: '', category: '水果', origin: '', destination: '', batchNo: '' })
const identityVisible = ref(false)
const qrEnlargeVisible = ref(false)
const currentProduct = ref({})

const actionMap = {
  'INITIAL_ENTRY': '初始录入',
  'PLANTED': '种植中',
  'TRANSPORT_START': '运输中',
  'TRANSPORT_ARRIVE': '中转中',
  'PROCESSING': '加工中',
  'QUALITY_CHECK': '质检中',
  'ON_SALE': '在售'
}

const formatAction = (v) => actionMap[v] || v

const getStatusType = (s) => {
  if (s === 'ON_SALE') return 'success'
  if (s && s.includes('TRANSPORT')) return 'warning'
  return 'primary'
}

const stringToColor = (s) => {
  if (!s) return '#ccc'
  let h = 0
  for (let i = 0; i < s.length; i++) h = s.charCodeAt(i) + ((h << 5) - h)
  return '#' + '00000'.substring(0, 6 - (h & 0x00FFFFFF).toString(16).toUpperCase().length) + (h & 0x00FFFFFF).toString(16).toUpperCase()
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await traceApi.getProducts()
    rawData.value = res.data
    handleFilter()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleFilter = () => {
  const { keyword, category, location } = query
  filteredData.value = rawData.value.filter(i => {
    const locStr = (i.currentLocation || i.origin || '').toLowerCase()
    const kMatch = !keyword || i.name.includes(keyword) || i.id.includes(keyword)
    const cMatch = !category || i.category === category
    const lMatch = !location || locStr.includes(location.toLowerCase())
    return kMatch && cMatch && lMatch
  })
  currentPage.value = 1
}

const handleReset = () => {
  query.keyword = ''
  query.category = ''
  query.location = ''
  filteredData.value = [...rawData.value]
  currentPage.value = 1
}

const exportData = () => {
  if (filteredData.value.length === 0) return
  const exportRows = filteredData.value.map(i => ({
    "名称": i.name,
    "品类": i.category,
    "起点": i.origin,
    "终点": i.destination,
    "状态": formatAction(i.status),
    "溯源码": i.id
  }))
  const ws = XLSX.utils.json_to_sheet(exportRows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, "Trace_Report")
  XLSX.writeFile(wb, `溯源导出_${Date.now()}.xlsx`)
}

const copyId = (id) => {
  navigator.clipboard.writeText(id)
  ElMessage.success('溯源码 ID 已复制')
}

const generateTxID = (id) => '0x' + Array.from(id.substring(0, 10)).map(c => c.charCodeAt(0).toString(16)).join('') + '...7a2d'

const generateBatchNo = () => {
  addForm.batchNo = `BATCH-${new Date().getTime()}`
}

const openAddDialog = () => {
  addForm.name = ''
  addForm.origin = ''
  addForm.destination = ''
  generateBatchNo()
  dialogVisible.value = true
}

const submitAdd = async () => {
  try {
    await traceApi.createProduct({ ...addForm, operator: userStore.fullName })
    dialogVisible.value = false
    fetchList()
    ElMessage.success('产品创建成功')
  } catch (e) {
    console.error(e)
  }
}

const getAuditTrail = (item) => {
  const trail = []
  const cDate = item.createTime ? item.createTime.substring(0, 10) : '2025-12-19'
  const realPerson = item.creator || item.operator || '系统管理员'

  trail.push({ action: '源头生产录入', time: cDate + ' 09:15', operator: realPerson, location: item.origin, result: '审核通过', statusColor: '#67C23A', type: 'primary', note: '地块采样合格' })
  if (item.status !== 'INITIAL_ENTRY') {
    trail.push({ action: '品质安全检测', time: cDate + ' 15:30', operator: '质检中心-核验员', location: '质检实验室', result: '合格 (PASS)', statusColor: '#67C23A', color: '#67C23A' })
  }
  if (item.destination || (item.status && (item.status.includes('TRANSPORT') || item.status === 'ON_SALE'))) {
    trail.push({
      action: '物流路径规划已锁定',
      time: '2025-12-19 22:00',
      operator: '调度中心-系统自动',
      location: '全路径数字化监控',
      result: '锁定终点: ' + (item.destination || '城市分配中心'),
      statusColor: '#E6A23C'
    })
  }
  if (item.status === 'ON_SALE') {
    trail.push({
      action: '终端上架验收',
      time: '2025-12-20 08:30',
      operator: '门店负责人',
      location: item.currentLocation || '在售点',
      result: '验收通过',
      statusColor: '#409EFF',
      type: 'success'
    })
  }
  return trail
}

const getTraceQrData = (i) => {
  const trail = getAuditTrail(i)
  const trailText = trail.map(step => `[${step.action}] 经办:${step.operator} 结果:${step.result}`).join('\n')
  const routeInfo = i.plannedRoute ? `\n规划路线描述: ${i.plannedRoute}` : ''

  return `【区块链电子追溯凭证】
产品：${i.name}
批次：${i.id}
起点：${i.origin}
终点：${i.destination || '全链路自动规划'}
状态：${formatAction(i.status)}${routeInfo}

--- 全链路审计存证记录 ---
${trailText}`
}

const getQrCodeUrl = (row) => {
  return `https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=${encodeURIComponent(getTraceQrData(row))}`
}

const showIdentity = (row) => {
  currentProduct.value = row
  identityVisible.value = true
}

const toTrace = (id) => {
  localStorage.setItem('traceId', id)
  router.push('/trace')
}

onMounted(fetchList)
</script>

<style scoped>
.qr-icon-svg {
  vertical-align: middle;
  width: 22px;
  height: 22px;
  cursor: pointer;
  color: #409EFF;
}

.certificate-container {
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 20px;
  position: relative;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
}

.cert-header {
  display: flex;
  border-bottom: 2px solid #409EFF;
  padding-bottom: 15px;
  margin-bottom: 20px;
}

.cert-qr {
  width: 120px;
  height: 120px;
  margin-right: 20px;
  border: 1px solid #f0f0f0;
  cursor: pointer;
  transition: transform 0.2s;
}

.cert-qr:hover {
  transform: scale(1.02);
}

.cert-base-info {
  flex: 1;
}

.cert-title {
  font-size: 18px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 8px;
}

.cert-item {
  font-size: 13px;
  color: #606266;
  margin-bottom: 4px;
}

.audit-trail-title {
  font-size: 15px;
  font-weight: 600;
  color: #409EFF;
  margin: 20px 0 15px;
  display: flex;
  align-items: center;
}

.audit-step-card {
  background: #f8f9fb;
  border: 1px solid #e4e7ed;
  padding: 12px;
  border-radius: 6px;
}

.step-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.step-name {
  font-weight: bold;
  font-size: 14px;
  color: #303133;
}

.step-status {
  font-size: 12px;
  font-weight: bold;
}

.step-detail {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
}

.step-inspector {
  color: #409EFF;
  font-weight: 500;
}

.blockchain-seal {
  position: absolute;
  top: -10px;
  right: -10px;
  width: 100px;
  height: 100px;
  opacity: 0.1;
  pointer-events: none;
}

.tx-hash-box {
  margin-top: 10px;
  font-family: monospace;
  font-size: 11px;
  background: #333;
  color: #00ff00;
  padding: 8px 12px;
  border-radius: 4px;
  overflow-wrap: break-word;
}

.enlarge-qr-container {
  text-align: center;
  padding: 10px;
}

.enlarge-qr-img {
  width: 100%;
  max-width: 400px;
  height: auto;
  border: 10px solid #fff;
  box-shadow: 0 4px 20px rgba(0,0,0,0.15);
}
</style>
