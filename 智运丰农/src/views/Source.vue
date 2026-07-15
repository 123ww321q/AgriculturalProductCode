<template>
  <div>
    <el-row :gutter="24">
      <el-col :span="15">
        <div class="box-card">
          <div class="card-header">
            <span class="header-title">📄 基础信息录入与环境监测</span>
            <el-button type="primary" link :icon="CopyDocument" @click="loadTemplate">加载标准模板</el-button>
          </div>

          <el-form :model="form" label-width="100px">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="产品名称" required>
                  <el-input v-model="form.name" placeholder="如：精选阿克苏苹果"></el-input>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="产品分类">
                  <el-radio-group v-model="form.category">
                    <el-radio-button label="水果"></el-radio-button>
                    <el-radio-button label="蔬菜"></el-radio-button>
                    <el-radio-button label="肉禽"></el-radio-button>
                  </el-radio-group>
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="生产批次">
              <el-input v-model="form.batchNo" readonly>
                <template #append><el-button :icon="Refresh" @click="generateBatchNo">生成新批次</el-button></template>
              </el-input>
            </el-form-item>

            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="生产起点" required>
                  <el-input v-model="form.origin" placeholder="地图选点" readonly>
                    <template #append><el-button :icon="MapLocation" @click="openMapDialog('origin')"></el-button></template>
                  </el-input>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="物流终点" required>
                  <el-input v-model="form.destination" placeholder="地图选点" readonly>
                    <template #append><el-button :icon="Location" @click="openMapDialog('destination')"></el-button></template>
                  </el-input>
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="路线模式">
              <el-radio-group v-model="form.routeMode" @change="handleRouteModeChange">
                <el-radio label="auto">AI 智能导航规划</el-radio>
                <el-radio label="custom">手动选择途径点</el-radio>
              </el-radio-group>
              <el-button type="primary" link :icon="EditPen" @click="openMapDialog('route')" style="margin-left:15px;">
                {{ form.routeMode === 'auto' ? '查看/计算导航' : '去地图选点' }}
              </el-button>
              <el-tag v-if="form.plannedRoutePoints.length" size="small" type="success" style="margin-left: 10px;">已生成 {{ form.plannedRoutePoints.length }} 个轨迹点</el-tag>
            </el-form-item>

            <div class="iot-input-group" :class="{'iot-warning': isPhAbnormal}">
              <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:15px;">
                <div style="font-weight:bold; font-size:14px; color:#67C23A;">
                  <el-icon><Cpu /></el-icon> 生长环境参数监测 (IoT)
                </div>
                <el-radio-group v-model="form.iotMode" size="small">
                  <el-radio-button label="manual">手动</el-radio-button>
                  <el-radio-button label="auto">自动采集</el-radio-button>
                </el-radio-group>
              </div>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="气温" label-width="50px">
                    <el-input v-model="form.temp" :disabled="form.iotMode==='auto'">
                      <template #append>℃</template>
                    </el-input>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="湿度" label-width="50px">
                    <el-input v-model="form.humidity" :disabled="form.iotMode==='auto'">
                      <template #append>%</template>
                    </el-input>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="土壤pH" label-width="60px">
                    <el-input v-model="form.ph" :disabled="form.iotMode==='auto'">
                      <template #append>pH</template>
                    </el-input>
                  </el-form-item>
                </el-col>
              </el-row>
              <div v-if="form.iotMode === 'auto'" style="text-align:right;">
                <el-button type="success" size="small" :icon="Connection" @click="simulateIoT" :loading="iotLoading">同步传感器实时数据</el-button>
              </div>
            </div>

            <el-form-item label="农事记录">
              <el-input type="textarea" v-model="form.notes" rows="2" placeholder="详细记录施肥、药剂等使用情况"></el-input>
            </el-form-item>
          </el-form>
        </div>
      </el-col>

      <el-col :span="9">
        <div class="preview-sticky">
          <div class="box-card">
            <div class="card-header"><span class="header-title">🛡️ 实时档案存证预览</span></div>
            <div class="qr-section">
              <div v-if="form.batchNo">
                <img :src="getQrCodeUrl()" class="qr-img">
                <div style="font-weight:bold; margin-top:10px;">档案识别码：{{ form.batchNo }}</div>
              </div>
              <div v-else style="height:170px; display:flex; align-items:center; justify-content:center; color:#ccc;">等待生成生产批次...</div>
            </div>

            <el-timeline style="padding-left: 5px;">
              <el-timeline-item :type="form.name ? 'success' : 'info'" timestamp="流程节点 1">
                <h4>建立生产档案</h4>
                <p v-if="form.name">产品: {{ form.name }} (已录入)</p>
                <p v-else style="color:#999">待输入基础资料...</p>
              </el-timeline-item>
              <el-timeline-item :type="form.ph ? 'success' : 'info'" timestamp="流程节点 2">
                <h4>锚定环境数据</h4>
                <p v-if="form.ph">IoT 监测指标已同步成功</p>
                <p v-else style="color:#999">待同步环境参数...</p>
              </el-timeline-item>
              <el-timeline-item :type="form.plannedRoutePoints.length ? 'success' : 'info'" timestamp="流程节点 3">
                <h4>规划物流轨迹</h4>
                <p v-if="form.plannedRoutePoints.length">已锁定真实导航轨迹数据</p>
                <p v-else style="color:#999">待规划物流经停路线...</p>
              </el-timeline-item>
            </el-timeline>

            <div v-if="txHash" class="tx-hash-box">
              <b>Blockchain TxHash:</b><br>{{ txHash }}
            </div>

            <el-button type="primary" size="large" style="width: 100%; margin-top: 25px; font-weight:bold;" @click="submit" :loading="submitLoading" :icon="Lock">
              立即提交数据库并上链
            </el-button>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-dialog v-model="mapDialogVisible" :title="mapTitle" width="950px" @opened="initMap">
      <div class="map-control-hint" v-if="mapMode==='route'">
        <strong>{{ form.routeMode === 'auto' ? '自动导航模式' : '手动选点模式' }}</strong><br>
        {{ form.routeMode === 'auto' ? '系统将根据起点和终点自动计算贴合道路的物流路线。' : '请点击地图，按顺序手动标记运输途径停靠点。' }}
      </div>

      <div style="display:flex; gap:10px; margin-bottom:15px;">
        <el-input v-model="mapQuery" placeholder="搜索详细地名" @keyup.enter="handleMapSearch" style="width: 350px;"></el-input>
        <el-button type="primary" :icon="Search" @click="handleMapSearch">定位搜索</el-button>
        <el-divider direction="vertical" v-if="mapMode==='route'"></el-divider>
        <el-button v-if="mapMode==='route' && form.routeMode === 'auto'" type="success" :icon="Position" @click="autoCalculateRoute">一键AI规划路线</el-button>
        <el-button v-if="mapMode==='route'" type="danger" plain :icon="RefreshLeft" @click="clearCustomPath">清空轨迹</el-button>
      </div>

      <div ref="mapContainer" style="width:100%; height:450px; border-radius:4px; border:1px solid #dcdfe6; cursor:crosshair;" v-loading="mapLoading"></div>

      <div style="margin-top:15px; background:#f0f9eb; padding:12px; border-radius:4px; border: 1px solid #e1f3d8;" v-if="tempAddress">
        <strong><el-icon><LocationInformation /></el-icon> 选定地址：</strong> {{ tempAddress }}
      </div>

      <template #footer>
        <el-button @click="mapDialogVisible=false">取消</el-button>
        <el-button type="primary" @click="confirmMapAction" :disabled="mapMode !== 'route' && !tempAddress">确认并保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElNotification } from 'element-plus'
import { Refresh, MapLocation, Location, EditPen, Cpu, Connection, Lock, CopyDocument, Search, Position, RefreshLeft, LocationInformation } from '@element-plus/icons-vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import axios from 'axios'
import { traceApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  name: '',
  category: '水果',
  batchNo: '',
  origin: '',
  destination: '',
  originCoords: null,
  destCoords: null,
  routeMode: 'auto',
  plannedRoutePoints: [],
  iotMode: 'manual',
  temp: '25.2',
  humidity: '60',
  ph: '6.8',
  notes: ''
})

const submitLoading = ref(false)
const iotLoading = ref(false)
const mapLoading = ref(false)
const mapDialogVisible = ref(false)
const mapMode = ref('origin')
const mapQuery = ref('')
const tempAddress = ref('')
const tempCoords = ref(null)
const txHash = ref('')

const mapContainer = ref(null)
let mapInstance = null
let markers = []
let routePolyline = null

const completeness = computed(() => {
  let score = 0
  if (form.name) score += 20
  if (form.batchNo) score += 20
  if (form.origin) score += 20
  if (form.destination) score += 20
  if (form.plannedRoutePoints.length) score += 20
  return score
})

const isPhAbnormal = computed(() => form.ph && (parseFloat(form.ph) > 8.5 || parseFloat(form.ph) < 4.5))

const mapTitle = computed(() => mapMode.value === 'route' ? '物流数字路径规划中心' : '地理位置反查定位')

const generateBatchNo = () => {
  form.batchNo = 'BATCH-' + Date.now()
}

const simulateIoT = () => {
  iotLoading.value = true
  setTimeout(() => {
    form.temp = (Math.random() * 5 + 22).toFixed(1)
    form.humidity = Math.floor(Math.random() * 20 + 50)
    form.ph = (Math.random() * 2 + 5.5).toFixed(1)
    iotLoading.value = false
    ElMessage.success('传感器数据采集成功')
  }, 1000)
}

const handleRouteModeChange = () => {
  form.plannedRoutePoints = []
  if (routePolyline && mapInstance) mapInstance.removeLayer(routePolyline)
}

const openMapDialog = (mode) => {
  mapMode.value = mode
  mapDialogVisible.value = true
  tempAddress.value = ''
  tempCoords.value = null
}

const initMap = () => {
  nextTick(() => {
    if (!mapInstance && mapContainer.value) {
      mapInstance = L.map(mapContainer.value).setView([34.34, 108.93], 5)
      L.tileLayer('http://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}').addTo(mapInstance)
      mapInstance.on('click', handleMapClick)
    } else {
      mapInstance.invalidateSize()
    }
    renderMapLayers()
  })
}

const renderMapLayers = () => {
  if (!mapInstance) return
  clearMapLayers()
  if (form.originCoords) {
    L.marker(form.originCoords, {
      icon: L.icon({ iconUrl: 'https://cdn-icons-png.flaticon.com/512/149/149060.png', iconSize: [30, 30] })
    }).addTo(mapInstance)
  }
  if (form.destCoords) {
    L.marker(form.destCoords).addTo(mapInstance)
  }

  if (form.plannedRoutePoints.length > 0) {
    routePolyline = L.polyline(form.plannedRoutePoints, { color: '#409EFF', weight: 6, opacity: 0.8 }).addTo(mapInstance)
    mapInstance.fitBounds(routePolyline.getBounds())
    if (form.routeMode === 'custom') {
      form.plannedRoutePoints.forEach(p => L.circleMarker(p, { radius: 4, color: 'red' }).addTo(mapInstance))
    }
  }
}

const handleMapClick = async (e) => {
  const { lat, lng } = e.latlng
  if (mapMode.value === 'route') {
    if (form.routeMode === 'custom') {
      form.plannedRoutePoints.push([lat, lng])
      renderMapLayers()
    } else {
      ElMessage.info("AI模式下请直接点击上方'规划'按钮")
    }
  } else {
    markers.forEach(m => mapInstance.removeLayer(m))
    const m = L.marker([lat, lng]).addTo(mapInstance)
    markers = [m]
    tempCoords.value = [lat, lng]

    try {
      const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}&accept-language=zh-CN`)
      const data = await res.json()
      tempAddress.value = data.display_name
    } catch (err) {
      tempAddress.value = `${lat.toFixed(5)}, ${lng.toFixed(5)}`
    }
  }
}

const autoCalculateRoute = async () => {
  if (!form.originCoords || !form.destCoords) {
    return ElMessage.warning("请先选定起、终点位置")
  }
  mapLoading.value = true
  try {
    const res = await axios.get(`https://router.project-osrm.org/route/v1/driving/${form.originCoords[1]},${form.originCoords[0]};${form.destCoords[1]},${form.destCoords[0]}?overview=full&geometries=geojson`)
    if (res.data.routes && res.data.routes.length > 0) {
      const coords = res.data.routes[0].geometry.coordinates
      form.plannedRoutePoints = coords.map(c => [c[1], c[0]])
      renderMapLayers()
      ElMessage.success("AI 已自动拟合最优公路运输路线")
    }
  } catch (e) {
    ElMessage.error("导航规划引擎异常，请检查网络")
  } finally {
    mapLoading.value = false
  }
}

const confirmMapAction = () => {
  if (mapMode.value === 'origin') {
    form.origin = tempAddress.value
    form.originCoords = tempCoords.value
  } else if (mapMode.value === 'destination') {
    form.destination = tempAddress.value
    form.destCoords = tempCoords.value
  }
  mapDialogVisible.value = false
}

const handleMapSearch = async () => {
  if (!mapQuery.value) return
  mapLoading.value = true
  try {
    const res = await fetch(`https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(mapQuery.value)}&limit=1&accept-language=zh-CN`)
    const data = await res.json()
    if (data.length > 0) {
      const pos = [parseFloat(data[0].lat), parseFloat(data[0].lon)]
      mapInstance.setView(pos, 12)
      handleMapClick({ latlng: { lat: pos[0], lng: pos[1] } })
    }
  } finally {
    mapLoading.value = false
  }
}

const clearMapLayers = () => {
  if (!mapInstance) return
  mapInstance.eachLayer(l => {
    if (l instanceof L.Marker || l instanceof L.Polyline || l instanceof L.CircleMarker) mapInstance.removeLayer(l)
  })
}

const clearCustomPath = () => {
  form.plannedRoutePoints = []
  renderMapLayers()
}

const loadTemplate = () => {
  form.name = "新疆若羌特级大枣"
  form.category = "水果"
  form.origin = "新疆若羌县生产基地"
  form.originCoords = [38.92, 88.16]
  form.destination = "北京新发地农产品分拨中心"
  form.destCoords = [39.81, 116.34]
  form.ph = "7.2"
  generateBatchNo()
  ElMessage.success('模板数据已加载')
}

const getQrCodeUrl = () => {
  const data = JSON.stringify({ batch: form.batchNo, name: form.name, route: form.plannedRoutePoints.length > 0 })
  return `https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=${encodeURIComponent(data)}`
}

const submit = async () => {
  if (!form.name || !form.origin || !form.plannedRoutePoints.length) {
    return ElMessage.warning('信息不完整：必须包含基础信息与路径规划')
  }
  submitLoading.value = true
  try {
    const payload = {
      name: form.name,
      category: form.category,
      origin: form.origin,
      destination: form.destination,
      operator: userStore.fullName,
      routePoints: JSON.stringify(form.plannedRoutePoints)
    }
    const res = await traceApi.createProduct(payload)
    txHash.value = res.data.txId
    ElNotification({ title: '上链存证成功', message: '档案与路径已持久化至分布式账本', type: 'success' })
    setTimeout(() => router.push('/product'), 1500)
  } catch (e) {
    ElMessage.error('数据库保存异常')
  } finally {
    submitLoading.value = false
  }
}
</script>

<style scoped>
.box-card {
  margin-bottom: 20px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  box-shadow: 0 4px 12px rgba(0,0,0,0.03);
  background: #fff;
  padding: 24px;
  position: relative;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
  padding-bottom: 15px;
}

.header-title {
  font-size: 16px;
  font-weight: bold;
  border-left: 4px solid #409EFF;
  padding-left: 12px;
}

.iot-input-group {
  background: #f8fcfb;
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed #7bcba5;
  margin: 20px 0;
  transition: 0.3s;
}

.iot-warning {
  border-color: #f56c6c !important;
  background: #fffbfa !important;
}

.preview-sticky {
  position: sticky;
  top: 0;
}

.qr-section {
  text-align: center;
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
  border: 1px solid #eee;
  margin-bottom: 20px;
}

.qr-img {
  width: 160px;
  height: 160px;
  border: 4px solid #fff;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.tx-hash-box {
  background: #333;
  color: #00ff00;
  padding: 12px;
  border-radius: 6px;
  font-family: monospace;
  font-size: 11px;
  word-break: break-all;
  margin-top: 15px;
  border-left: 4px solid #67c23a;
}

.map-control-hint {
  position: absolute;
  top: 80px;
  left: 20px;
  z-index: 1000;
  background: white;
  padding: 10px;
  border-radius: 4px;
  box-shadow: 0 2px 6px rgba(0,0,0,0.2);
  font-size: 12px;
}
</style>
