<template>
  <div class="graph-view">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>知识图谱</span>
          <el-button type="primary" size="small" @click="loadGraph">刷新</el-button>
        </div>
      </template>

      <div v-loading="loading" class="graph-container">
        <div ref="graphRef" class="graph-canvas"></div>
      </div>

      <div class="legend">
        <div class="legend-item">
          <span class="legend-dot person"></span>
          <span>人物</span>
        </div>
        <div class="legend-item">
          <span class="legend-dot country"></span>
          <span>国家</span>
        </div>
        <div class="legend-item">
          <span class="legend-dot organization"></span>
          <span>组织</span>
        </div>
        <div class="legend-item">
          <span class="legend-dot location"></span>
          <span>地点</span>
        </div>
        <div class="legend-item">
          <span class="legend-dot time"></span>
          <span>时间</span>
        </div>
        <div class="legend-item">
          <span class="legend-dot record"></span>
          <span>情报记录</span>
        </div>
      </div>
    </el-card>

    <el-dialog v-model="detailDialogVisible" title="情报详情" width="800px">
      <div v-if="selectedRecord" class="detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="文件名">{{ selectedRecord.sourceFile }}</el-descriptions-item>
          <el-descriptions-item label="ID">{{ selectedRecord.id }}</el-descriptions-item>
          <el-descriptions-item label="人员">
            <el-tag v-for="p in selectedRecord.persons" :key="p" size="small">{{ p }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="时间">{{ selectedRecord.timeValue }}</el-descriptions-item>
          <el-descriptions-item label="地点" :span="2">{{ selectedRecord.location }}</el-descriptions-item>
          <el-descriptions-item label="事件" :span="2">{{ selectedRecord.event }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="selectedRecord.attachments && selectedRecord.attachments.length > 0" class="attachments">
          <h4>关联附件</h4>
          <div class="attachment-list">
            <div v-for="att in selectedRecord.attachments" :key="att.id" class="attachment-item">
              <el-tag :type="att.type === 'image' ? 'success' : 'warning'">{{ att.type }}</el-tag>
              <span>{{ att.fileName }}</span>
              <el-link :href="att.fileUrl" target="_blank">查看</el-link>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import api from '@/api/intelligence'
import graphRelation from '@/utils/graphRelation.cjs'

const { formatEdgeTooltip, relationshipColor } = graphRelation

export default {
  name: 'GraphView',
  setup() {
    const graphRef = ref(null)
    const loading = ref(false)
    const detailDialogVisible = ref(false)
    const selectedRecord = ref(null)
    let chartInstance = null

    const categoryColors = {
      person: '#FF6B6B',
      country: '#D97706',
      organization: '#7C3AED',
      location: '#4ECDC4',
      time: '#45B7D1',
      record: '#96CEB4'
    }

    const loadGraph = async () => {
      loading.value = true
      try {
        const response = await api.getGraph()
        if (response.success && response.data) {
          renderChart(response.data)
        } else {
          ElMessage.error('获取图谱数据失败')
        }
      } catch (e) {
        ElMessage.error('加载图谱失败')
      } finally {
        loading.value = false
      }
    }

    const renderChart = (data) => {
      if (!graphRef.value) return

      if (chartInstance) {
        chartInstance.dispose()
      }

      chartInstance = echarts.init(graphRef.value)

      const categoryNames = ['person', 'country', 'organization', 'location', 'time', 'record']
      const categoryIndex = Object.fromEntries(categoryNames.map((name, index) => [name, index]))
      const categories = categoryNames.map(name => ({
        name,
        itemStyle: { color: categoryColors[name] || '#999' }
      }))

      const nodes = (data.nodes || []).filter(node => node.id).map(node => ({
        id: node.id,
        name: node.name,
        value: node.value,
        entityCategory: node.category,
        category: categoryIndex[node.category] ?? categoryIndex.organization,
        symbolSize: node.category === 'record' ? 46 : Math.min(42, 24 + Number(node.value || 0)),
        itemStyle: {
          color: categoryColors[node.category] || '#999'
        }
      }))

      const nodeIds = new Set(nodes.map(node => node.id))
      const nodeNames = Object.fromEntries(nodes.map(node => [node.id, node.name]))
      const edges = (data.edges || []).filter(edge => nodeIds.has(edge.source) && nodeIds.has(edge.target)).map(edge => ({
        ...edge,
        source: edge.source,
        target: edge.target,
        sourceName: edge.sourceName || nodeNames[edge.source],
        targetName: edge.targetName || nodeNames[edge.target],
        relationLabel: edge.label,
        label: {
          show: false,
          formatter: edge.label,
          fontSize: 10
        },
        lineStyle: {
          color: relationshipColor(edge.relationType || edge.label),
          width: 1.4,
          opacity: 0.62
        },
        emphasis: {
          label: {
            show: true,
            formatter: edge.label,
            color: '#172033',
            fontSize: 11,
            fontWeight: 600,
            backgroundColor: 'rgba(255,255,255,0.94)',
            padding: [3, 6],
            borderRadius: 3
          },
          lineStyle: {
            color: relationshipColor(edge.relationType || edge.label),
            width: 4,
            opacity: 1
          }
        }
      }))

      const option = {
        title: {
          text: '情报知识图谱',
          left: 'center'
        },
        tooltip: {
          trigger: 'item',
          confine: true,
          backgroundColor: 'rgba(255, 255, 255, 0.98)',
          borderColor: '#cfd6de',
          borderWidth: 1,
          padding: 12,
          textStyle: { color: '#263244', fontSize: 12 },
          extraCssText: 'max-width: 420px; white-space: normal; box-shadow: 0 8px 24px rgba(23,32,51,.14);',
          formatter: (params) => {
            if (params.dataType === 'node') {
              return `<b>${params.name}</b><br/>类型: ${params.data.entityCategory || '未知'}`
            }
            return formatEdgeTooltip(params.data)
          }
        },
        legend: {
          show: false
        },
        series: [{
          type: 'graph',
          layout: 'force',
          roam: true,
          label: {
            show: true,
            position: 'right',
            fontSize: 10,
            formatter: params => params.name && params.name.length > 18
              ? `${params.name.slice(0, 18)}…`
              : params.name
          },
          emphasis: {
            focus: 'adjacency',
            lineStyle: { width: 2.5, opacity: 1 }
          },
          force: {
            repulsion: 260,
            gravity: 0.08,
            edgeLength: [90, 170]
          },
          categories,
          data: nodes,
          links: edges
        }]
      }

      chartInstance.setOption(option)

      chartInstance.on('click', async (params) => {
        if (params.dataType === 'node' && params.data.entityCategory === 'record') {
          const recordId = params.data.id.replace('record_', '')
          await showRecordDetail(recordId)
        }
      })
    }

    const showRecordDetail = async (recordId) => {
      try {
        const response = await api.getDetail(recordId)
        if (response.success) {
          selectedRecord.value = response.data
          detailDialogVisible.value = true
        }
      } catch (e) {
        ElMessage.error('加载详情失败')
      }
    }

    const handleResize = () => {
      if (chartInstance) {
        chartInstance.resize()
      }
    }

    onMounted(() => {
      loadGraph()
      window.addEventListener('resize', handleResize)
    })

    onUnmounted(() => {
      window.removeEventListener('resize', handleResize)
      if (chartInstance) {
        chartInstance.dispose()
      }
    })

    return {
      graphRef,
      loading,
      detailDialogVisible,
      selectedRecord,
      loadGraph
    }
  }
}
</script>

<style scoped>
.graph-view {
  height: calc(100vh - 140px);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.graph-container {
  height: 500px;
  min-height: 400px;
}

.graph-canvas {
  width: 100%;
  height: 100%;
}

.legend {
  display: flex;
  justify-content: center;
  gap: 30px;
  margin-top: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend-dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
}

.legend-dot.person {
  background-color: #FF6B6B;
}

.legend-dot.country { background-color: #D97706; }
.legend-dot.organization { background-color: #7C3AED; }

.legend-dot.location {
  background-color: #4ECDC4;
}

.legend-dot.time {
  background-color: #45B7D1;
}

.legend-dot.record {
  background-color: #96CEB4;
}

.detail-content {
  padding: 10px;
}

.attachments {
  margin-top: 20px;
}

.attachments h4 {
  margin-bottom: 10px;
}

.attachment-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

:global(.graph-edge-title) { line-height: 1.5; color: #172033; }
:global(.graph-edge-title span) { margin: 0 5px; color: #596577; }
:global(.graph-edge-meta) { display: flex; flex-wrap: wrap; gap: 5px 14px; margin-top: 8px; padding-top: 8px; border-top: 1px solid #e5e9ee; color: #5f6b7a; }
:global(.graph-edge-evidence) { margin-top: 9px; }
:global(.graph-edge-evidence > span) { color: #8993a2; font-size: 11px; }
:global(.graph-edge-evidence p) { margin: 3px 0 0; color: #344054; line-height: 1.55; }
</style>
