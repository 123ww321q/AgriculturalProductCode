<template>
  <div>
    <div class="filter-header">
      <el-date-picker
        v-model="timeRange"
        type="monthrange"
        range-separator="至"
        start-placeholder="开始月份"
        end-placeholder="结束月份"
        size="default"
        style="width: 260px;"
        format="YYYY-MM"
        value-format="YYYY-MM">
      </el-date-picker>

      <el-select v-model="filterCategory" placeholder="品类筛选" size="default" style="width: 130px;" clearable>
        <el-option label="水果" value="水果"></el-option>
        <el-option label="蔬菜" value="蔬菜"></el-option>
        <el-option label="肉禽" value="肉禽"></el-option>
      </el-select>
      <el-button type="primary" :icon="Search" @click="refreshData">刷新看板</el-button>

      <div style="margin-left: auto; display: flex; gap: 8px;">
        <el-button type="success" plain :icon="Download" @click="exportReport">导出分析报告</el-button>
        <el-button type="primary" plain :icon="Document" @click="exportExcel">导出明细表</el-button>
      </div>
    </div>

    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="6">
        <el-card class="kpi-card" shadow="never">
          <div class="kpi-label">溯源总数 <el-icon color="#409EFF"><Box /></el-icon></div>
          <div class="kpi-value">{{ kpis.totalCount }}</div>
          <div class="kpi-footer">累计编码 <span style="color:#67C23A">+15% ↑</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="kpi-card" shadow="never">
          <div class="kpi-label">合格率 <el-icon color="#67C23A"><Checked /></el-icon></div>
          <div class="kpi-value" style="color:#67C23A">{{ kpis.passRate }}%</div>
          <div class="kpi-footer">实时动态监测中</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="kpi-card" shadow="never">
          <div class="kpi-label">异常预警 <el-icon color="#F56C6C"><Bell /></el-icon></div>
          <div class="kpi-value" style="color:#F56C6C">{{ kpis.warningCount }}</div>
          <div class="kpi-footer">待人工处理项</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="kpi-card" shadow="never">
          <div class="kpi-label">平均物流耗时 <el-icon color="#E6A23C"><Timer /></el-icon></div>
          <div class="kpi-value">24.5h</div>
          <div class="kpi-footer">生产至终端上架</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="14">
        <div class="chart-card">
          <div class="card-title">📈 月度录入趋势与预测 (实时)</div>
          <div ref="trendChart" style="width:100%; height:340px;"></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="chart-card">
          <div class="card-title">🍰 产品品类产出比分析</div>
          <div ref="catChart" style="width:100%; height:340px;"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="10">
        <div class="chart-card">
          <div class="card-title">⚠️ 质量风险雷达分析图</div>
          <div ref="riskChart" style="width:100%; height:340px;"></div>
        </div>
      </el-col>
      <el-col :span="14">
        <div class="chart-card">
          <div class="card-title">
            🚨 实时异常预警动态实时监控
            <el-button link type="danger" @click="$router.push('/warning')">处理中心</el-button>
          </div>
          <el-table :data="recentWarnings" stripe size="small" style="width: 100%;" height="320">
            <el-table-column prop="type" label="类别" width="100">
              <template #default="{ row }">
                <el-tag type="danger" size="small" effect="dark">{{ row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="预警描述" show-overflow-tooltip></el-table-column>
            <el-table-column prop="createTime" label="发生时间" width="150">
              <template #default="{ row }">
                {{ row.createTime ? row.createTime.substring(5,16).replace('T',' ') : '' }}
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Download, Document, Box, Checked, Bell, Timer } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import * as XLSX from 'xlsx'
import { traceApi } from '@/api'

const router = useRouter()

const timeRange = ref([])
const filterCategory = ref('')
const kpis = reactive({ totalCount: 0, passRate: 98.2, warningCount: 0 })
const recentWarnings = ref([])
const productsList = ref([])

const trendChart = ref(null)
const catChart = ref(null)
const riskChart = ref(null)

const refreshData = async () => {
  try {
    const [resP, resW] = await Promise.all([
      traceApi.getProducts(),
      traceApi.getWarnings()
    ])

    productsList.value = resP.data
    kpis.totalCount = productsList.value.length
    kpis.warningCount = resW.data.filter(w => w.status === 'PENDING').length
    kpis.passRate = kpis.totalCount > 0 ? ((kpis.totalCount - kpis.warningCount) / kpis.totalCount * 100).toFixed(1) : 100

    recentWarnings.value = resW.data.slice(0, 8)

    nextTick(() => initCharts(productsList.value))
    ElMessage.success('报表数据已同步最新')
  } catch (e) {
    ElMessage.error('获取后端实时数据失败，请检查服务')
  }
}

const initCharts = (data) => {
  if (trendChart.value) {
    const trend = echarts.init(trendChart.value)
    trend.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: ['9月', '10月', '11月', '12月'] },
      yAxis: { type: 'value' },
      series: [
        { name: '实际数量', type: 'bar', data: [15, 22, 18, data.length], itemStyle: { color: '#409EFF', borderRadius: [5,5,0,0] } },
        { name: '预测走向', type: 'line', smooth: true, data: [12, 20, 25, 35], lineStyle: { type: 'dashed', color: '#67C23A' } }
      ]
    })
  }

  if (catChart.value) {
    const cat = echarts.init(catChart.value)
    cat.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: '0', icon: 'circle' },
      series: [{
        type: 'pie', radius: ['45%', '70%'],
        itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
        data: [
          { value: data.filter(i => i.category === '水果').length || 1, name: '水果' },
          { value: data.filter(i => i.category === '蔬菜').length || 1, name: '蔬菜' },
          { value: data.filter(i => i.category === '肉禽').length || 1, name: '肉禽' }
        ]
      }]
    })
  }

  if (riskChart.value) {
    const risk = echarts.init(riskChart.value)
    risk.setOption({
      color: ['#F56C6C', '#E6A23C', '#409EFF', '#67C23A', '#909399'],
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie', radius: [20, 110], roseType: 'area',
        itemStyle: { borderRadius: 8 },
        data: [
          { value: 40, name: '农残指标' },
          { value: 25, name: '温控异常' },
          { value: 15, name: '包装损毁' },
          { value: 10, name: '证件过期' },
          { value: 10, name: '其他' }
        ]
      }]
    })
  }

  window.addEventListener('resize', () => {
    if (trendChart.value) echarts.init(trendChart.value).resize()
    if (catChart.value) echarts.init(catChart.value).resize()
    if (riskChart.value) echarts.init(riskChart.value).resize()
  })
}

const exportExcel = () => {
  const ws = XLSX.utils.json_to_sheet(productsList.value)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, "数据明细")
  XLSX.writeFile(wb, `全站溯源报表_${new Date().getTime()}.xlsx`)
}

const exportReport = () => {
  let txt = `溯源系统智能分析简报\n日期: ${new Date().toLocaleString()}\n`
  txt += `---------------------------\n`
  txt += `溯源总计: ${kpis.totalCount} 件\n当前合格率: ${kpis.passRate}%\n待处理异常: ${kpis.warningCount} 条\n结论: 运营状态${kpis.warningCount > 5 ? '【波动】' : '【稳健】'}`
  const blob = new Blob([txt], { type: 'text/plain' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '质量简报.txt'
  a.click()
}

onMounted(refreshData)
</script>

<style scoped>
.filter-header {
  background: #fff;
  padding: 12px 24px;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  gap: 12px;
  margin: -24px -24px 24px -24px;
}

.kpi-card {
  border-radius: 8px;
  border: none;
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
  background: #fff;
  height: 120px;
  overflow: hidden !important;
}

.kpi-card :deep(.el-card__body) {
  padding: 15px 20px !important;
  height: 100%;
  box-sizing: border-box;
  overflow: hidden !important;
}

.kpi-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.kpi-value {
  font-size: 28px;
  font-weight: bold;
  color: #2c3e50;
  line-height: 1.2;
}

.kpi-footer {
  font-size: 12px;
  margin-top: 8px;
  color: #999;
}

.chart-card {
  background: #fff;
  border-radius: 10px;
  padding: 20px;
  border: 1px solid #ebeef5;
  margin-bottom: 20px;
  height: 420px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.02);
}
</style>
