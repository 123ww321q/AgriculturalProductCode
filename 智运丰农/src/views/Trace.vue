<template>
  <div>
    <div class="search-banner">
      <h2 style="margin-top: 0"><el-icon style="vertical-align: middle;"><Search /></el-icon> 全链路溯源档案深度核验</h2>
      <div style="display:flex; justify-content:center; gap:10px;">
        <el-input v-model="searchId" placeholder="输入溯源 UUID (溯源码)" size="large" style="width:500px" clearable @keyup.enter="search"></el-input>
        <el-button type="primary" size="large" @click="search" :loading="loading" :icon="Search">立即核验</el-button>
      </div>
    </div>

    <div v-if="result" class="result-container">
      <div class="main-result">
        <div class="identity-card">
          <img src="https://cdn-icons-png.flaticon.com/512/7595/7595571.png" class="verified-stamp">
          <div style="font-size: 24px; font-weight: bold; margin-bottom: 15px;">
            <el-icon style="vertical-align: middle; margin-right: 8px;"><List /></el-icon>{{ result.productInfo.name }}
          </div>
          <el-descriptions :column="2" border direction="vertical">
            <el-descriptions-item label="生产批次/UUID"><el-icon><Link /></el-icon> {{ result.productInfo.id }}</el-descriptions-item>
            <el-descriptions-item label="当前实时位置">
              <el-icon><MapLocation /></el-icon> <el-tag type="warning" effect="plain">{{ result.productInfo.currentLocation }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="原产地/基地"><el-icon><Location /></el-icon> {{ result.productInfo.origin }}</el-descriptions-item>
            <el-descriptions-item label="核验结论"><el-icon><CircleCheck /></el-icon> <el-tag type="success">区块链验证通过</el-tag></el-descriptions-item>
          </el-descriptions>
          <div class="hash-tag">⛓️ Blockchain TxID: {{ result.productInfo.txId }}</div>
        </div>

        <div class="page-card">
          <div style="font-weight: bold; margin-bottom: 15px;"><el-icon><MapLocation /></el-icon> 实时物流位置追踪 (基于物理地址解析)</div>
          <div ref="traceMap" style="height: 400px; border-radius: 8px; border: 1px solid #ebeef5;"></div>
        </div>

        <div class="page-card">
          <div style="font-weight: bold; margin-bottom: 25px;"><el-icon><Timer /></el-icon> 全流程数字化审计链条</div>
          <el-timeline>
            <el-timeline-item
              v-for="(t, i) in result.traceabilityChain"
              :key="i"
              :timestamp="t.recordTime ? t.recordTime.replace('T',' ') : ''"
              placement="top"
              :type="t.action.includes('FAIL')?'danger':'primary'"
            >
              <el-card class="node-card" shadow="hover">
                <h4 :style="{ color: t.action.includes('FAIL') ? '#f56c6c' : '#303133' }">{{ formatAction(t.action) }}</h4>
                <p style="font-size:13px; color:#666">位置：{{ t.location }} | 经办人：{{ t.operator }}</p>

                <div v-if="(t.action.includes('QUALITY') || t.action.includes('质检')) && result.qualityChecks.length" class="quality-tag" :class="t.action.includes('FAIL') ? 'bg-fail' : 'bg-pass'">
                  <div style="margin-bottom:8px; font-weight:bold;">
                    <el-icon><Checked /></el-icon> 质检详细结果核查：
                  </div>
                  <div v-for="qc in result.qualityChecks" :key="qc.id" style="margin-bottom:5px; font-size: 13px;">
                    • {{ qc.checkItem }}:
                    <b :style="{ color: qc.checkResult === 'PASS' ? '#67c23a' : '#f56c6c' }">
                      {{ qc.checkResult === 'PASS' ? '合格' : '不合格' }}
                      ({{ qc.resultValue || '达标' }})
                    </b>
                    <el-button v-if="qc.attachment" link type="primary" size="small" @click="viewFile(qc.attachment)" style="margin-left:15px;" :icon="Document">查看报告原文</el-button>
                  </div>
                </div>
              </el-card>
            </el-timeline-item>
          </el-timeline>
        </div>
      </div>

      <div class="side-panel">
        <div class="history-aside">
          <h4 style="margin-top:0"><el-icon><Collection /></el-icon> 最近核验记录</h4>
          <div v-for="hid in history" :key="hid" style="margin-bottom: 10px;">
            <el-link type="primary" style="font-size:12px" @click="searchId=hid; search()">
              <el-icon><Timer /></el-icon> {{ hid.substring(0,25) }}...
            </el-link>
          </div>
          <el-divider></el-divider>
          <el-button type="success" style="width: 100%" :icon="Download" @click="realDownload">导出 PDF 认证报告</el-button>
          <el-button type="danger" plain style="width: 100%; margin-top: 10px; margin-left: 0" :icon="Warning" @click="feedbackVisible = true">数据纠错反馈</el-button>
        </div>
      </div>
    </div>
    <el-empty v-else description="请输入有效溯源码 UUID 进行全链路核验"></el-empty>

    <el-dialog v-model="feedbackVisible" title="异常数据报错反馈" width="400px">
      <el-form>
        <el-form-item label="异常描述">
          <el-input type="textarea" v-model="fContent" placeholder="请详细描述您发现的数据错误..." rows="4"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitFB" type="primary" :icon="Promotion">提交反馈</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, List, Link, MapLocation, Location, CircleCheck, Timer, Checked, Collection, Download, Warning, Document, Promotion } from '@element-plus/icons-vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { traceApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const searchId = ref('')
const result = ref(null)
const loading = ref(false)
const history = ref(JSON.parse(localStorage.getItem('trHistory') || '[]'))
const feedbackVisible = ref(false)
const fContent = ref('')

const traceMap = ref(null)
let mapInstance = null

const actionMap = {
  'INITIAL_ENTRY': '源头生产录入',
  'QUALITY_PASS': '品质检测合格',
  'QUALITY_FAIL': '⚠️ 品质检测不合格',
  'QUALITY_ING': '检测结果待审核',
  'TRANSPORT_START': '冷链分拨启运',
  'ON_SALE': '终端上架在售',
  'EXCEPTION_RESOLVED': '异常闭环存档'
}

const formatAction = (v) => actionMap[v] || v

const search = async () => {
  if (!searchId.value) return
  loading.value = true
  try {
    const res = await traceApi.getTraceability(searchId.value)
    result.value = res.data

    if (!history.value.includes(searchId.value)) {
      history.value.unshift(searchId.value)
      if (history.value.length > 5) history.value.pop()
      localStorage.setItem('trHistory', JSON.stringify(history.value))
    }
    nextTick(() => {
      initMap(result.value.productInfo.currentLocation)
    })
    ElMessage.success('档案调取成功')
  } catch (e) {
    ElMessage.error('未找到对应溯源信息')
    result.value = null
  } finally {
    loading.value = false
  }
}

const initMap = async (address) => {
  if (mapInstance) mapInstance.remove()
  if (!traceMap.value) return
  mapInstance = L.map(traceMap.value).setView([34.34, 108.93], 4)
  L.tileLayer('http://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}').addTo(mapInstance)
  try {
    const geo = await fetch(`https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(address)}&limit=1`)
    const data = await geo.json()
    if (data.length > 0) {
      const coords = [parseFloat(data[0].lat), parseFloat(data[0].lon)]
      L.marker(coords).addTo(mapInstance).bindPopup(`<b>当前实时位置：</b><br>${address}`).openPopup()
      mapInstance.flyTo(coords, 10)
    }
  } catch (e) {
    console.error(e)
  }
}

const realDownload = () => {
  if (result.value) {
    window.open(`/api/v1/trace/${result.value.productInfo.id}/report`, '_blank')
  }
}

const viewFile = (name) => {
  window.open('/uploads/quality/' + name, '_blank')
}

const submitFB = async () => {
  if (!fContent.value) return
  if (result.value) {
    await traceApi.submitFeedback(result.value.productInfo.id, { content: fContent.value, user: userStore.fullName })
    ElMessage.success('报错反馈已提交后台处理')
    feedbackVisible.value = false
    fContent.value = ''
  }
}

onMounted(() => {
  const pid = localStorage.getItem('traceId')
  if (pid) {
    searchId.value = pid
    search()
    localStorage.removeItem('traceId')
  }
})
</script>

<style scoped>
.search-banner {
  background: #fff;
  padding: 30px;
  border-radius: 8px;
  margin-bottom: 24px;
  text-align: center;
  border: 1px solid #ebeef5;
}

.result-container {
  display: grid;
  grid-template-columns: 1fr 380px;
  gap: 24px;
}

.identity-card {
  background: linear-gradient(135deg, #1d2b3a 0%, #2d4a67 100%);
  color: #fff;
  padding: 24px;
  border-radius: 12px;
  position: relative;
  overflow: hidden;
  margin-bottom: 24px;
  box-shadow: 0 10px 20px rgba(0,0,0,0.15);
}

.verified-stamp {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 100px;
  opacity: 0.3;
}

.hash-tag {
  background: rgba(0,255,127,0.1);
  color: #00ff7f;
  font-family: monospace;
  padding: 10px;
  border-radius: 4px;
  font-size: 12px;
  word-break: break-all;
  margin-top: 15px;
  border: 1px solid rgba(0,255,127,0.3);
}

.history-aside {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  height: fit-content;
  position: sticky;
  top: 0;
}

.node-card {
  border-left: 4px solid #409EFF;
}

.quality-tag {
  margin-top: 12px;
  background: #f0f9eb;
  border: 1px solid #e1f3d8;
  padding: 12px;
  border-radius: 6px;
}

.bg-pass {
  background-color: #f0f9eb !important;
  border: 1px solid #c2e7b0;
}

.bg-fail {
  background-color: #fef0f0 !important;
  border: 1px solid #fbc4c4;
}
</style>
