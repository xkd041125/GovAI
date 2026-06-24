<script setup>
import { ref, onMounted } from 'vue';
import { getSummary } from '@/api/modules/admin';

const loading = ref(true);
const summary = ref(null);

onMounted(async () => {
  try {
    summary.value = await getSummary();
  } catch (e) {
    // ignore
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div v-loading="loading">
    <el-row v-if="summary" :gutter="16">
      <el-col :span="6" v-for="item in [
        { label: '岗位数据', value: summary.positionCount, unit: '条', color: '#2563eb' },
        { label: '政策文档', value: summary.policyCount, unit: '份', color: '#39b38f' },
        { label: '题库数据', value: summary.questionCount, unit: '道', color: '#f59e0b' },
        { label: '用户数量', value: summary.userCount, unit: '人', color: '#8b5cf6' }
      ]" :key="item.label">
        <el-card shadow="never">
          <div style="color:#607084;font-size:14px">{{ item.label }}</div>
          <div style="font-size:32px;font-weight:700;margin-top:8px" :style="{color:item.color}">
            {{ item.value }}<small style="font-size:14px;color:#607084;margin-left:4px">{{ item.unit }}</small>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-card v-if="summary" shadow="never" style="margin-top:16px">
      <template #header><strong>向量化状态</strong></template>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-statistic title="总文档数" :value="summary.policyCount || 0" />
        </el-col>
        <el-col :span="8">
          <el-statistic title="已向量化" :value="summary.vectorizedCount || 0" />
        </el-col>
        <el-col :span="8">
          <el-statistic title="最近导入" :value="summary.lastImportTime || '-'" />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>
