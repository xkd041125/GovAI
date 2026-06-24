<script setup>
import { ref, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import { getDetail, getHistory, getPrediction } from '@/api/modules/position';
import { ElMessage } from 'element-plus';

const route = useRoute();
const position = ref(null);
const history = ref([]);
const prediction = ref(null);
const loading = ref(true);

onMounted(async () => {
  try {
    const id = route.params.id;
    const [posData, histData, predData] = await Promise.all([
      getDetail(id),
      getHistory(id),
      getPrediction(id)
    ]);
    position.value = posData;
    history.value = histData;
    prediction.value = predData;
  } catch (e) {
    ElMessage.error('加载岗位详情失败');
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div v-loading="loading">
    <template v-if="position">
      <el-card shadow="never" style="margin-bottom:16px">
        <template #header><strong>{{ position.name }}</strong></template>
        <p><strong>招录单位：</strong>{{ position.department }}</p>
        <p><strong>地区：</strong>{{ position.city }}</p>
        <p><strong>类别：</strong>{{ position.category }}</p>
        <p><strong>学历要求：</strong>{{ position.educationRequirement }}</p>
        <p><strong>专业要求：</strong>{{ position.majorRequirement }}</p>
        <p><strong>招录人数：</strong>{{ position.recruitNum }} 人</p>
        <p><strong>岗位描述：</strong>{{ position.description }}</p>
      </el-card>

      <el-card v-if="prediction" shadow="never" style="margin-bottom:16px">
        <template #header><strong>竞争预测</strong></template>
        <div style="font-size:42px;color:#2563eb;font-weight:700">{{ prediction.predictedRatio }}:1</div>
        <el-tag :type="prediction.level.includes('极高')||prediction.level.includes('高')?'danger':'warning'" size="large">
          {{ prediction.level }}
        </el-tag>
        <p style="margin-top:12px;color:#536174">{{ prediction.advice }}</p>
      </el-card>

      <el-card v-if="history.length" shadow="never">
        <template #header><strong>历年数据</strong></template>
        <el-table :data="history" stripe>
          <el-table-column prop="year" label="年份" />
          <el-table-column prop="applyNum" label="报名人数" />
          <el-table-column prop="recruitNum" label="招录人数" />
          <el-table-column prop="entryScore" label="进面分" />
          <el-table-column prop="ratio" label="报录比" />
        </el-table>
      </el-card>
    </template>
  </div>
</template>
