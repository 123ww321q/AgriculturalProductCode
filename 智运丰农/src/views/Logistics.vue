<template>
  <div class="logistics-container">
    <div class="form-panel" :class="{ 'collapsed': isMapFull }">
      <h3 style="display:flex; align-items:center; gap:10px; margin-top:0;">
        <el-icon color="#409EFF"><Guide /></el-icon> 物流节点实时打点上链
      </h3>

      <el-form :model="form" label-position="top" size="large">
        <el-form-item label="溯源批次 ID (UUID)">
          <el-input v-model="form.productId" placeholder="输入 ID 自动同步源头路线">
            <template #append>
              <el-button @click="loadRealPlannedRoute">
                <el-icon><MapLocation /></el-icon> 调取规划
              </el-button>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="当前到达位置">
          <el-input v-model="form.location" placeholder="输入地名或地图选点" @blur="geoSearch">
            <template #append><el-icon @click="geoSearch" style="cursor:pointer"><Search /></el-icon></template>
          </el-input>
          <div style="margin-top:8px;">
            <el-tag v-for="c in hotCities" :key="c" @click="quickLoc(c)" style="margin-right:8px; cursor:pointer" type="info" size="small">+ {{ c }}</el-tag>
          </div>
        </el-form-item>

        <el-form-item label="当前执行动作环节">
          <el-select v-model="form.action" style="width: 100%" placeholder="请选择物流或加工步骤">
            <el-option label="🚛 冷链分拨启运" value="TRANSPORT_START"></el-option>
            <el-option label="🏁 到达区域枢纽" value="TRANSPORT_ARRIVE"></el-option>
            <el-option label="🔬 运输质量抽检" value="QUALITY_CHECK"></el-option>
            <el-option label="🏭 加工中心包装完成" value="PROCESSING"></el-option>
            <el-option label="📦 仓储中心入库质存" value="STORAGE"></el-option>
            <el-option label="🏪 零售终端上架在售" value="ON_SALE"></el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="环节存证备注">
          <el-input v-model="form.note" type="textarea" :rows="3" placeholder="记录温度、封条编号等数据..." />
        </el-form-item>

        <el-button type="primary" style="width: 100%; height: 50px; font-weight:bold;" @click="submit" :loading="loading">
          确认环节信息并广播上链
        </el-button>
      </el-form>

      <div v-if="pathInfo.nodeList.length > 0" style="margin-top: 25px; padding: 20px; background: #fdfcfb; border: 1px solid #eee; border-radius: 8px;">
        <el-steps :active="form.pathStep" finish-status="success" align-center>
          <el-step v-for="n in pathInfo.nodeList" :key="n" :title="n"></el-step>
        </el-steps>
      </div>
    </div>

    <div class="map-panel" @dblclick="toggleMapSize">
      <div class="map-tip">💡 提示：双击地图可切换全屏/半屏视角</div>
      <div ref="mapElement" style="height: 100%; width: 100%; background: #f8f9fa; cursor: crosshair;"></div>

      <div class="map-info-card" v-if="pathInfo.hasPlannedRoute">
        <div style="font-weight:bold; color:#409EFF; font-size:14px; margin-bottom:10px;">物流轨迹数字化分析</div>
        <div style="font-size:12px; line-height:1.8; color:#666">
          路径状态：<b style="color:#67C23A">已同步源头规划</b><br>
          轨迹节点：<b style="color:#333">{{ pathInfo.pointCount }} 个坐标点</b><br>
          目标终点：<b style="color:#333">{{ pathInfo.destination || '解析中...' }}</b>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElNotification } from 'element-plus'
import { Guide, MapLocation, Search } from '@element-plus/icons-vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { traceApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const form = reactive({ productId: '', action: '', location: '', note: '', pathStep: 1 })
const loading = ref(false)
const isMapFull = ref(false)
const hotCities = ['北京', '上海', '广州', '郑州', '武汉', '西安']
const pathInfo = reactive({ hasPlannedRoute: false, pointCount: 0, nodeList: [], destination: '' })

const mapElement = ref(null)
let map = null
let currentMarker = null
let plannedPolyline = null

onMounted(() => {
  nextTick(() => {
    initMap()
  })
})

const initMap = () => {
  if (!mapElement.value) return
  map = L.map(mapElement.value, { zoomControl: false, doubleClickZoom: false }).setView([34.3, 108.9], 5)
  L.tileLayer('http://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}').addTo(map)

  map.on('click', async (e) => {
    const { lat, lng } = e.latlng
    updateMarker(lat, lng)
    try {
      const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}&accept-language=zh-CN`)
      const data = await res.json()
      form.location = data.display_name
    } catch (err) {
      form.location = `${lat.toFixed(4)}, ${lng.toFixed(4)}`
    }
  })
}

const toggleMapSize = () => {
  isMapFull.value = !isMapFull.value
  setTimeout(() => {
    if (map) map.invalidateSize()
  }, 400)
}

const updateMarker = (lat, lng) => {
  if (currentMarker && map) map.removeLayer(currentMarker)
  currentMarker = L.marker([lat, lng]).addTo(map)
  map.flyTo([lat, lng], 10)
}

const loadRealPlannedRoute = async () => {
  if (!form.productId) return ElMessage.warning("请输入批次 ID")
  try {
    const res = await traceApi.getTraceability(form.productId)
    const product = res.data.productInfo

    if (product.routePoints) {
      const points = JSON.parse(product.routePoints)
      renderTrajectory(points, product)
      ElMessage.success("源头 AI 规划路线已同步至当前地图")
    } else {
      ElMessage.warning("该批次未在源头进行路径规划，无法同步轨迹")
    }
  } catch (e) {
    ElMessage.error("档案调取失败，请检查批次 ID 是否正确")
  }
}

const renderTrajectory = (coords, data) => {
  if (plannedPolyline && map) map.removeLayer(plannedPolyline)

  plannedPolyline = L.polyline(coords, {
    color: '#409EFF',
    weight: 5,
    opacity: 0.8,
    dashArray: '10, 15',
    className: 'ant-path-style'
  }).addTo(map)

  map.fitBounds(plannedPolyline.getBounds())

  pathInfo.hasPlannedRoute = true
  pathInfo.pointCount = coords.length
  pathInfo.destination = data.destination
  pathInfo.nodeList = ['生产源头', '冷链流转', '终端网点']
}

const geoSearch = async () => {
  if (!form.location) return
  try {
    const res = await fetch(`https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(form.location)}&limit=1`)
    const data = await res.json()
    if (data.length > 0) updateMarker(parseFloat(data[0].lat), parseFloat(data[0].lon))
  } catch (e) {
    console.error(e)
  }
}

const quickLoc = (city) => {
  form.location = city
  geoSearch()
}

const submit = async () => {
  if (!form.productId || !form.action || !form.location) {
    return ElMessage.warning("请完整填写核验信息")
  }
  loading.value = true
  try {
    await traceApi.updateStatus(form.productId, {
      action: form.action,
      location: form.location,
      note: form.note,
      operator: userStore.fullName
    })
    ElNotification({ title: '流转同步成功', message: '当前节点已存证至区块链', type: 'success' })
    form.pathStep = 2
  } catch (err) {
    ElMessage.error("档案同步失败，请检查后端服务")
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.logistics-container {
  height: calc(100vh - 112px);
  display: flex;
  overflow: hidden;
  position: relative;
  margin: -24px;
  background: #fff;
}

.form-panel {
  width: 50%;
  padding: 30px;
  overflow-y: auto;
  background: #fff;
  border-right: 1px solid #e6e6e6;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  flex-shrink: 0;
}

.form-panel.collapsed {
  width: 0;
  padding: 0;
  overflow: hidden;
  border: none;
}

.map-panel {
  flex: 1;
  position: relative;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.map-tip {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 1000;
  background: rgba(0,0,0,0.6);
  color: white;
  padding: 5px 12px;
  border-radius: 20px;
  font-size: 12px;
  pointer-events: none;
}

.map-info-card {
  position: absolute;
  top: 20px;
  right: 20px;
  background: rgba(255,255,255,0.95);
  padding: 15px;
  border-radius: 8px;
  box-shadow: 0 4px 15px rgba(0,0,0,0.15);
  z-index: 1000;
  width: 240px;
  border-left: 4px solid #409EFF;
}

.ant-path-style {
  stroke-dasharray: 10, 15;
  animation: ant-path-move 5s linear infinite;
}

@keyframes ant-path-move {
  from { stroke-dashoffset: 100; }
  to { stroke-dashoffset: 0; }
}
</style>
