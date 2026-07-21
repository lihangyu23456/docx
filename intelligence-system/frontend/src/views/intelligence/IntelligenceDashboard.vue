<template>
  <div class="dashboard-view">
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" color="#409EFF"><Document /></el-icon>
            <div class="stat-info">
              <span class="stat-value">{{ stats.totalRecords }}</span>
              <span class="stat-label">记录总数</span>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" color="#67C23A"><User /></el-icon>
            <div class="stat-info">
              <span class="stat-value">{{ stats.totalEntities }}</span>
              <span class="stat-label">实体总数</span>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" color="#E6A23C"><Connection /></el-icon>
            <div class="stat-info">
              <span class="stat-value">{{ stats.totalRelations }}</span>
              <span class="stat-label">关系总数</span>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" color="#F56C6C"><Picture /></el-icon>
            <div class="stat-info">
              <span class="stat-value">{{ stats.totalAttachments }}</span>
              <span class="stat-label">附件总数</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="search-card">
      <template #header>
        <div class="card-header">
          <span>情报检索</span>
        </div>
      </template>

      <div class="search-box">
        <el-input
          v-model="keyword"
          placeholder="输入关键词搜索（人名、地点、时间、事件等）"
          size="large"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button :icon="Search" @click="handleSearch" />
          </template>
        </el-input>

        <div class="search-tabs">
          <el-radio-group v-model="searchMode" size="small">
            <el-radio-button label="all">关键词搜索</el-radio-button>
            <el-radio-button label="entity">实体搜索</el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <div v-if="loading" class="loading-container">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>搜索中...</span>
      </div>

      <div v-else-if="searchResults.length > 0" class="results-container">
        <div class="results-count">找到 {{ searchResults.length }} 条相关情报</div>

        <el-table :data="searchResults" stripe highlight-current-row @row-click="goToDetail" style="width: 100%">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="人员" min-width="140">
            <template #default="{ row }">
              <template v-if="getDisplayPersons(row).length > 0">
                <el-tag
                  v-for="person in getDisplayPersons(row)"
                  :key="person"
                  :type="person === keyword ? 'danger' : 'primary'"
                  size="small"
                  effect="plain"
                  style="margin-right: 4px; cursor: pointer"
                  @click.stop="searchEntity(person)"
                >
                  {{ person }}
                </el-tag>
              </template>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="地点" width="130">
            <template #default="{ row }">
              <span :class="{ 'highlight-match': row.location && keyword && row.location.includes(keyword) }">
                {{ row.location || '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="130">
            <template #default="{ row }">
              <span :class="{ 'highlight-match': row.timeValue && keyword && row.timeValue.includes(keyword) }">
                {{ row.timeValue || '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="event" label="事件" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              <span :class="{ 'highlight-match': row.event && keyword && row.event.includes(keyword) }">
                {{ row.event || '-' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="附件" width="70" align="center">
            <template #default="{ row }">
              <span v-if="row.attachmentCount > 0" class="attachment-badge">
                <el-icon><Paperclip /></el-icon>
                {{ row.attachmentCount }}
              </span>
              <span v-else class="text-muted">0</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="center" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click.stop="goToDetail(row)">
                查看详情
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-empty v-else-if="hasSearched" description="未找到相关情报" />

      <div v-else class="welcome-section">
        <el-empty description="输入关键词（人名、地点、时间）开始搜索情报">
          <template #image>
            <el-icon size="80" color="#409EFF"><Search /></el-icon>
          </template>
        </el-empty>
      </div>
    </el-card>

    <el-card class="recent-card">
      <template #header>
        <div class="card-header">
          <span>最新情报记录</span>
          <el-button type="primary" size="small" @click="goToExtract">上传文档</el-button>
        </div>
      </template>

      <el-table :data="recentRecords" stripe @row-click="goToDetail" style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="sourceFile" label="文件名" min-width="180" show-overflow-tooltip />
        <el-table-column label="人员" min-width="130">
          <template #default="{ row }">
            <el-tag
              v-for="(person, idx) in (row.persons || []).slice(0, 5)"
              :key="idx"
              size="small"
              effect="plain"
              style="margin-right: 4px"
            >
              {{ person }}
            </el-tag>
            <span v-if="!row.persons || row.persons.length === 0">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="event" label="事件" min-width="200" show-overflow-tooltip />
        <el-table-column label="关联实体" width="120">
          <template #default="{ row }">
            <span v-if="row.relatedEntities && row.relatedEntities.length > 0">
              {{ row.relatedEntities.length }} 个实体
            </span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="附件" width="70" align="center">
          <template #default="{ row }">
            <span v-if="row.attachmentCount > 0">
              <el-icon><Paperclip /></el-icon>
              {{ row.attachmentCount }}
            </span>
            <span v-else class="text-muted">0</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="165">
          <template #default="{ row }">
            {{ formatDateTime(row.createdAt) }}
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Loading, Document, User, Connection, Picture, Paperclip } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '@/api/intelligence'

export default {
  name: 'IntelligenceDashboard',
  components: { Search, Loading, Document, User, Connection, Picture, Paperclip },
  setup() {
    const router = useRouter()
    const keyword = ref('')
    const searchMode = ref('all')
    const loading = ref(false)
    const hasSearched = ref(false)
    const searchResults = ref([])
    const recentRecords = ref([])
    const stats = ref({
      totalRecords: 0,
      totalEntities: 0,
      totalRelations: 0,
      totalAttachments: 0
    })

    const loadStats = async () => {
      try {
        const response = await api.getDashboardStats()
        if (response.success && response.data) {
          stats.value = response.data
        }
      } catch (e) {
        console.error('Failed to load stats:', e)
      }
    }

    const loadRecentRecords = async () => {
      try {
        const response = await api.getRecords()
        if (response.success) {
          recentRecords.value = (response.data || []).slice(0, 10)
        }
      } catch (e) {
        console.error('Failed to load recent records:', e)
      }
    }

    const handleSearch = async () => {
      if (!keyword.value.trim()) {
        ElMessage.warning('请输入搜索关键词')
        return
      }

      loading.value = true
      hasSearched.value = true

      try {
        const response = await api.search(keyword.value)
        if (response.success) {
          searchResults.value = response.data || []
        } else {
          searchResults.value = []
        }
      } catch (e) {
        ElMessage.error('搜索请求失败')
        searchResults.value = []
      } finally {
        loading.value = false
      }
    }

    const searchEntity = (entityName) => {
      keyword.value = entityName
      searchMode.value = 'all'
      handleSearch()
    }

    const goToDetail = (row) => {
      router.push(`/detail/${row.id}`)
    }

    const goToExtract = () => {
      router.push('/extract')
    }

    const entityTypeColor = (type) => {
      const map = { person: 'danger', location: 'success', time: 'warning', organization: 'info', event: '', country: 'danger' }
      return map[type] || ''
    }

    const formatDateTime = (val) => {
      if (!val) return '-'
      try {
        return new Date(val).toLocaleString('zh-CN', {
          year: 'numeric', month: '2-digit', day: '2-digit',
          hour: '2-digit', minute: '2-digit'
        })
      } catch {
        return val
      }
    }

    const getDisplayPersons = (row) => {
      if (row.persons && row.persons.length > 0) {
        return row.persons
      }
      if (row.relatedEntities && row.relatedEntities.length > 0) {
        return row.relatedEntities
          .filter(e => e.entityType === 'person')
          .map(e => e.entityName)
      }
      return []
    }

    onMounted(() => {
      loadStats()
      loadRecentRecords()
    })

    return {
      keyword,
      searchMode,
      loading,
      hasSearched,
      searchResults,
      recentRecords,
      stats,
      handleSearch,
      searchEntity,
      goToDetail,
      goToExtract,
      entityTypeColor,
      formatDateTime,
      getDisplayPersons
    }
  }
}
</script>

<style scoped>
.dashboard-view {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  text-align: center;
}

.stat-content {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 15px;
}

.stat-icon {
  font-size: 40px;
}

.stat-info {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.search-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-box {
  margin-bottom: 20px;
}

.search-tabs {
  margin-top: 15px;
}

.loading-container {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  color: #409EFF;
}

.loading-container .el-icon {
  margin-right: 10px;
  font-size: 24px;
}

.results-count {
  margin-bottom: 15px;
  color: #666;
  font-size: 14px;
}

.welcome-section {
  padding: 40px;
}

.recent-card .card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.text-muted {
  color: #c0c4cc;
}

.highlight-match {
  color: #f56c6c;
  font-weight: bold;
}

.attachment-badge {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 13px;
}
</style>
