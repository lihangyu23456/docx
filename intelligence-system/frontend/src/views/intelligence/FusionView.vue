<template>
  <div class="fusion-view">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>情报融合</span>
        </div>
      </template>

      <el-alert
        title="融合接口预留"
        type="info"
        description="此接口供第三方集成，用于将同一人名、地名或时间的情报进行融合分析。"
        :closable="false"
        show-icon
      />

      <div class="fusion-form">
        <el-form :model="fusionForm" label-width="120px">
          <el-form-item label="融合类型">
            <el-select v-model="fusionForm.entityType" placeholder="请选择融合类型">
              <el-option label="按人名融合" value="person" />
              <el-option label="按地名融合" value="location" />
              <el-option label="按时间融合" value="time" />
            </el-select>
          </el-form-item>

          <el-form-item label="实体值">
            <el-input v-model="fusionForm.entityValue" placeholder="请输入实体名称" />
          </el-form-item>

          <el-form-item label="关联记录">
            <el-select
              v-model="fusionForm.recordIds"
              multiple
              placeholder="请选择要融合的情报记录"
            >
              <el-option
                v-for="record in availableRecords"
                :key="record.id"
                :label="record.sourceFile"
                :value="record.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="handleFusion">发起融合</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-divider />

      <div v-if="fusionResult" class="fusion-result">
        <h3>融合结果</h3>
        <pre>{{ JSON.stringify(fusionResult, null, 2) }}</pre>
      </div>

      <div class="api-docs">
        <h3>融合API接口文档</h3>
        <el-card shadow="never">
          <h4>请求地址</h4>
          <code>POST /api/intelligence/fusion</code>

          <h4>请求参数</h4>
          <pre>
{
  "entityType": "person | location | time",
  "entityValue": "实体名称",
  "recordIds": [1, 2, 3]
}
          </pre>

          <h4>响应格式</h4>
          <pre>
{
  "success": true,
  "data": {
    "fusionId": "xxx",
    "entityType": "person",
    "entityValue": "张三",
    "mergedRecords": [...],
    "summary": "..."
  }
}
          </pre>
        </el-card>
      </div>
    </el-card>
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/api/intelligence'

export default {
  name: 'FusionView',
  setup() {
    const fusionForm = ref({
      entityType: '',
      entityValue: '',
      recordIds: []
    })

    const availableRecords = ref([])
    const fusionResult = ref(null)

    const loadRecords = async () => {
      try {
        const response = await api.getRecords()
        if (response.success) {
          availableRecords.value = response.data || []
        }
      } catch (e) {
        console.error('Failed to load records:', e)
      }
    }

    const handleFusion = async () => {
      if (!fusionForm.value.entityType || !fusionForm.value.entityValue) {
        ElMessage.warning('请填写完整的融合信息')
        return
      }

      try {
        const response = await api.fusion({
          entityType: fusionForm.value.entityType,
          entityValue: fusionForm.value.entityValue,
          recordIds: fusionForm.value.recordIds
        })

        if (response.success) {
          fusionResult.value = response.data
          ElMessage.success('融合请求已提交')
        } else {
          ElMessage.info(response.message || '融合功能由第三方实现')
        }
      } catch (e) {
        ElMessage.info('融合接口预留中，请等待第三方实现')
      }
    }

    onMounted(() => {
      loadRecords()
    })

    return {
      fusionForm,
      availableRecords,
      fusionResult,
      handleFusion
    }
  }
}
</script>

<style scoped>
.fusion-view {
  max-width: 900px;
  margin: 0 auto;
}

.card-header {
  font-size: 18px;
  font-weight: bold;
}

.fusion-form {
  margin-top: 20px;
  max-width: 500px;
}

.fusion-result {
  margin-top: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.fusion-result h3 {
  margin-bottom: 10px;
}

.fusion-result pre {
  background-color: #fff;
  padding: 10px;
  border-radius: 4px;
  overflow-x: auto;
}

.api-docs {
  margin-top: 30px;
}

.api-docs h3 {
  margin-bottom: 15px;
}

.api-docs h4 {
  margin-top: 15px;
  margin-bottom: 8px;
  color: #666;
}

.api-docs code {
  display: block;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
  font-family: monospace;
}

.api-docs pre {
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
  overflow-x: auto;
  font-family: monospace;
  font-size: 13px;
}
</style>
