<script setup>
import { ref, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { useProfileStore } from '@/store/modules/profile';

const profileStore = useProfileStore();
const loading = ref(true);

onMounted(async () => {
  await profileStore.fetchProfile();
  loading.value = false;
});

async function handleSave() {
  try {
    await profileStore.saveProfile();
    ElMessage.success('画像更新成功');
  } catch (e) {
    ElMessage.error(e.message || '更新失败');
  }
}
</script>

<template>
  <el-card shadow="never" v-loading="loading">
    <template #header><strong>个人报考画像</strong></template>
    <el-form label-width="100px" style="max-width:600px">
      <el-form-item label="专业">
        <el-input v-model="profileStore.major" placeholder="如：计算机科学与技术" />
      </el-form-item>
      <el-form-item label="学历">
        <el-select v-model="profileStore.education" style="width:100%">
          <el-option label="专科" value="专科" />
          <el-option label="本科" value="本科" />
          <el-option label="硕士" value="硕士" />
          <el-option label="博士" value="博士" />
        </el-select>
      </el-form-item>
      <el-form-item label="政治面貌">
        <el-select v-model="profileStore.politicalStatus" style="width:100%">
          <el-option label="中共党员" value="中共党员" />
          <el-option label="中共预备党员" value="中共预备党员" />
          <el-option label="共青团员" value="共青团员" />
          <el-option label="群众" value="群众" />
        </el-select>
      </el-form-item>
      <el-form-item label="英语等级">
        <el-select v-model="profileStore.englishLevel" style="width:100%">
          <el-option label="CET-4" value="CET-4" />
          <el-option label="CET-6" value="CET-6" />
          <el-option label="无" value="无" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向地区">
        <el-select v-model="profileStore.targetCity" style="width:100%">
          <el-option label="杭州" value="杭州" />
          <el-option label="宁波" value="宁波" />
          <el-option label="温州" value="温州" />
          <el-option label="绍兴" value="绍兴" />
          <el-option label="金华" value="金华" />
          <el-option label="嘉兴" value="嘉兴" />
          <el-option label="台州" value="台州" />
          <el-option label="湖州" value="湖州" />
          <el-option label="衢州" value="衢州" />
        </el-select>
      </el-form-item>
      <el-form-item label="目标类别">
        <el-select v-model="profileStore.targetCategory" style="width:100%">
          <el-option label="综合管理" value="综合管理" />
          <el-option label="行政执法" value="行政执法" />
          <el-option label="公安技术" value="公安技术" />
          <el-option label="财政税务" value="财政税务" />
          <el-option label="统计分析" value="统计分析" />
          <el-option label="基层治理" value="基层治理" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSave">保存画像</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>
