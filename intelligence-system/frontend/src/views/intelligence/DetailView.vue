<template>
  <div class="detail-view">
    <el-button @click="goBack" class="back-button">
      <el-icon><Back /></el-icon> 返回
    </el-button>

    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>情报详情</span>
          <el-tag v-if="detailData">{{ detailData.id }}</el-tag>
        </div>
      </template>

      <div v-if="detailData">
        <el-alert
          v-if="detailData.parseStatus === 'PARSED_ONLY'"
          type="warning"
          :closable="false"
          show-icon
          title="当前仅完成文档解析，尚未完成 AI 情报分析"
          :description="detailData.parseError"
          class="analysis-warning"
        />
        <div v-if="detailData.summary" class="intelligence-summary">
          <span>文档情报摘要</span>
          <strong>{{ detailData.summary }}</strong>
          <p v-if="detailData.eventDetail">{{ detailData.eventDetail }}</p>
        </div>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="文件名">{{ detailData.sourceFile }}</el-descriptions-item>
          <el-descriptions-item label="记录ID">{{ detailData.id }}</el-descriptions-item>
          <el-descriptions-item label="文档类型">{{ detailData.documentType || '-' }}</el-descriptions-item>
          <el-descriptions-item label="分析状态">{{ analysisStatusLabel(detailData.parseStatus) }}</el-descriptions-item>

          <el-descriptions-item label="人员" :span="2">
            <el-tag
              v-for="person in detailData.persons"
              :key="person"
              size="small"
              style="margin-right: 5px"
            >
              {{ person }}
            </el-tag>
            <span v-if="!detailData.persons || detailData.persons.length === 0">-</span>
          </el-descriptions-item>

          <el-descriptions-item label="时间">{{ detailData.timeValue || '-' }}</el-descriptions-item>
          <el-descriptions-item label="地点">{{ detailData.location || '-' }}</el-descriptions-item>

          <el-descriptions-item label="事件" :span="2">
            {{ detailData.event || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="原始文本" :span="2">
            <div class="raw-text">{{ detailData.rawText || '-' }}</div>
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="detailData.items && detailData.items.length" class="items-section">
          <el-divider>结构化情报项</el-divider>
          <el-table :data="detailData.items" border @row-click="goToItem">
            <el-table-column prop="summary" label="情报摘要" min-width="260" />
            <el-table-column prop="timeValue" label="时间" min-width="140" />
            <el-table-column prop="location" label="地点" min-width="140" />
            <el-table-column prop="event" label="事件" min-width="220" />
          </el-table>
        </div>

        <div v-if="detailData.attachments && detailData.attachments.length > 0" class="attachments-section">
          <el-divider>关联附件</el-divider>

          <el-row :gutter="20">
            <el-col
              v-for="att in detailData.attachments"
              :key="att.id"
              :span="8"
              class="attachment-col"
            >
              <el-card shadow="hover">
                <div class="attachment-item">
                  <el-tag :type="att.type === 'image' ? 'success' : 'warning'" size="small">
                    {{ att.type === 'image' ? '图片' : att.type === 'table' ? '表格' : '其他' }}
                  </el-tag>
                  <div class="attachment-name">{{ att.fileName }}</div>
                  <div class="attachment-related">
                    {{ att.sourceLocator || '文档附件' }} · 关联实体: {{ att.relatedEntity || '-' }}
                  </div>
                  <el-button type="primary" size="small" @click="viewAttachment(att)">
                    查看
                  </el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>

        <div class="graph-section">
          <el-divider>相关图谱</el-divider>
          <div ref="miniGraphRef" class="mini-graph"></div>
        </div>
      </div>

      <el-empty v-else description="未找到该情报记录" />
    </el-card>

    <el-dialog v-model="attachmentDialogVisible" title="查看附件" width="80%">
      <div class="attachment-viewer">
        <img v-if="selectedAttachment && selectedAttachment.type === 'image'" :src="selectedAttachment.fileUrl" />
        <iframe v-else-if="selectedAttachment && selectedAttachment.type === 'table'" :src="selectedAttachment.fileUrl" class="csv-viewer"></iframe>
        <iframe v-else :src="selectedAttachment?.fileUrl" class="pdf-viewer"></iframe>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import api from '@/api/intelligence'

export default {
  name: 'DetailView',
  components: { Back },
  setup() {
    const route = useRoute()
    const router = useRouter()
    const loading = ref(false)
    const detailData = ref(null)
    const miniGraphRef = ref(null)
    const attachmentDialogVisible = ref(false)
    const selectedAttachment = ref(null)

    const loadDetail = async () => {
      const id = route.params.id
      if (!id) return

      loading.value = true
      try {
        const response = await api.getDetail(id)
        if (response.success) {
          detailData.value = response.data
        } else {
          ElMessage.error('加载详情失败')
        }
      } catch (e) {
        ElMessage.error('加载详情失败')
      } finally {
        loading.value = false
      }
    }

    const analysisStatusLabel = status => ({ COMPLETED: 'AI 情报分析完成', PARSED_ONLY: '仅解析/规则兜底', FAILED: '处理失败' }[status] || status || '-')

    const loadMiniGraph = async () => {
      const id = route.params.id
      if (!id || !miniGraphRef.value) return

      try {
        const response = await api.getGraphById(id)
        if (response.success && response.data) {
          renderMiniGraph(response.data)
        }
      } catch (e) {
        console.error('Failed to load graph:', e)
      }
    }

    const renderMiniGraph = (data) => {
      if (!miniGraphRef.value) return

      const chart = echarts.init(miniGraphRef.value)

      const categoryColors = {
        person: '#FF6B6B',
        location: '#4ECDC4',
        time: '#45B7D1',
        record: '#96CEB4'
      }

      const nodes = (data.nodes || []).map(node => ({
        id: node.id,
        name: node.name,
        value: node.value,
        category: node.category,
        symbolSize: node.category === 'record' ? 35 : 25,
        itemStyle: {
          color: categoryColors[node.category] || '#999'
        }
      }))

      const edges = (data.edges || []).map(edge => ({
        source: edge.source,
        target: edge.target,
        label: { show: true, formatter: edge.label, fontSize: 9 }
      }))

      chart.setOption({
        series: [{
          type: 'graph',
          layout: 'circular',
          roam: true,
          label: { show: true, fontSize: 10 },
          data: nodes,
          links: edges,
          force: { repulsion: 80 }
        }]
      })
    }

    const viewAttachment = (att) => {
      selectedAttachment.value = att
      attachmentDialogVisible.value = true
    }

    const goBack = () => {
      router.back()
    }

    const goToItem = (item) => {
      router.push(`/item/${item.id}`)
    }

    onMounted(() => {
      loadDetail()
      setTimeout(loadMiniGraph, 500)
    })

    return {
      loading,
      detailData,
      miniGraphRef,
      attachmentDialogVisible,
      selectedAttachment,
      analysisStatusLabel,
      viewAttachment,
      goToItem,
      goBack
    }
  }
}
</script>

<style scoped>
.detail-view {
  max-width: 1200px;
  margin: 0 auto;
}

.back-button {
  margin-bottom: 15px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.raw-text {
  max-height: 200px;
  overflow-y: auto;
  white-space: pre-wrap;
  background-color: #f5f7fa;
  padding: 10px;
  border-radius: 4px;
  font-size: 13px;
}

.intelligence-summary {
  margin-bottom: 20px;
  padding: 18px;
  background: #fff;
  border-left: 3px solid #2774a6;
}

.intelligence-summary span { display: block; margin-bottom: 8px; color: #7a8494; font-size: 12px; }
.intelligence-summary strong { color: #172033; font-size: 18px; line-height: 1.5; }
.intelligence-summary p { margin: 8px 0 0; color: #556070; line-height: 1.7; }
.items-section :deep(.el-table__row) { cursor: pointer; }

.attachments-section {
  margin-top: 20px;
}

.attachment-col {
  margin-bottom: 15px;
}

.attachment-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.attachment-name {
  font-size: 13px;
  color: #666;
  text-align: center;
  word-break: break-all;
}

.attachment-related {
  font-size: 12px;
  color: #999;
}

.graph-section {
  margin-top: 20px;
}

.mini-graph {
  height: 300px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.attachment-viewer {
  text-align: center;
}

.attachment-viewer img {
  max-width: 100%;
  max-height: 70vh;
}

.pdf-viewer {
  width: 100%;
  height: 70vh;
  border: none;
}

.csv-viewer {
  width: 100%;
  height: 70vh;
  border: none;
  background-color: #fff;
}
</style>
