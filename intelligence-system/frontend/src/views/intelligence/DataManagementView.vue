<template>
  <div class="data-page">
    <header class="page-heading">
      <div>
        <h2>数据管理</h2>
        <p>查看当前 MySQL 业务数据，删除操作不可恢复</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" circle title="刷新数据" @click="refreshAll(false)" />
    </header>

    <section class="count-strip" aria-label="数据库统计">
      <button
        v-for="resource in resources"
        :key="resource.key"
        type="button"
        :class="{ active: activeResource === resource.key }"
        @click="selectResource(resource.key)"
      >
        <span>{{ resource.label }}</span>
        <strong>{{ counts[resource.key] ?? 0 }}</strong>
      </button>
    </section>

    <div v-if="counts.records === 0 && counts.entities > 0" class="orphan-notice">
      <span>当前没有情报文档，但数据库中仍保留 {{ counts.entities }} 条历史实体。它们会标记为“孤立数据”。</span>
      <el-button text type="primary" @click="selectResource('entities')">查看实体</el-button>
    </div>

    <section class="data-workspace">
      <div class="table-toolbar">
        <div>
          <strong>{{ activeConfig.label }}</strong>
          <span>当前显示 {{ rows.length }} / {{ currentTotal }} 条</span>
        </div>
        <div class="toolbar-actions">
          <el-input
            v-model="keyword"
            clearable
            placeholder="筛选当前数据"
            :prefix-icon="Search"
            @keyup.enter="loadRows"
            @clear="loadRows"
          />
          <el-button :icon="Search" @click="loadRows">筛选</el-button>
          <el-button
            type="danger"
            plain
            :icon="Delete"
            :disabled="!selectedRows.length"
            @click="confirmBatchDelete"
          >删除所选（{{ selectedRows.length }}）</el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        row-key="id"
        border
        stripe
        empty-text="当前类型没有数据"
        @selection-change="selectedRows = $event"
      >
        <el-table-column type="selection" width="48" fixed="left" />
        <el-table-column
          v-for="column in activeConfig.columns"
          :key="column.key"
          :prop="column.key"
          :label="column.label"
          :width="column.width"
          :min-width="column.minWidth"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <el-tag
              v-if="column.key === 'type' || column.key === 'documentType' || column.key === 'parseStatus' || column.key === 'relationType' || column.key === 'orphaned'"
              size="small"
              effect="plain"
              :type="column.key === 'orphaned' && row[column.key] ? 'danger' : 'info'"
            >
              {{ formatValue(row[column.key], column.key) }}
            </el-tag>
            <span v-else>{{ formatValue(row[column.key], column.key) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="72" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              type="danger"
              text
              :icon="Delete"
              title="删除"
              aria-label="删除"
              @click="confirmDelete(row)"
            />
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '@/api/intelligence'

const resources = [
  {
    key: 'records', label: '情报文档', columns: [
      { key: 'id', label: 'ID', width: 76 },
      { key: 'sourceFile', label: '来源文件', minWidth: 190 },
      { key: 'documentType', label: '类型', width: 90 },
      { key: 'parseStatus', label: '解析状态', width: 110 },
      { key: 'parserVersion', label: '解析器', width: 120 },
      { key: 'summary', label: '摘要', minWidth: 260 },
      { key: 'persons', label: '人物', minWidth: 130 },
      { key: 'timeValue', label: '时间', minWidth: 140 },
      { key: 'location', label: '地点', minWidth: 140 },
      { key: 'event', label: '事件', minWidth: 240 },
      { key: 'createdAt', label: '创建时间', width: 180 }
    ]
  },
  {
    key: 'items', label: '结构化情报项', columns: [
      { key: 'id', label: 'ID', width: 76 },
      { key: 'recordId', label: '文档ID', width: 90 },
      { key: 'itemOrder', label: '序号', width: 76 },
      { key: 'summary', label: '情报摘要', minWidth: 280 },
      { key: 'persons', label: '人物', minWidth: 130 },
      { key: 'timeValue', label: '时间', minWidth: 140 },
      { key: 'location', label: '地点', minWidth: 140 },
      { key: 'event', label: '事件', minWidth: 260 },
      { key: 'sourceLocator', label: '来源', width: 130 }
    ]
  },
  {
    key: 'entities', label: '实体', columns: [
      { key: 'id', label: 'ID', width: 76 },
      { key: 'name', label: '实体名称', minWidth: 200 },
      { key: 'type', label: '类型', width: 120 },
      { key: 'frequency', label: '关联文档数', width: 120 },
      { key: 'orphaned', label: '状态', width: 110 },
      { key: 'lastSeen', label: '最近出现', width: 180 }
    ]
  },
  {
    key: 'attachments', label: '附件', columns: [
      { key: 'id', label: 'ID', width: 76 },
      { key: 'recordId', label: '文档ID', width: 90 },
      { key: 'itemId', label: '情报项ID', width: 100 },
      { key: 'type', label: '类型', width: 100 },
      { key: 'fileName', label: '文件名', minWidth: 260 },
      { key: 'relatedEntity', label: '关联实体', minWidth: 160 },
      { key: 'sourceLocator', label: '来源', width: 130 },
      { key: 'createdAt', label: '创建时间', width: 180 }
    ]
  },
  {
    key: 'relations', label: '实体关系', columns: [
      { key: 'id', label: 'ID', width: 76 },
      { key: 'fromName', label: '起点实体', minWidth: 160 },
      { key: 'relationType', label: '关系', width: 120 },
      { key: 'toName', label: '终点实体', minWidth: 160 },
      { key: 'confidence', label: '置信度', width: 100 },
      { key: 'evidenceCount', label: '证据数', width: 90 },
      { key: 'recordId', label: '来源文档', width: 110 }
    ]
  }
]

const activeResource = ref('records')
const counts = ref({})
const currentTotal = ref(0)
const rows = ref([])
const selectedRows = ref([])
const keyword = ref('')
const loading = ref(false)
const activeConfig = computed(() => resources.find(item => item.key === activeResource.value) || resources[0])

async function loadCounts() {
  const response = await api.getDataCounts()
  if (response.success) counts.value = response.data || {}
}

async function loadRows() {
  loading.value = true
  selectedRows.value = []
  try {
    const response = await api.getDataRows(activeResource.value, keyword.value.trim())
    if (!response.success) throw new Error(response.message || '加载失败')
    rows.value = response.data?.rows || []
    currentTotal.value = response.data?.total || 0
  } catch (error) {
    ElMessage.error(error.message || '加载数据库内容失败')
  } finally {
    loading.value = false
  }
}

async function refreshAll(selectNonEmpty = false) {
  loading.value = true
  try {
    await loadCounts()
    if (selectNonEmpty && !counts.value[activeResource.value]) {
      const firstAvailable = resources.find(resource => (counts.value[resource.key] || 0) > 0)
      if (firstAvailable) activeResource.value = firstAvailable.key
    }
    await loadRows()
  } finally {
    loading.value = false
  }
}

function selectResource(resource) {
  activeResource.value = resource
  keyword.value = ''
  loadRows()
}

async function confirmDelete(row) {
  await confirmAndDelete([row.id], `确定删除${activeConfig.value.label} #${row.id}？`)
}

async function confirmBatchDelete() {
  const ids = selectedRows.value.map(row => row.id)
  await confirmAndDelete(ids, `确定删除选中的 ${ids.length} 条${activeConfig.value.label}？`)
}

async function confirmAndDelete(ids, message) {
  try {
    await ElMessageBox.confirm(`${message} 此操作不可恢复。`, '确认删除', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    })
    const response = await api.deleteDataRows(activeResource.value, ids)
    if (!response.success) throw new Error(response.message || '删除失败')
    ElMessage.success(`已删除 ${response.data?.deleted || 0} 条数据`)
    await refreshAll()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '删除失败')
  }
}

function formatValue(value, key) {
  if (value === null || value === undefined || value === '') return '-'
  const labels = {
    person: '人物', country: '国家', organization: '组织', location: '地点', time: '时间',
    image: '图片', table: '表格', opposes: '对立', allies_with: '合作', targets: '针对',
    located_in: '位于', part_of: '隶属', belongs_to: '归属', causes: '导致',
    responds_to: '回应', reports_to: '汇报', mentions: '提及', related_to: '关联'
    ,COMPLETED: 'AI分析完成', PARSED_ONLY: '仅解析', FAILED: '处理失败', PROCESSING: '处理中'
  }
  if (key === 'type' || key === 'documentType' || key === 'parseStatus' || key === 'relationType') return labels[value] || value
  if (key === 'orphaned') return value ? '孤立数据' : '使用中'
  if (typeof value === 'string' && (value.startsWith('[') || value.startsWith('{'))) {
    try {
      const parsed = JSON.parse(value)
      return Array.isArray(parsed) ? parsed.join('、') || '-' : value
    } catch (_) { return value }
  }
  return value
}

onMounted(() => refreshAll(true))
</script>

<style scoped>
.data-page { max-width: 1540px; margin: 0 auto; }
.page-heading { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 18px; }
.page-heading h2 { margin: 0; color: #172033; font-size: 24px; letter-spacing: 0; }
.page-heading p { margin: 5px 0 0; color: #7a8494; font-size: 13px; }
.count-strip { display: grid; grid-template-columns: repeat(5, minmax(120px, 1fr)); border: 1px solid #dfe3e8; border-radius: 6px; background: #fff; overflow: hidden; }
.count-strip button { min-height: 72px; display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 14px 18px; border: 0; border-right: 1px solid #e5e8ec; background: #fff; color: #5d6777; cursor: pointer; }
.count-strip button:last-child { border-right: 0; }
.count-strip button:hover { background: #f5f8fb; }
.count-strip button.active { box-shadow: inset 0 -3px #2774a6; color: #172033; }
.count-strip strong { color: #172033; font-size: 22px; }
.data-workspace { margin-top: 16px; border: 1px solid #dfe3e8; border-radius: 6px; background: #fff; overflow: hidden; }
.data-workspace :deep(.el-table__body-wrapper) { min-height: 260px; }
.orphan-notice { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-top: 12px; padding: 10px 14px; border-left: 3px solid #d97706; background: #fff8eb; color: #7a4b08; font-size: 13px; }
.table-toolbar { min-height: 68px; display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 12px 16px; border-bottom: 1px solid #dfe3e8; }
.table-toolbar > div:first-child { display: flex; align-items: baseline; gap: 10px; white-space: nowrap; }
.table-toolbar strong { color: #172033; }
.table-toolbar span { color: #8a94a3; font-size: 12px; }
.toolbar-actions { display: flex; align-items: center; gap: 8px; }
.toolbar-actions .el-input { width: 260px; }
@media (max-width: 900px) {
  .count-strip { grid-template-columns: repeat(2, 1fr); }
  .count-strip button { border-bottom: 1px solid #e5e8ec; }
  .table-toolbar { align-items: stretch; flex-direction: column; }
  .toolbar-actions { flex-wrap: wrap; }
  .toolbar-actions .el-input { width: 100%; }
}
</style>
