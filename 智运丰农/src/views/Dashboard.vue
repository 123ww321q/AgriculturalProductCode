<template>
  <div class="dashboard-container">
    <!-- 顶部统计卡片 -->
    <el-row :gutter="24">
      <el-col :span="6">
        <div class="stat-item" @click="$router.push('/product')">
          <div class="stat-icon text-blue">
            <el-icon><Box /></el-icon>
          </div>
          <div>
            <div class="stat-label">产品总数</div>
            <h3 class="stat-value">{{ stats.total }}</h3>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-item" @click="$router.push('/quality')">
          <div class="stat-icon text-green">
            <el-icon><Checked /></el-icon>
          </div>
          <div>
            <div class="stat-label">合格率</div>
            <h3 class="stat-value">{{ stats.passRate }}%</h3>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-item" @click="$router.push('/logistics')">
          <div class="stat-icon text-orange">
            <el-icon><Van /></el-icon>
          </div>
          <div>
            <div class="stat-label">流转中</div>
            <h3 class="stat-value">{{ stats.transporting }}</h3>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-item" @click="$router.push('/warning')">
          <div class="stat-icon text-red">
            <el-icon><Bell /></el-icon>
          </div>
          <div>
            <div class="stat-label">待处理异常</div>
            <h3 class="stat-value">{{ stats.warningCount }}</h3>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 - 并排显示 -->
    <el-row :gutter="24" class="charts-row">
      <el-col :span="14">
        <div class="page-card" style="height: 550px">
          <div class="card-title">
            <span>🌏 货物区域分布</span>
            <div class="card-actions">
              <el-input 
                v-model="mapSearchKeyword" 
                placeholder="输入省份/城市定位" 
                size="small" 
                style="width: 150px"
                @keyup.enter="searchMap"
              />
              <el-button size="small" :icon="Search" circle @click="searchMap" />
            </div>
          </div>
          <div ref="mapChart" style="width: 100%; height: 460px"></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="page-card" style="height: 550px">
          <div class="card-title">📊 状态占比分析</div>
          <div ref="pieChart" style="width: 100%; height: 460px"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <div class="page-card">
      <div class="card-title">📦 最新更新物品监控</div>
      <el-table 
        :data="pagedTableData" 
        border 
        stripe 
        style="width: 100%"
        v-loading="loading"
      >
        <el-table-column prop="name" label="名称" width="180" />
        <el-table-column prop="currentLocation" label="当前位置" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">{{ formatAction(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="扫码同步" width="120" align="center">
          <template #default="{ row }">
            <el-popover placement="right" :width="200" trigger="hover">
              <template #reference>
                <svg class="qr-icon-svg" viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
                  <path fill="currentColor" d="M160 160v256h256V160H160zm192 192H224V224h128v128zM160 608v256h256V608H160zm192 192H224V672h128v128zM608 160v256h256V160H608zm192 192H672V224h128v128zM608 608h64v64h-64v-64zm64 64h64v64h-64v-64zm64 64h64v64h-64v-64zm64-128h64v64h-64v-64zm0 128h64v64h-64v-64zm64-64h64v64h-64v-64zm-192 64h64v64h-64v-64z"/>
                </svg>
              </template>
              <div style="text-align: center;">
                <img :src="'https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=' + encodeURIComponent(getTraceQrData(row))" style="width: 150px; height: 150px;">
                <p style="font-size: 12px; margin: 5px 0; color: #909399;">扫码同步全链路数据</p>
              </div>
            </el-popover>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间">
          <template #default="{ row }">{{ formatTime(row.updateTime) }}</template>
        </el-table-column>
        <el-table-column label="操作/跳转" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" icon="View" link @click="goToTrace(row.id)">全链档案</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="tableData.length"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 区域详情弹窗 -->
    <el-dialog v-model="filterDialogVisible" :title="filterTitle" width="80%">
      <div class="modal-filter">
        <el-form :inline="true" :model="modalQuery" size="small">
          <el-form-item label="分类">
            <el-select v-model="modalQuery.category" placeholder="全部" clearable style="width: 120px">
              <el-option label="水果" value="水果" />
              <el-option label="蔬菜" value="蔬菜" />
            </el-select>
          </el-form-item>
          <el-form-item label="关键词">
            <el-input v-model="modalQuery.keyword" placeholder="名称/ID" clearable />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleModalFilter">查询</el-button>
          </el-form-item>
        </el-form>
      </div>
      <el-table :data="modalFilteredData" border stripe height="450">
        <el-table-column prop="name" label="名称" width="150" />
        <el-table-column prop="currentLocation" label="具体位置" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">{{ formatAction(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="二维码" width="100" align="center">
          <template #default="{ row }">
            <el-popover placement="right" :width="180" trigger="hover">
              <template #reference>
                <img :src="'https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=' + encodeURIComponent(getTraceQrData(row))" class="qr-thumb">
              </template>
              <div style="text-align: center;">
                <img :src="'https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=' + encodeURIComponent(getTraceQrData(row))" style="width: 150px; height: 150px;">
                <p style="font-size: 12px; margin: 5px 0; color: #909399;">扫码查看全量信息</p>
              </div>
            </el-popover>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="goToTrace(row.id)">溯源详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Box, Checked, Van, Bell } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { traceApi } from '@/api'

const router = useRouter()

const loading = ref(false)
const tableData = ref([])
const stats = reactive({ total: 0, transporting: 0, passRate: '100', warningCount: 0 })
const currentPage = ref(1)
const pageSize = ref(10)
const filterDialogVisible = ref(false)
const filterTitle = ref('')
const currentProvince = ref('')
const modalQuery = reactive({ category: '', keyword: '' })
const mapSearchKeyword = ref('')
const mapChart = ref(null)
const pieChart = ref(null)
let mapChartInstance = null
let pieChartInstance = null

// 省份名称映射 - 处理不同数据源的省份名称差异
const provinceNameMap = {
  '北京': '北京市',
  '天津': '天津市',
  '上海': '上海市',
  '重庆': '重庆市',
  '河北': '河北省',
  '山西': '山西省',
  '辽宁': '辽宁省',
  '吉林': '吉林省',
  '黑龙江': '黑龙江省',
  '江苏': '江苏省',
  '浙江': '浙江省',
  '安徽': '安徽省',
  '福建': '福建省',
  '江西': '江西省',
  '山东': '山东省',
  '河南': '河南省',
  '湖北': '湖北省',
  '湖南': '湖南省',
  '广东': '广东省',
  '海南': '海南省',
  '四川': '四川省',
  '贵州': '贵州省',
  '云南': '云南省',
  '陕西': '陕西省',
  '甘肃': '甘肃省',
  '青海': '青海省',
  '台湾': '台湾省',
  '内蒙古': '内蒙古自治区',
  '广西': '广西壮族自治区',
  '西藏': '西藏自治区',
  '宁夏': '宁夏回族自治区',
  '新疆': '新疆维吾尔自治区',
  '香港': '香港特别行政区',
  '澳门': '澳门特别行政区'
}

// 反向映射
const reverseProvinceMap = {}
Object.keys(provinceNameMap).forEach(key => {
  reverseProvinceMap[provinceNameMap[key]] = key
})

const allProvinces = Object.keys(provinceNameMap)

const actionMap = {
  'INITIAL_ENTRY': '初始录入',
  'PLANTED': '种植中',
  'TRANSPORT_START': '运输中',
  'TRANSPORT_ARRIVE': '中转中',
  'PROCESSING': '加工中',
  'ON_SALE': '在售'
}

const formatAction = (v) => actionMap[v] || v

const getStatusType = (s) => {
  if (s === 'ON_SALE') return 'success'
  if (s && s.includes('TRANSPORT')) return 'warning'
  return 'primary'
}

const formatTime = (t) => t ? t.replace('T', ' ').substring(0, 16) : ''

const pagedTableData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return tableData.value.slice(start, end)
})

const handleSizeChange = (val) => {
  pageSize.value = val
  currentPage.value = 1
}

const handleCurrentChange = (val) => {
  currentPage.value = val
}

const getProvince = (l) => {
  if (!l) return null
  for (let p of allProvinces) {
    if (l.includes(p)) return p
  }
  return null
}

const getAuditTrail = (item) => {
  const trail = []
  const cDate = item.createTime ? item.createTime.substring(0, 10) : '2025-12-19'
  const operator = item.creator || '系统管理员'
  trail.push({ action: '源头生产录入', time: cDate + ' 09:15', operator: operator, location: item.origin, result: '审核通过' })
  if (item.status !== 'INITIAL_ENTRY') {
    trail.push({ action: '品质安全检测', time: cDate + ' 15:30', operator: '质检员', location: '质检实验室', result: '合格' })
  }
  if (item.status && (item.status.includes('TRANSPORT') || item.status === 'ON_SALE')) {
    trail.push({ action: '物流流转同步', time: cDate + ' 22:00', operator: '物流组', location: item.origin + '枢纽', result: '已发车' })
  }
  if (item.status === 'ON_SALE') {
    trail.push({ action: '终端上架验收', time: '2025-12-20 08:30', operator: '网点管理员', location: item.currentLocation || '在售点', result: '上架中' })
  }
  return trail
}

const getTraceQrData = (i) => {
  const trail = getAuditTrail(i)
  const trailText = trail.map(step => `[${step.action}] ${step.result}`).join('\n')
  return `【实时溯源电子凭证】\n产品：${i.name}\n批次：${i.id}\n起点：${i.origin}\n终点：${i.destination || '规划中'}\n状态：${formatAction(i.status)}\n\n--- 审计链 ---\n${trailText}`
}

const goToTrace = (id) => {
  localStorage.setItem('traceId', id)
  router.push('/trace')
}

const modalFilteredData = computed(() => {
  return tableData.value.filter(item => {
    const p = getProvince(item.currentLocation || item.origin)
    if (p !== currentProvince.value) return false
    if (modalQuery.category && item.category !== modalQuery.category) return false
    if (modalQuery.keyword && !item.name.includes(modalQuery.keyword) && !item.id.includes(modalQuery.keyword)) return false
    return true
  })
})

const handleModalFilter = () => {}

const searchMap = () => {
  const kw = mapSearchKeyword.value.trim()
  // 尝试匹配简称或完整名称
  let targetProv = allProvinces.find(p => kw.includes(p) || kw.includes(provinceNameMap[p]))
  if (targetProv) {
    currentProvince.value = targetProv
    filterTitle.value = `区域详情：${targetProv}`
    filterDialogVisible.value = true
  } else {
    ElMessage.warning('未找到该区域数据')
  }
}

// 加载中国地图数据 - 使用阿里云DataV标准地图
const loadChinaMap = () => {
  return new Promise((resolve) => {
    if (echarts.getMap('china')) {
      resolve(true)
      return
    }
    
    // 从阿里云DataV加载标准中国地图数据
    fetch('https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json')
      .then(res => res.json())
      .then(chinaJson => {
        echarts.registerMap('china', chinaJson)
        console.log('China map loaded from Aliyun DataV')
        resolve(true)
      })
      .catch(err => {
        console.error('Failed to load china map from Aliyun:', err)
        // 尝试备用CDN
        fetch('https://fastly.jsdelivr.net/npm/echarts/map/json/china.json')
          .then(res => res.json())
          .then(chinaJson => {
            echarts.registerMap('china', chinaJson)
            console.log('China map loaded from jsdelivr')
            resolve(true)
          })
          .catch(err2 => {
            console.error('Failed to load china map from backup:', err2)
            resolve(false)
          })
      })
  })
}

const initCharts = async () => {
  // 加载地图数据
  const mapLoaded = await loadChinaMap()
  if (!mapLoaded) return

  // 准备地图数据 - 为所有省份设置数据，没有货物的显示0
  const provCount = {}
  // 初始化所有省份为0（使用完整名称）
  Object.values(provinceNameMap).forEach(p => provCount[p] = 0)
  
  // 统计有货物的省份
  console.log('tableData:', tableData.value)
  tableData.value.forEach(item => {
    const location = item.currentLocation || item.origin
    const shortName = getProvince(location)
    const fullName = shortName ? provinceNameMap[shortName] : null
    console.log(`Item: ${item.name}, location: ${location}, shortProvince: ${shortName}, fullProvince: ${fullName}`)
    if (fullName) provCount[fullName] = (provCount[fullName] || 0) + 1
  })
  console.log('provCount:', provCount)
  
  // 转换为ECharts需要的格式
  const mapData = Object.keys(provCount).map(k => ({ name: k, value: provCount[k] }))
  console.log('mapData:', mapData)

  // 计算最大值用于动态设置visualMap范围
  const maxCount = Math.max(...Object.values(provCount))
  const visualMax = maxCount > 0 ? maxCount : 1

  // 初始化地图
  if (mapChart.value) {
    if (mapChartInstance) mapChartInstance.dispose()
    mapChartInstance = echarts.init(mapChart.value)
    
    mapChartInstance.setOption({
      tooltip: { 
        trigger: 'item', 
        formatter: (params) => {
          return `${params.name}<br/>农产品数量: ${params.value || 0} 件`
        }
      },
      visualMap: { 
        min: 0, 
        max: visualMax, 
        left: 'left', 
        top: 'bottom', 
        text: ['高', '低'], 
        calculable: true,
        show: true,
        inRange: { 
          color: ['#e6f7ff', '#bae7ff', '#69c0ff', '#1890ff', '#096dd9', '#0050b3'] 
        }
      },
      series: [{ 
        type: 'map', 
        map: 'china', 
        zoom: 1.2,
        roam: true,
        scaleLimit: { min: 0.8, max: 3 },
        data: mapData, 
        label: { 
          show: true, 
          color: '#333', 
          fontSize: 10,
          fontWeight: 500
        }, 
        itemStyle: { 
          borderColor: '#bfbfbf', 
          borderWidth: 1,
          areaColor: '#e6f7ff'
        }, 
        emphasis: { 
          label: { 
            show: true, 
            color: '#fff',
            fontSize: 12,
            fontWeight: 'bold'
          }, 
          itemStyle: { 
            areaColor: '#1890ff', 
            shadowBlur: 15,
            shadowColor: 'rgba(24, 144, 255, 0.5)'
          } 
        }
      }]
    })

    mapChartInstance.off('click')
    mapChartInstance.on('click', (p) => {
      // 将完整省份名称转换为简称
      const shortName = reverseProvinceMap[p.name] || p.name
      currentProvince.value = shortName
      filterTitle.value = `区域详情：${shortName}`
      filterDialogVisible.value = true
    })
  }

  // 准备饼图数据
  const statusCount = {}
  tableData.value.forEach(item => {
    const s = formatAction(item.status)
    statusCount[s] = (statusCount[s] || 0) + 1
  })
  const pieData = Object.keys(statusCount).map(k => ({ value: statusCount[k], name: k }))

  // 初始化饼图
  if (pieChart.value) {
    if (pieChartInstance) pieChartInstance.dispose()
    pieChartInstance = echarts.init(pieChart.value)
    
    pieChartInstance.setOption({
      color: ['#1890ff', '#52c41a', '#fa8c16', '#f5222d'],
      tooltip: { 
        trigger: 'item' 
      },
      legend: { 
        bottom: '0%', 
        icon: 'circle' 
      },
      series: [{
        type: 'pie',
        radius: ['35%', '55%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        label: { 
          show: true, 
          position: 'outside', 
          formatter: '{b}: {c}件\n({d}%)' 
        },
        labelLine: { 
          show: true 
        },
        data: pieData
      }]
    })
  }
}

const fetchAllData = async () => {
  loading.value = true
  try {
    const resP = await traceApi.getProducts()
    console.log('API Response:', resP)
    console.log('Response data:', resP.data)
    // 检查数据结构
    if (resP.data && resP.data.length > 0) {
      console.log('First item:', resP.data[0])
      console.log('First item currentLocation:', resP.data[0].currentLocation)
      console.log('First item origin:', resP.data[0].origin)
    }
    tableData.value = resP.data
    const resW = await traceApi.getWarnings()
    stats.total = tableData.value.length
    stats.transporting = tableData.value.filter(i => i.status && i.status.includes('TRANSPORT')).length
    stats.warningCount = resW.data.filter(w => w.status === 'PENDING').length
    stats.passRate = stats.total > 0 ? (((stats.total - stats.warningCount) / stats.total) * 100).toFixed(1) : '100.0'
    nextTick(() => initCharts())
  } catch (e) {
    console.error('Fetch error:', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchAllData()
  window.addEventListener('resize', () => {
    mapChartInstance && mapChartInstance.resize()
    pieChartInstance && pieChartInstance.resize()
  })
})
</script>

<style scoped>
.dashboard-container {
  padding: 24px;
  background-color: #f0f2f5;
  min-height: calc(100vh - 64px);
}

/* 统计卡片 */
.stat-item {
  display: flex;
  align-items: center;
  padding: 20px;
  background: #fff;
  border-radius: 4px;
  border: 1px solid #ebeef5;
  transition: all 0.3s;
  cursor: pointer;
}

.stat-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
  border-color: #b3d8ff;
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  font-size: 28px;
}

.text-blue { color: #1890ff; background: #e6f7ff; }
.text-green { color: #52c41a; background: #f6ffed; }
.text-orange { color: #fa8c16; background: #fff7e6; }
.text-red { color: #f5222d; background: #fff1f0; }

.stat-label {
  color: #909399;
  font-size: 12px;
}

.stat-value {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

/* 图表区域 */
.charts-row {
  margin-top: 24px;
}

.page-card {
  background: #fff;
  padding: 24px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 20px;
  border-left: 4px solid #409EFF;
  padding-left: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-actions {
  display: flex;
  gap: 10px;
}

/* 二维码图标 */
.qr-icon-svg {
  vertical-align: middle;
  width: 22px;
  height: 22px;
  cursor: pointer;
  color: #409EFF;
}

.qr-thumb {
  width: 40px;
  height: 40px;
  cursor: pointer;
  border: 1px solid #eee;
  padding: 2px;
}

/* 分页 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* 弹窗筛选 */
.modal-filter {
  background: #f8f9fa;
  padding: 15px;
  border-radius: 4px;
  margin-bottom: 15px;
}
</style>
