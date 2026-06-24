<script setup>
import { ref, onMounted, computed } from 'vue';
import { getAnalysisSummary } from '@/api/modules/position';
import VChart from 'vue-echarts';
import { use } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import { BarChart, LineChart } from 'echarts/charts';
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent } from 'echarts/components';

use([CanvasRenderer, BarChart, LineChart, GridComponent, TooltipComponent, LegendComponent, TitleComponent]);

const loading = ref(true);
const summary = ref(null);

const error = ref('');

onMounted(async () => {
  try {
    summary.value = await getAnalysisSummary();
  } catch (e) {
    error.value = '加载分析数据失败，请稍后重试';
    console.error('加载分析数据失败:', e);
  } finally {
    loading.value = false;
  }
});

const trendOption = computed(() => {
  if (!summary.value) return {};
  const byYear = summary.value.byYear || [];
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['招录人数', '报名人数', '平均进面分'] },
    xAxis: { type: 'category', data: byYear.map(d => d.year + '') },
    yAxis: [
      { type: 'value', name: '人数' },
      { type: 'value', name: '分数' }
    ],
    series: [
      { name: '招录人数', type: 'bar', data: byYear.map(d => d.recruitNum), itemStyle: { color: '#39b38f' } },
      { name: '报名人数', type: 'bar', data: byYear.map(d => d.applyNum), itemStyle: { color: '#2563eb' } },
      { name: '平均进面分', type: 'line', yAxisIndex: 1, data: byYear.map(d => d.entryScore), itemStyle: { color: '#f59e0b' } }
    ]
  };
});

const cityOption = computed(() => {
  if (!summary.value) return {};
  const byCity = summary.value.byCity || [];
  return {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: byCity.map(d => d.city) },
    yAxis: { type: 'value', name: '报录比' },
    series: [{
      name: '报录比', type: 'bar',
      data: byCity.map(d => d.ratio),
      itemStyle: {
        color: params => {
          const v = params.value;
          if (v > 120) return '#b42318';
          if (v > 80) return '#f59e0b';
          if (v > 50) return '#2563eb';
          return '#39b38f';
        }
      }
    }]
  };
});
</script>

<template>
  <div v-loading="loading">
    <template v-if="summary">
      <el-row :gutter="16" style="margin-bottom:16px">
        <el-col :span="16">
          <el-card shadow="never">
            <template #header><strong>年度招录趋势</strong></template>
            <v-chart :option="trendOption" style="height:360px" autoresize />
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never">
            <template #header><strong>竞争预测</strong></template>
            <p style="color:#607084">
              基于历年数据，预测2027年浙江省考总体招录人数将继续增长，热门岗位报录比可能突破100:1。建议考生关注新增岗位和冷门地区。
            </p>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never">
        <template #header><strong>城市竞争热度对比 (2026)</strong></template>
        <v-chart :option="cityOption" style="height:320px" autoresize />
      </el-card>
    </template>
  </div>
</template>
