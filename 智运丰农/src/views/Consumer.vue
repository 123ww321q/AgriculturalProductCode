<template>
  <div class="consumer-container">
    <div class="consumer-header">
      <h1>🌱 智运丰农 - 农产品溯源查询</h1>
      <p>扫描产品二维码或输入溯源码，查询产品全链路信息</p>
    </div>

    <div class="search-box">
      <el-input
        v-model="searchId"
        placeholder="请输入溯源码 (UUID)"
        size="large"
        clearable
        @keyup.enter="search"
        style="width: 500px;"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button type="primary" size="large" @click="search" :loading="loading" style="margin-left: 10px;">
        立即查询
      </el-button>
    </div>

    <div v-if="result" class="result-container">
      <div class="product-card">
        <div class="product-header">
          <div class="product-title">
            <h2>{{ result.productInfo.name }}</h2>
            <el-tag type="success" effect="dark">区块链验证通过</el-tag>
          </div>
          <div class="qr-code">
            <img :src="getQrCodeUrl()" alt="溯源二维码">
          </div>
        </div>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="溯源编号">{{ result.productInfo.id }}</el-descriptions-item>
          <el-descriptions-item label="产品分类">{{ result.productInfo.category }}</el-descriptions-item>
          <el-descriptions-item label="原产地">{{ result.productInfo.origin }}</el-descriptions-item>
          <el-descriptions-item label="当前位置">{{ result.productInfo.currentLocation || '运输中' }}</el-descriptions-item>
          <el-descriptions-item label="产品状态">
            <el-tag :type="getStatusType(result.productInfo.status)">{{ formatAction(result.productInfo.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ formatTime(result.productInfo.updateTime) }}</el-descriptions-item>
        </el-descriptions>

        <div class="blockchain-hash">
          <span class="label">区块链存证哈希：</span>
          <span class="hash">{{ result.productInfo.txId }}</span>
        </div>
      </div>

      <div class="trace-section">
        <h3><el-icon><Timer /></el-icon> 全链路追溯时间轴</h3>
        <el-timeline>
          <el-timeline-item
            v-for="(item, index) in result.traceabilityChain"
            :key="index"
            :timestamp="formatTime(item.recordTime)"
            placement="top"
            :type="item.action.includes('FAIL') ? 'danger' : 'primary'"
          >
            <el-card shadow="hover">
              <h4>{{ formatAction(item.action) }}</h4>
              <p><el-icon><Location /></el-icon> {{ item.location }}</p>
              <p><el-icon><User /></el-icon> 经办人：{{ item.operator }}</p>
              <p v-if="item.note"><el-icon><Document /></el-icon> {{ item.note }}</p>
            </el-card>
          </el-timeline-item>
        </el-timeline>
      </div>

      <div class="quality-section" v-if="result.qualityChecks && result.qualityChecks.length">
        <h3><el-icon><Checked /></el-icon> 质检报告</h3>
        <el-table :data="result.qualityChecks" border stripe>
          <el-table-column prop="checkItem" label="检测项目"></el-table-column>
          <el-table-column prop="standard" label="执行标准"></el-table-column>
          <el-table-column prop="resultValue" label="实测数值"></el-table-column>
          <el-table-column label="判定结果">
            <template #default="{ row }">
              <el-tag :type="row.checkResult === 'PASS' ? 'success' : 'danger'">
                {{ row.checkResult === 'PASS' ? '合格' : '不合格' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="orgName" label="检测机构"></el-table-column>
        </el-table>
      </div>

      <div class="feedback-section">
        <el-button type="warning" plain @click="feedbackVisible = true">
          <el-icon><Warning /></el-icon> 数据纠错反馈
        </el-button>
        <el-button type="success" plain @click="downloadReport">
          <el-icon><Download /></el-icon> 下载溯源报告
        </el-button>
      </div>
    </div>

    <el-empty v-else-if="!loading" description="请输入溯源码查询产品信息" />

    <el-dialog v-model="feedbackVisible" title="数据纠错反馈" width="400px">
      <el-form>
        <el-form-item label="问题描述">
          <el-input type="textarea" v-model="feedbackContent" rows="4" placeholder="请描述您发现的问题..."></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="feedbackVisible = false">取消</el-button>
        <el-button type="primary" @click="submitFeedback">提交反馈</el-button>
      </template>
    </el-dialog>

    <div class="footer">
      <p>© 2025 智运丰农 - 农产品溯源系统 | 基于区块链技术保障数据安全</p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Timer, Location, User, Document, Checked, Warning, Download } from '@element-plus/icons-vue'
import { traceApi } from '@/api'

const searchId = ref('')
const result = ref(null)
const loading = ref(false)
const feedbackVisible = ref(false)
const feedbackContent = ref('')

const actionMap = {
  'INITIAL_ENTRY': '源头生产录入',
  'QUALITY_PASS': '品质检测合格',
  'QUALITY_FAIL': '品质检测不合格',
  'QUALITY_ING': '检测结果待审核',
  'TRANSPORT_START': '冷链分拨启运',
  'TRANSPORT_ARRIVE': '到达区域枢纽',
  'ON_SALE': '终端上架在售',
  'EXCEPTION_RESOLVED': '异常闭环存档'
}

const formatAction = (v) => actionMap[v] || v

const getStatusType = (s) => {
  if (s === 'ON_SALE') return 'success'
  if (s && s.includes('TRANSPORT')) return 'warning'
  return 'primary'
}

const formatTime = (t) => t ? t.replace('T', ' ').substring(0, 16) : ''

const getQrCodeUrl = () => {
  if (!result.value) return ''
  const data = `产品：${result.value.productInfo.name}\n溯源码：${result.value.productInfo.id}\n产地：${result.value.productInfo.origin}`
  return `https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=${encodeURIComponent(data)}`
}

const search = async () => {
  if (!searchId.value) {
    return ElMessage.warning('请输入溯源码')
  }
  loading.value = true
  try {
    const res = await traceApi.getTraceability(searchId.value)
    result.value = res.data
    ElMessage.success('查询成功')
  } catch (e) {
    ElMessage.error('未找到该溯源码对应的产品信息')
    result.value = null
  } finally {
    loading.value = false
  }
}

const submitFeedback = async () => {
  if (!feedbackContent.value) {
    return ElMessage.warning('请填写问题描述')
  }
  if (result.value) {
    await traceApi.submitFeedback(result.value.productInfo.id, {
      content: feedbackContent.value,
      user: '消费者'
    })
    ElMessage.success('反馈已提交，感谢您的监督')
    feedbackVisible.value = false
    feedbackContent.value = ''
  }
}

const downloadReport = () => {
  if (result.value) {
    window.open(`/api/v1/trace/${result.value.productInfo.id}/report`, '_blank')
  }
}

onMounted(() => {
  const traceId = localStorage.getItem('traceId')
  if (traceId) {
    searchId.value = traceId
    localStorage.removeItem('traceId')
    search()
  }
})
</script>

<style scoped>
.consumer-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 40px 20px;
}

.consumer-header {
  text-align: center;
  color: white;
  margin-bottom: 40px;
}

.consumer-header h1 {
  font-size: 32px;
  margin-bottom: 10px;
}

.consumer-header p {
  font-size: 16px;
  opacity: 0.9;
}

.search-box {
  display: flex;
  justify-content: center;
  margin-bottom: 40px;
}

.result-container {
  max-width: 900px;
  margin: 0 auto;
}

.product-card {
  background: white;
  border-radius: 12px;
  padding: 30px;
  margin-bottom: 30px;
  box-shadow: 0 10px 40px rgba(0,0,0,0.1);
}

.product-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
}

.product-title h2 {
  font-size: 24px;
  margin: 0 0 10px 0;
}

.qr-code img {
  width: 120px;
  height: 120px;
  border: 2px solid #eee;
  border-radius: 8px;
}

.blockchain-hash {
  margin-top: 20px;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 8px;
  border-left: 4px solid #67c23a;
}

.blockchain-hash .label {
  font-weight: bold;
  color: #606266;
}

.blockchain-hash .hash {
  font-family: monospace;
  color: #67c23a;
  word-break: break-all;
}

.trace-section,
.quality-section {
  background: white;
  border-radius: 12px;
  padding: 30px;
  margin-bottom: 30px;
  box-shadow: 0 10px 40px rgba(0,0,0,0.1);
}

.trace-section h3,
.quality-section h3 {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
  color: #303133;
}

.feedback-section {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-bottom: 30px;
}

.footer {
  text-align: center;
  color: rgba(255,255,255,0.8);
  margin-top: 40px;
}
</style>
