<template>
  <div class="entity-detail-view">
    <el-button @click="goBack" class="back-button">
      <el-icon><Back /></el-icon> 返回搜索
    </el-button>

    <el-card v-loading="loading">
      <template #header>
        <div class="entity-header">
          <div class="entity-title">
            <span class="entity-name">{{ entityData?.name || '加载中...' }}</span>
            <el-tag :type="getEntityTypeTag(entityData?.type)" size="large">
              {{ getEntityTypeLabel(entityData?.type) }}
            </el-tag>
          </div>
          <div class="entity-metrics">
            <div class="metric-card">
              <span class="metric-value">{{ entityData?.frequency || 0 }}</span>
              <span class="metric-label">出现频次</span>
            </div>
            <div class="metric-card">
              <span class="metric-value">{{ relatedEntities.length }}</span>
              <span class="metric-label">关联实体</span>
            </div>
            <div class="metric-card">
              <span class="metric-value">{{ relatedRecords.length }}</span>
              <span class="metric-label">情报记录</span>
            </div>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="关联图谱" name="graph">
          <div class="graph-container">
            <div class="graph-toolbar">
              <el-select v-model="selectedRelationType" placeholder="关系类型筛选" clearable size="small" style="width: 150px">
                <el-option label="全部" value="" />
                <el-option label="对立" value="opposes" />
                <el-option label="合作" value="allies_with" />
                <el-option label="提及" value="mentions" />
                <el-option label="针对" value="targets" />
                <el-option label="位于" value="located_in" />
              </el-select>
              <el-button size="small" @click="loadGraph">刷新图谱</el-button>
            </div>
            <div ref="graphRef" class="graph-canvas"></div>
          </div>

          <div class="relation-list">
            <h4>关联实体列表</h4>
            <el-row :gutter="10">
              <el-col v-for="entity in filteredRelatedEntities" :key="entity.id" :span="8">
                <el-card shadow="hover" class="relation-card" @click="goToEntity(entity.id)">
                  <div class="relation-card-header">
                    <span class="entity-name-small">{{ entity.name }}</span>
                    <el-tag size="small" :type="getEntityTypeTag(entity.type)">
                      {{ getEntityTypeLabel(entity.type) }}
                    </el-tag>
                  </div>
                  <div class="relation-info">
                    <el-tag size="small" :type="getRelationTypeTag(entity.relationType)">
                      {{ getRelationTypeLabel(entity.relationType) }}
                    </el-tag>
                    <span class="evidence-count">证据: {{ entity.evidenceCount || 0 }}</span>
                  </div>
                  <div class="relation-evidence" v-if="entity.evidence">
                    {{ entity.evidence.substring(0, 50) }}...
                  </div>
                </el-card>
              </el-col>
            </el-row>
          </div>
        </el-tab-pane>

        <el-tab-pane label="情报证据" name="records">
          <div v-if="relatedRecords.length > 0">
            <el-card v-for="record in relatedRecords" :key="record.id" class="record-card" shadow="hover">
              <template #header>
                <div class="record-header">
                  <span class="source-file">{{ record.sourceFile }}</span>
                  <el-tag size="small" type="info">ID: {{ record.id }}</el-tag>
                </div>
              </template>
              <div class="record-content">
                <div class="record-event">{{ record.event || '-' }}</div>
                <div class="record-attachments">
                  <el-icon><Document /></el-icon>
                  <span>{{ record.attachmentCount }} 个附件</span>
                </div>
              </div>
              <template #footer>
                <el-button type="primary" size="small" @click="goToDetail(record.id)">
                  查看详情
                </el-button>
              </template>
            </el-card>
          </div>
          <el-empty v-else description="暂无关联情报" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <div class="bottom-actions">
      <el-button @click="goToFullGraph">查看完整关系大图</el-button>
      <el-button @click="goBack">返回搜索</el-button>
    </div>
  </div>
</template>

<script>
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Document } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import api from '@/api/intelligence'

export default {
  name: 'EntityDetailView',
  components: { Back, Document },
  setup() {
    const route = useRoute()
    const router = useRouter()
    const loading = ref(false)
    const entityData = ref(null)
    const activeTab = ref('graph')
    const selectedRelationType = ref('')
    const graphRef = ref(null)
    let graphChart = null

    const relatedEntities = computed(() => {
      if (!entityData.value?.level1Entities) return []
      return entityData.value.level1Entities
    })

    const relatedRecords = computed(() => {
      if (!entityData.value?.relatedRecords) return []
      return entityData.value.relatedRecords
    })

    const filteredRelatedEntities = computed(() => {
      if (!selectedRelationType.value) return relatedEntities.value
      return relatedEntities.value.filter(e => e.relationType === selectedRelationType.value)
    })

    const loadEntityDetail = async () => {
      const id = route.params.id
      if (!id) return

      loading.value = true
      try {
        const response = await api.getEntityDetail(id)
        if (response.success) {
          entityData.value = response.data
        } else {
          ElMessage.error('加载实体详情失败')
        }
      } catch (e) {
        ElMessage.error('加载实体详情失败')
      } finally {
        loading.value = false
      }
    }

    const loadGraph = async () => {
      const id = route.params.id
      if (!id || !graphRef.value) return

      try {
        const response = await api.getEntityGraph(id, 5, selectedRelationType.value || null)
        if (response.success && response.data) {
          renderGraph(response.data)
        }
      } catch (e) {
        console.error('Failed to load graph:', e)
      }
    }

    const renderGraph = (data) => {
      if (!graphRef.value) return

      if (!graphChart) {
        graphChart = echarts.init(graphRef.value)
      }

      const categoryColors = {
        person: '#FF6B6B',
        location: '#4ECDC4',
        time: '#45B7D1',
        country: '#9B59B6',
        organization: '#F39C12'
      }

      const relationColors = {
        opposes: '#E74C3C',
        allies_with: '#27AE60',
        mentions: '#3498DB',
        targets: '#E67E22',
        located_in: '#95A5A6',
        part_of: '#7F8C8D',
        belongs_to: '#7F8C8D',
        causes: '#C0392B',
        responds_to: '#8E44AD',
        related_to: '#BDC3C7'
      }

      const nodes = (data.nodes || []).map(node => ({
        id: node.id,
        name: node.name,
        value: node.frequency,
        category: node.type,
        symbolSize: node.level === 0 ? 60 : Math.max(20, 40 - node.level * 8),
        itemStyle: {
          color: categoryColors[node.type] || '#999'
        }
      }))

      const edges = (data.edges || []).map(edge => ({
        source: String(edge.source),
        target: String(edge.target),
        lineStyle: {
          color: relationColors[edge.relationType] || '#999',
          width: Math.max(1, (edge.evidenceCount || 1) * 0.5)
        },
        label: {
          show: true,
          text: edge.relationType,
          fontSize: 10
        }
      }))

      graphChart.setOption({
        tooltip: {
          formatter: (params) => {
            if (params.dataType === 'node') {
              return `${params.name}<br/>类型: ${params.data.category}`
            } else if (params.dataType === 'edge') {
              return `关系: ${params.data.label.text}`
            }
            return ''
          }
        },
        legend: [{
          data: ['person', 'location', 'time', 'country', 'organization']
        }],
        series: [{
          type: 'graph',
          layout: 'force',
          roam: true,
          draggable: true,
          label: { show: true, fontSize: 12 },
          data: nodes,
          links: edges,
          force: {
            repulsion: 300,
            edgeLength: 200,
            layoutAnimation: true,
            friction: 0.9
          },
          categories: Object.keys(categoryColors).map(key => ({
            name: key,
            itemStyle: { color: categoryColors[key] }
          }))
        }]
      })
    }

    const getEntityTypeTag = (type) => {
      const map = { person: '', location: 'success', time: 'warning', country: 'info', organization: 'danger' }
      return map[type] || 'info'
    }

    const getEntityTypeLabel = (type) => {
      const map = { person: '人物', location: '地点', time: '时间', country: '国家', organization: '组织' }
      return map[type] || type
    }

    const getRelationTypeTag = (type) => {
      const map = { opposes: 'danger', allies_with: 'success', mentions: 'info', targets: 'warning', located_in: 'info', related_to: 'warning' }
      return map[type] || 'info'
    }

    const getRelationTypeLabel = (type) => {
      const map = {
        opposes: '对立',
        allies_with: '合作',
        mentions: '提及',
        targets: '针对',
        located_in: '位于',
        part_of: '属于',
        belongs_to: '归属',
        causes: '导致',
        responds_to: '回应',
        related_to: '关联'
      }
      return map[type] || type
    }

    const goToEntity = (id) => {
      router.push(`/entity/${id}`)
    }

    const goToDetail = (id) => {
      router.push(`/detail/${id}`)
    }

    const goBack = () => {
      router.push('/search')
    }

    const goToFullGraph = () => {
      router.push('/graph')
    }

    onMounted(() => {
      loadEntityDetail()
      setTimeout(loadGraph, 500)
    })

    watch(selectedRelationType, loadGraph)

    return {
      loading,
      entityData,
      activeTab,
      selectedRelationType,
      graphRef,
      relatedEntities,
      relatedRecords,
      filteredRelatedEntities,
      loadGraph,
      getEntityTypeTag,
      getEntityTypeLabel,
      getRelationTypeTag,
      getRelationTypeLabel,
      goToEntity,
      goToDetail,
      goBack,
      goToFullGraph
    }
  }
}
</script>

<style scoped>
.entity-detail-view {
  max-width: 1400px;
  margin: 0 auto;
}

.back-button {
  margin-bottom: 15px;
}

.entity-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.entity-title {
  display: flex;
  align-items: center;
  gap: 15px;
}

.entity-name {
  font-size: 24px;
  font-weight: bold;
}

.entity-metrics {
  display: flex;
  gap: 20px;
}

.metric-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px 20px;
  background-color: #f5f7fa;
  border-radius: 8px;
}

.metric-value {
  font-size: 24px;
  font-weight: bold;
  color: #409EFF;
}

.metric-label {
  font-size: 12px;
  color: #666;
}

.graph-container {
  margin-bottom: 20px;
}

.graph-toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}

.graph-canvas {
  height: 400px;
  background-color: #f5f7fa;
  border-radius: 8px;
}

.relation-list {
  margin-top: 20px;
}

.relation-list h4 {
  margin-bottom: 15px;
}

.relation-card {
  margin-bottom: 10px;
  cursor: pointer;
}

.relation-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.entity-name-small {
  font-weight: bold;
}

.relation-info {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 5px;
}

.evidence-count {
  font-size: 12px;
  color: #999;
}

.relation-evidence {
  font-size: 12px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.record-card {
  margin-bottom: 15px;
}

.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.source-file {
  font-weight: bold;
}

.record-content {
  padding: 10px 0;
}

.record-event {
  margin-bottom: 10px;
}

.record-attachments {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #666;
  font-size: 14px;
}

.bottom-actions {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  gap: 20px;
}
</style>
