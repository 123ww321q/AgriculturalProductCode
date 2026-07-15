<template>
  <div>
    <div style="margin-bottom: 20px; display: flex; justify-content: flex-end; gap: 10px;">
      <el-button type="success" :icon="Download" @click="downloadTemplate">下载Excel模板</el-button>
      <el-upload :action="uploadUrl" :show-file-list="false" :on-success="onImportSuccess">
        <el-button type="primary" :icon="Upload">批量导入质检报告</el-button>
      </el-upload>
    </div>

    <div class="page-card" style="position: relative;">
      <div class="stamp" :class="[form.checkResult === 'PASS' ? 'pass' : 'fail', { active: submitted }]">
        {{ form.checkResult === 'PASS' ? '检测合格' : '不合格' }}
      </div>

      <h3 style="margin:0 0 25px 0;"><el-icon><Edit /></el-icon> 质检档案存证录入</h3>

      <el-form :model="form" label-width="100px">
        <el-row :gutter="40">
          <el-col :span="12">
            <div class="form-section-title">📍 采样抽样信息</div>
            <el-form-item label="溯源 ID">
              <el-input v-model="form.productId" placeholder="请输入或扫描批次UUID"></el-input>
            </el-form-item>
            <el-form-item label="采样位置">
              <el-input v-model="form.samplingLocation" placeholder="如：3号成品库"></el-input>
            </el-form-item>
            <el-form-item label="执行标准">
              <el-select v-model="form.standard" style="width:100%">
                <el-option label="GB/T 5009.218 (农残监测)" value="GB/T 5009.218"></el-option>
                <el-option label="NY/T 761 (蔬菜重金属)" value="NY/T 761"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <div class="form-section-title">🧪 实验检测结论</div>
            <el-form-item label="检测项目">
              <el-input v-model="form.checkItem" placeholder="例如：铅含量检测"></el-input>
            </el-form-item>
            <el-form-item label="实测数值">
              <el-input v-model="form.resultValue">
                <template #append>mg/kg</template>
              </el-input>
            </el-form-item>
            <el-form-item label="判定结论">
              <el-radio-group v-model="form.checkResult">
                <el-radio label="PASS" border>合格</el-radio>
                <el-radio label="FAIL" border>不合格</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-section-title">🖇️ 检测证据关联 (图片/文档)</div>
        <el-row :gutter="40">
          <el-col :span="12">
            <el-upload drag :action="uploadUrl" :on-success="onUploadSuccess" :limit="1">
              <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
              <div class="el-upload__text">拖拽或 <em>点击上传检测报告原件</em></div>
            </el-upload>
          </el-col>
          <el-col :span="12">
            <el-form-item label="检测机构"><el-input v-model="form.orgName"></el-input></el-form-item>
            <el-form-item label="操作员"><el-input v-model="form.inspector" disabled></el-input></el-form-item>
          </el-col>
        </el-row>

        <div style="text-align: center; margin-top: 20px;">
          <el-button type="primary" size="large" @click="submit" style="width: 250px;" :loading="loading">提交档案并存证上链</el-button>
        </div>
      </el-form>
    </div>

    <div class="page-card">
      <div style="display:flex; justify-content: space-between; align-items: center; margin-bottom: 20px;">
        <h3 style="margin:0;"><el-icon><List /></el-icon> 质检记录追溯列表</h3>
        <el-radio-group v-model="filterStatus" size="small" @change="fetchHistory">
          <el-radio-button label="ALL">全部记录</el-radio-button>
          <el-radio-button label="PENDING">待审核</el-radio-button>
          <el-radio-button label="APPROVED">已生效</el-radio-button>
        </el-radio-group>
      </div>

      <el-table :data="historyList" border stripe style="width: 100%">
        <el-table-column prop="productId" label="产品ID" width="130" show-overflow-tooltip></el-table-column>
        <el-table-column prop="checkItem" label="检测项"></el-table-column>
        <el-table-column label="判定" width="90">
          <template #default="{ row }">
            <el-tag :type="row.checkResult === 'PASS' ? 'success' : 'danger'">
              {{ row.checkResult === 'PASS' ? '合格' : '不合格' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="流程状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status==='PENDING'?'warning':'info'" effect="plain">
              {{ row.status==='PENDING'?'待审核':'已生效' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkTime" label="录入时间" width="180">
          <template #default="{ row }">{{ row.checkTime ? row.checkTime.replace('T', ' ').substring(0,19) : '' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status==='PENDING'" type="primary" link @click="audit(row)">审核</el-button>
            <el-button
              :type="row.attachment ? 'primary' : 'info'"
              link
              @click="viewFile(row.attachment)"
            >
              {{ row.attachment ? '查看报告' : '无附件' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, Upload, Edit, List, UploadFilled } from '@element-plus/icons-vue'
import { traceApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const loading = ref(false)
const submitted = ref(false)
const filterStatus = ref('ALL')
const historyList = ref([])

const uploadUrl = '/api/v1/trace/quality/upload-attachment'

const form = reactive({
  productId: '',
  checkItem: '',
  checkResult: 'PASS',
  resultValue: '',
  standard: 'GB/T 5009.218',
  samplingLocation: '',
  attachment: '',
  orgName: '内部实验室',
  inspector: userStore.fullName
})

const fetchHistory = async () => {
  try {
    const res = await traceApi.getQualityList(filterStatus.value)
    historyList.value = res.data
  } catch (e) {
    console.error("获取列表失败")
  }
}

const submit = async () => {
  if (!form.productId || !form.checkItem) return ElMessage.warning('请补充完整检测信息')
  loading.value = true
  try {
    await traceApi.addQuality(form.productId, form)
    submitted.value = true
    ElMessage.success('报告已存证上链，进入审核流')
    setTimeout(() => {
      submitted.value = false
      fetchHistory()
    }, 2000)
  } catch (e) {
    ElMessage.error('失败，请检查ID是否存在')
  } finally {
    loading.value = false
  }
}

const audit = (row) => {
  ElMessageBox.confirm('确认核实该质检数据并准予持久化至溯源链？', '审核确认', {
    distinguishCancelAndClose: true,
    confirmButtonText: '通过审核',
    cancelButtonText: '驳回'
  }).then(async () => {
    await traceApi.auditQuality(row.id, userStore.fullName, 'APPROVE')
    ElMessage.success('审核通过')
    fetchHistory()
  }).catch(async (action) => {
    if (action === 'cancel') {
      await traceApi.auditQuality(row.id, userStore.fullName, 'REJECT')
      ElMessage.warning('记录已驳回')
      fetchHistory()
    }
  })
}

const downloadTemplate = () => {
  window.open('/api/v1/trace/quality/template')
}

const onImportSuccess = () => {
  ElMessage.success('批量导入成功')
  fetchHistory()
}

const onUploadSuccess = (res) => {
  form.attachment = res.fileName
  ElMessage.success('附件同步成功')
}

const viewFile = (fileName) => {
  if (!fileName) {
    return ElMessage({ message: '该质检条目未上传附件证明', type: 'info' })
  }

  const fileUrl = '/uploads/quality/' + fileName
  const ext = fileName.split('.').pop().toLowerCase()

  if (['doc', 'docx', 'xlsx', 'xls'].includes(ext)) {
    const link = document.createElement('a')
    link.href = fileUrl
    link.download = fileName
    link.click()
    ElMessage.success('Office报告已自动启动下载')
  } else {
    window.open(fileUrl, '_blank')
  }
}

onMounted(fetchHistory)
</script>

<style scoped>
.form-section-title {
  font-size: 14px;
  font-weight: bold;
  color: #409EFF;
  margin: 20px 0 15px;
  border-left: 4px solid #409EFF;
  padding-left: 10px;
}

.stamp {
  position: absolute;
  top: 40px;
  right: 40px;
  width: 130px;
  height: 130px;
  border: 4px solid;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: bold;
  transform: rotate(-25deg);
  opacity: 0;
  transition: all 0.5s;
  z-index: 10;
  pointer-events: none;
}

.stamp.pass {
  color: #67C23A;
  border-color: #67C23A;
}

.stamp.fail {
  color: #F56C6C;
  border-color: #F56C6C;
}

.stamp.active {
  opacity: 0.8;
  transform: rotate(-25deg) scale(1.1);
}
</style>
