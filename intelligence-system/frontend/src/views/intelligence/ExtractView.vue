<template>
  <div class="extract-view">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>导入文档</span>
        </div>
      </template>

      <el-upload
        class="upload-area"
        drag
        :action="uploadUrl"
        :before-upload="handleBeforeUpload"
        :on-success="handleUploadSuccess"
        :on-error="handleUploadError"
        :show-file-list="true"
        accept=".docx,.txt,.pdf"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          拖拽文档到此处或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">支持 DOCX、TXT 和文本型 PDF，单个文件不超过100MB；扫描型 PDF 暂不支持</div>
        </template>
      </el-upload>

      <div v-if="loading" class="loading-container">
        <el-icon class="is-loading"><loading /></el-icon>
        <span>正在抽取情报，请稍候...</span>
      </div>

      <div v-if="extractResult" class="result-container">
        <el-divider>抽取结果</el-divider>

        <div v-if="extractResult.summary" class="extract-summary">
          <span>情报摘要</span>
          <strong>{{ extractResult.summary }}</strong>
        </div>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="文件名">{{ extractResult.sourceFile }}</el-descriptions-item>
          <el-descriptions-item label="记录ID">{{ extractResult.recordId }}</el-descriptions-item>
          <el-descriptions-item label="文件类型"><el-tag effect="plain">{{ extractResult.documentType }}</el-tag></el-descriptions-item>
          <el-descriptions-item label="分析状态"><el-tag :type="extractResult.parseStatus === 'COMPLETED' ? 'success' : 'warning'">{{ parseStatusLabel(extractResult.parseStatus) }}</el-tag></el-descriptions-item>
          <el-descriptions-item label="人员">
            <el-tag v-for="person in extractResult.persons" :key="person" size="small" style="margin-right: 5px">
              {{ person }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="时间">{{ extractResult.timeValue || '未识别' }}</el-descriptions-item>
          <el-descriptions-item label="地点" :span="2">{{ extractResult.location || '未识别' }}</el-descriptions-item>
          <el-descriptions-item label="事件" :span="2">{{ extractResult.event || '未识别' }}</el-descriptions-item>
        </el-descriptions>

        <el-table v-if="extractResult.items && extractResult.items.length" :data="extractResult.items" border class="item-table" @row-click="goToItem">
          <el-table-column prop="summary" label="结构化情报项" min-width="260" />
          <el-table-column prop="timeValue" label="时间" min-width="130" />
          <el-table-column prop="location" label="地点" min-width="130" />
          <el-table-column prop="event" label="事件" min-width="220" />
          <el-table-column prop="sourceLocator" label="来源" width="130" />
        </el-table>

        <div class="action-buttons">
          <el-button type="primary" @click="goToDetail(extractResult.recordId)">查看详情</el-button>
          <el-button @click="resetResult">继续上传</el-button>
        </div>
      </div>

      <div v-if="historyRecords.length > 0" class="history-container">
        <el-divider>历史抽取记录</el-divider>
        <el-table :data="historyRecords" stripe>
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="sourceFile" label="文件名" />
          <el-table-column label="人员" width="200">
            <template #default="{ row }">
              <span v-if="row.persons && row.persons.length">
                {{ row.persons.slice(0, 3).join(', ') }}
                <span v-if="row.persons.length > 3">...</span>
              </span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="timeValue" label="时间" width="120" />
          <el-table-column prop="location" label="地点" width="150" />
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button type="text" @click="goToDetail(row.id)">查看</el-button>
              <el-button type="text" @click="deleteRecord(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Loading } from '@element-plus/icons-vue'
import api from '@/api/intelligence'
import { useRouter } from 'vue-router'

export default {
  name: 'ExtractView',
  components: { UploadFilled, Loading },
  setup() {
    const router = useRouter()
    const uploadUrl = '/intelligence/api/intelligence/import'
    const loading = ref(false)
    const extractResult = ref(null)
    const historyRecords = ref([])

    const handleBeforeUpload = (file) => {
      const extension = file.name.split('.').pop()?.toLowerCase()
      if (!['docx', 'txt', 'pdf'].includes(extension)) {
        ElMessage.error('仅支持 DOCX、TXT 和 PDF 文件')
        return false
      }
      if (file.size > 100 * 1024 * 1024) {
        ElMessage.error('文件不能超过 100MB')
        return false
      }
      loading.value = true
      extractResult.value = null
      return true
    }

    const handleUploadSuccess = (response) => {
      loading.value = false
      if (response.success && response.data) {
        extractResult.value = response.data
        ElMessage.success('情报抽取成功')
        loadHistory()
      } else {
        ElMessage.error(response.message || '抽取失败')
      }
    }

    const handleUploadError = () => {
      loading.value = false
      ElMessage.error('上传失败，请重试')
    }

    const loadHistory = async () => {
      try {
        const response = await api.getRecords()
        if (response.success && response.data) {
          historyRecords.value = response.data
        }
      } catch (e) {
        console.error('Failed to load history:', e)
      }
    }

    const goToDetail = (id) => {
      router.push(`/detail/${id}`)
    }

    const goToItem = (item) => {
      router.push(`/item/${item.id}`)
    }

    const deleteRecord = async (id) => {
      try {
        await api.deleteRecord(id)
        ElMessage.success('删除成功')
        loadHistory()
      } catch (e) {
        ElMessage.error('删除失败')
      }
    }

    const resetResult = () => {
      extractResult.value = null
    }

    const parseStatusLabel = status => ({ COMPLETED: 'AI 情报分析完成', PARSED_ONLY: '仅解析/规则兜底', FAILED: '处理失败', PROCESSING: '处理中' }[status] || status || '-')

    onMounted(() => {
      loadHistory()
    })

    return {
      uploadUrl,
      loading,
      extractResult,
      historyRecords,
      handleBeforeUpload,
      handleUploadSuccess,
      handleUploadError,
      goToDetail,
      goToItem,
      deleteRecord,
      resetResult,
      parseStatusLabel
    }
  }
}
</script>

<style scoped>
.extract-view {
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  font-size: 18px;
  font-weight: bold;
}

.upload-area {
  width: 100%;
}

.loading-container {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 30px;
  font-size: 16px;
  color: #409EFF;
}

.loading-container .el-icon {
  margin-right: 10px;
  font-size: 24px;
}

.result-container {
  margin-top: 30px;
}

.extract-summary { margin-bottom: 16px; padding: 16px; border-left: 3px solid #2774a6; background: #f7fafc; }
.extract-summary span { display: block; margin-bottom: 6px; color: #7a8494; font-size: 12px; }
.extract-summary strong { color: #172033; line-height: 1.5; }
.item-table { margin-top: 18px; }
.item-table :deep(.el-table__row) { cursor: pointer; }

.action-buttons {
  margin-top: 20px;
  text-align: center;
}

.history-container {
  margin-top: 30px;
}
</style>
