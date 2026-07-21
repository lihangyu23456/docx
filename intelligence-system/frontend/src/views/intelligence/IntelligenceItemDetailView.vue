<template>
  <div class="item-detail-page" v-loading="loading">
    <div class="detail-actions">
      <el-button text @click="router.back()"><el-icon><ArrowLeft /></el-icon>返回检索</el-button>
      <el-button v-if="detail" text @click="openDocument">查看所属文档</el-button>
    </div>

    <template v-if="detail">
      <header class="intelligence-header">
        <div class="header-meta">
          <span>情报项 #{{ detail.id }}</span>
          <span>{{ detail.sourceFile }}</span>
          <el-tag size="small" effect="plain">{{ detail.documentType || 'DOCX' }}</el-tag>
          <span v-if="detail.sourceLocator">来源：{{ detail.sourceLocator }}</span>
        </div>
        <h1>{{ detail.summary || detail.event || '未生成情报摘要' }}</h1>
        <p>{{ detail.eventDetail || detail.event }}</p>
      </header>

      <section class="fact-band" aria-label="结构化关键情报">
        <div class="fact-cell">
          <span class="fact-label"><el-icon><User /></el-icon>人物 / 主体</span>
          <div class="fact-tags">
            <el-tag v-for="person in detail.persons" :key="person" size="small">{{ person }}</el-tag>
            <el-tag
              v-for="entity in principalEntities"
              :key="`${entity.type}-${entity.name}`"
              size="small"
              type="info"
              effect="plain"
            >{{ entity.name }}</el-tag>
            <span v-if="!detail.persons?.length && !principalEntities.length">未识别</span>
          </div>
        </div>
        <div class="fact-cell">
          <span class="fact-label"><el-icon><Calendar /></el-icon>时间</span>
          <strong>{{ detail.timeValue || '未识别' }}</strong>
        </div>
        <div class="fact-cell">
          <span class="fact-label"><el-icon><Location /></el-icon>地点</span>
          <strong>{{ detail.location || '未识别' }}</strong>
        </div>
        <div class="fact-cell event-cell">
          <span class="fact-label"><el-icon><Document /></el-icon>事件</span>
          <strong>{{ detail.event || '未识别' }}</strong>
        </div>
      </section>

      <div class="detail-grid">
        <main>
          <section class="content-section">
            <div class="section-title"><h2>情报证据</h2><span>抽取依据</span></div>
            <p class="evidence-copy">{{ detail.evidence || detail.eventDetail || '没有保存对应的原文证据。' }}</p>
          </section>

          <section v-if="detail.attachments?.length" class="content-section">
            <div class="section-title"><h2>关联附件</h2><span>{{ detail.attachments.length }} 项</span></div>
            <div class="attachments-list">
              <article v-for="attachment in detail.attachments" :key="attachment.id" class="attachment-block">
                <div class="attachment-heading">
                  <div>
                    <el-tag size="small" :type="attachment.type === 'image' ? 'success' : 'warning'">
                      {{ attachment.type === 'image' ? '图片' : '表格' }}
                    </el-tag>
                    <strong>{{ attachment.fileName }}</strong>
                  </div>
                  <span>{{ attachment.sourceLocator || '文档附件' }} · 关联：{{ attachment.relatedEntity || '本条情报' }}</span>
                </div>
                <img
                  v-if="attachment.type === 'image'"
                  :src="attachment.fileUrl"
                  :alt="attachment.relatedEntity || '情报关联图片'"
                  class="attachment-image"
                />
                <el-table
                  v-else-if="tableData[attachment.id]"
                  :data="tableData[attachment.id].rows"
                  border
                  max-height="420"
                  class="csv-table"
                >
                  <el-table-column
                    v-for="(heading, index) in tableData[attachment.id].headings"
                    :key="`${attachment.id}-${index}`"
                    :prop="String(index)"
                    :label="heading || `第 ${index + 1} 列`"
                    min-width="140"
                  />
                </el-table>
                <el-alert v-else-if="attachment.type === 'table'" type="info" :closable="false" title="正在解析表格" />
              </article>
            </div>
          </section>
        </main>

        <aside>
          <section class="entity-panel">
            <div class="section-title"><h2>相关实体</h2><span>{{ detail.relatedEntities?.length || 0 }}</span></div>
            <div v-if="detail.relatedEntities?.length" class="entity-index">
              <div v-for="entity in detail.relatedEntities" :key="`${entity.type}-${entity.name}`">
                <span>{{ entityTypeLabel(entity.type) }}</span>
                <strong>{{ entity.name }}</strong>
              </div>
            </div>
            <el-empty v-else :image-size="48" description="没有相关实体" />
          </section>
        </aside>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="没有找到该情报项" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Calendar, Document, Location, User } from '@element-plus/icons-vue'
import Papa from 'papaparse'
import api from '@/api/intelligence'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const detail = ref(null)
const tableData = reactive({})

const principalEntities = computed(() =>
  (detail.value?.relatedEntities || []).filter(entity => ['country', 'organization'].includes(entity.type))
)

async function loadDetail() {
  loading.value = true
  try {
    const response = await api.getItemDetail(route.params.id)
    if (!response.success) throw new Error(response.message || '加载失败')
    detail.value = response.data
    loadTables(response.data.attachments || [])
  } catch (error) {
    ElMessage.error(error.message || '加载情报详情失败')
  } finally {
    loading.value = false
  }
}

function loadTables(attachments) {
  attachments.filter(item => item.type === 'table').forEach(attachment => {
    Papa.parse(attachment.fileUrl, {
      download: true,
      skipEmptyLines: true,
      complete: result => {
        const rows = result.data || []
        if (!rows.length) return
        const headings = rows[0].map(value => String(value || ''))
        tableData[attachment.id] = {
          headings,
          rows: rows.slice(1).map(row => Object.fromEntries(row.map((value, index) => [String(index), value])))
        }
      },
      error: () => ElMessage.warning(`表格 ${attachment.fileName} 解析失败`)
    })
  })
}

function openDocument() {
  router.push(`/detail/${detail.value.recordId}`)
}

function entityTypeLabel(type) {
  return { person: '人物', location: '地点', time: '时间', country: '国家', organization: '组织' }[type] || type
}

onMounted(loadDetail)
</script>

<style scoped>
.item-detail-page { max-width: 1380px; min-height: 420px; margin: 0 auto; }
.detail-actions { height: 40px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.intelligence-header { padding: 24px 0 22px; border-bottom: 1px solid #d9dee5; }
.header-meta { display: flex; gap: 14px; color: #758092; font-size: 12px; }
.intelligence-header h1 { max-width: 980px; margin: 12px 0 8px; color: #172033; font-size: 28px; line-height: 1.35; letter-spacing: 0; }
.intelligence-header p { max-width: 1040px; margin: 0; color: #556070; font-size: 15px; line-height: 1.75; }
.fact-band { display: grid; grid-template-columns: 1.2fr 1fr 1fr 1.8fr; background: #fff; border-bottom: 1px solid #d9dee5; }
.fact-cell { min-height: 112px; padding: 18px; border-right: 1px solid #e5e8ec; }
.fact-cell:last-child { border-right: 0; }
.fact-label { display: flex; align-items: center; gap: 6px; margin-bottom: 12px; color: #758092; font-size: 12px; }
.fact-cell strong { color: #202a3b; font-size: 14px; line-height: 1.55; }
.fact-tags { display: flex; flex-wrap: wrap; gap: 5px; color: #6b7280; font-size: 13px; }
.detail-grid { display: grid; grid-template-columns: minmax(0, 1fr) 300px; gap: 34px; padding-top: 30px; }
.content-section { margin-bottom: 34px; }
.section-title { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
.section-title h2 { margin: 0; color: #202a3b; font-size: 17px; letter-spacing: 0; }
.section-title span { color: #8a94a3; font-size: 12px; }
.evidence-copy { margin: 0; padding: 18px; background: #fff; border-left: 3px solid #2774a6; color: #374151; line-height: 1.85; white-space: pre-wrap; }
.entity-panel { padding-left: 22px; border-left: 1px solid #d9dee5; }
.entity-index > div { display: grid; grid-template-columns: 64px 1fr; gap: 10px; padding: 10px 0; border-bottom: 1px solid #e6e9ed; }
.entity-index span { color: #8a94a3; font-size: 12px; }
.entity-index strong { color: #374151; font-size: 13px; }
.attachments-list { display: grid; gap: 20px; }
.attachment-block { padding: 16px; background: #fff; border: 1px solid #dfe3e8; border-radius: 6px; }
.attachment-heading { display: flex; justify-content: space-between; align-items: center; gap: 16px; margin-bottom: 14px; }
.attachment-heading > div { display: flex; align-items: center; gap: 9px; }
.attachment-heading strong { color: #374151; font-size: 13px; word-break: break-all; }
.attachment-heading > span { color: #8a94a3; font-size: 12px; }
.attachment-image { display: block; max-width: 100%; max-height: 620px; margin: 0 auto; object-fit: contain; }
.csv-table { width: 100%; }
@media (max-width: 900px) {
  .fact-band { grid-template-columns: 1fr 1fr; }
  .fact-cell:nth-child(2) { border-right: 0; }
  .fact-cell:nth-child(-n+2) { border-bottom: 1px solid #e5e8ec; }
  .detail-grid { grid-template-columns: 1fr; }
  .entity-panel { padding-left: 0; border-left: 0; }
}
@media (max-width: 560px) {
  .fact-band { grid-template-columns: 1fr; }
  .fact-cell { border-right: 0; border-bottom: 1px solid #e5e8ec; }
  .intelligence-header h1 { font-size: 22px; }
  .attachment-heading { align-items: flex-start; flex-direction: column; }
}
</style>
