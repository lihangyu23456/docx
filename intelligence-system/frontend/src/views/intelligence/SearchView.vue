<template>
  <div class="search-page">
    <header class="page-heading">
      <div>
        <h2>情报检索</h2>
        <p v-if="hasSearched">{{ resultStatus }}</p>
      </div>
      <el-radio-group v-model="searchMode" size="small">
        <el-radio-button label="items">情报项</el-radio-button>
        <el-radio-button label="entities">实体</el-radio-button>
      </el-radio-group>
    </header>

    <section class="search-toolbar">
      <el-input
        v-model="keyword"
        clearable
        size="large"
        placeholder="输入人名、地点、时间或事件关键词"
        @keyup.enter="handleSearch"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-if="searchMode === 'items'" v-model="entityType" size="large" aria-label="实体类型">
        <el-option label="全部类型" value="all" />
        <el-option label="人物" value="person" />
        <el-option label="地点" value="location" />
        <el-option label="时间" value="time" />
        <el-option label="国家" value="country" />
        <el-option label="组织" value="organization" />
      </el-select>
      <el-button type="primary" size="large" aria-label="检索" :loading="loading" @click="handleSearch">
        <el-icon><Search /></el-icon>
        检索
      </el-button>
    </section>

    <div v-if="loading" class="loading-state">
      <el-icon class="is-loading"><Loading /></el-icon>
      正在检索情报库
    </div>

    <template v-else-if="searchMode === 'items' && itemResults.length">
      <div class="result-head">
        <span>结构化情报</span>
        <strong>{{ itemResults.length }}</strong>
      </div>
      <el-table :data="itemResults" row-key="id" class="results-table" @row-click="openItem">
        <el-table-column label="情报摘要" min-width="300">
          <template #default="{ row }">
            <div class="summary-cell">
              <div class="summary-title">{{ row.summary || row.event || '未生成摘要' }}</div>
              <div class="summary-meta">
                <span>{{ row.sourceFile }}</span>
                <el-tag v-if="row.matchedField" size="small" effect="plain">命中{{ row.matchedField }}</el-tag>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="人物 / 主体" min-width="170">
          <template #default="{ row }">
            <div class="entity-list">
              <el-tag v-for="person in row.persons" :key="`person-${person}`" size="small">{{ person }}</el-tag>
              <el-tag
                v-for="entity in principalEntities(row)"
                :key="`${entity.type}-${entity.name}`"
                size="small"
                type="info"
                effect="plain"
              >{{ entity.name }}</el-tag>
              <span v-if="!row.persons?.length && !principalEntities(row).length" class="empty-value">-</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="timeValue" label="时间" min-width="140">
          <template #default="{ row }">{{ row.timeValue || '-' }}</template>
        </el-table-column>
        <el-table-column prop="location" label="地点" min-width="140">
          <template #default="{ row }">{{ row.location || '-' }}</template>
        </el-table-column>
        <el-table-column label="事件" min-width="240">
          <template #default="{ row }">
            <span class="event-copy">{{ row.eventDetail || row.event || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column width="54" fixed="right">
          <template #default><el-icon class="row-arrow"><ArrowRight /></el-icon></template>
        </el-table-column>
      </el-table>
    </template>

    <template v-else-if="searchMode === 'entities' && entityResults.length">
      <div class="result-head">
        <span>相关实体</span>
        <strong>{{ entityResults.length }}</strong>
      </div>
      <div class="entity-results">
        <button v-for="entity in entityResults" :key="entity.id" type="button" @click="openEntity(entity.id)">
          <span class="entity-name">{{ entity.name }}</span>
          <el-tag size="small" effect="plain">{{ entityTypeLabel(entity.type) }}</el-tag>
          <span class="entity-frequency">关联 {{ entity.frequency || 0 }} 篇文档</span>
          <el-icon><ArrowRight /></el-icon>
        </button>
      </div>
    </template>

    <el-empty v-else-if="hasSearched" description="没有找到匹配的结构化情报" />
    <div v-else class="initial-state">
      <el-icon><Search /></el-icon>
      <span>从人物、地点、时间或事件开始检索</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, Loading, Search } from '@element-plus/icons-vue'
import api from '@/api/intelligence'

const router = useRouter()
const keyword = ref('')
const entityType = ref('all')
const searchMode = ref('items')
const loading = ref(false)
const hasSearched = ref(false)
const itemResults = ref([])
const entityResults = ref([])

const resultStatus = computed(() => {
  const count = searchMode.value === 'items' ? itemResults.value.length : entityResults.value.length
  return `“${keyword.value.trim()}”找到 ${count} 条结果`
})

watch(searchMode, () => {
  hasSearched.value = false
  itemResults.value = []
  entityResults.value = []
})

async function handleSearch() {
  const value = keyword.value.trim()
  if (!value) {
    ElMessage.warning('请输入搜索关键词')
    return
  }
  loading.value = true
  hasSearched.value = true
  try {
    const response = searchMode.value === 'items'
      ? await api.searchItems(value, entityType.value)
      : await api.searchEntities(value)
    if (!response.success) throw new Error(response.message || '检索失败')
    if (searchMode.value === 'items') itemResults.value = response.data || []
    else entityResults.value = response.data || []
  } catch (error) {
    ElMessage.error(error.message || '检索请求失败')
  } finally {
    loading.value = false
  }
}

function principalEntities(row) {
  return (row.relatedEntities || []).filter(entity => ['country', 'organization'].includes(entity.type)).slice(0, 3)
}

function entityTypeLabel(type) {
  return { person: '人物', location: '地点', time: '时间', country: '国家', organization: '组织' }[type] || type
}

function openItem(row) {
  router.push(`/item/${row.id}`)
}

function openEntity(id) {
  router.push(`/entity/${id}`)
}
</script>

<style scoped>
.search-page { max-width: 1480px; margin: 0 auto; }
.page-heading { display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: 20px; }
.page-heading h2 { margin: 0; font-size: 24px; color: #172033; letter-spacing: 0; }
.page-heading p { margin: 6px 0 0; color: #6b7280; font-size: 13px; }
.search-toolbar { display: grid; grid-template-columns: minmax(260px, 1fr) 150px auto; gap: 10px; padding: 16px; background: #fff; border: 1px solid #dfe3e8; border-radius: 6px; }
.result-head { display: flex; align-items: center; gap: 8px; margin: 22px 0 10px; color: #4b5563; font-size: 14px; }
.result-head strong { display: inline-flex; min-width: 25px; height: 22px; padding: 0 7px; align-items: center; justify-content: center; background: #172033; color: #fff; border-radius: 4px; }
.results-table { width: 100%; border: 1px solid #dfe3e8; border-radius: 6px; overflow: hidden; --el-table-row-hover-bg-color: #f1f6fb; }
.results-table :deep(.el-table__row) { cursor: pointer; }
.summary-title { color: #172033; font-weight: 600; line-height: 1.5; }
.summary-meta { display: flex; align-items: center; gap: 8px; margin-top: 7px; color: #7a8494; font-size: 12px; }
.entity-list { display: flex; flex-wrap: wrap; gap: 5px; }
.event-copy { display: -webkit-box; overflow: hidden; color: #374151; line-height: 1.55; -webkit-line-clamp: 3; -webkit-box-orient: vertical; }
.empty-value { color: #9ca3af; }
.row-arrow { color: #7b8794; }
.loading-state, .initial-state { min-height: 280px; display: flex; align-items: center; justify-content: center; gap: 10px; color: #7a8494; }
.initial-state .el-icon { font-size: 28px; }
.entity-results { border: 1px solid #dfe3e8; border-radius: 6px; overflow: hidden; background: #fff; }
.entity-results button { width: 100%; min-height: 58px; display: grid; grid-template-columns: minmax(160px, 1fr) 90px 180px 24px; align-items: center; gap: 12px; padding: 10px 16px; border: 0; border-bottom: 1px solid #edf0f2; background: #fff; text-align: left; cursor: pointer; }
.entity-results button:hover { background: #f1f6fb; }
.entity-name { font-weight: 600; color: #172033; }
.entity-frequency { color: #6b7280; font-size: 13px; }
@media (max-width: 760px) {
  .page-heading { align-items: flex-start; gap: 14px; flex-direction: column; }
  .search-toolbar { grid-template-columns: 1fr; }
  .results-table :deep(.el-table__header-wrapper) { display: none; }
  .entity-results button { grid-template-columns: 1fr auto; }
  .entity-frequency { grid-column: 1 / 2; }
}
</style>
