<script setup>
import { ref, computed, onMounted } from 'vue';
import { getWeekPlans, createPlan, updatePlan, deletePlan, markComplete, getStats } from '@/api/modules/studyPlan';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Check, Delete, Edit, Calendar, Clock } from '@element-plus/icons-vue';

const plans = ref([]);
const stats = ref({ totalPlans: 0, completedPlans: 0, pendingPlans: 0, completionRate: 0, streakDays: 0 });
const loading = ref(false);
const showDialog = ref(false);
const editingPlan = ref(null);

const weekDays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];
const planTypes = ['行测', '申论', '面试', '政策学习', '综合复习'];

const form = ref({
  planDate: new Date().toISOString().slice(0, 10),
  title: '',
  type: '行测',
  content: '',
  target: ''
});

// 按日期分组（日期倒序：越靠后的在上面）
const groupedPlans = computed(() => {
  const map = {};
  plans.value.forEach(p => {
    const d = p.planDate || '';
    if (!map[d]) map[d] = [];
    map[d].push(p);
  });
  // 转为数组并按日期倒序排列
  return Object.keys(map)
    .sort((a, b) => (a < b ? 1 : a > b ? -1 : 0))
    .map(date => ({ date, dayPlans: map[date] }));
});

async function loadData() {
  loading.value = true;
  try {
    const [planRes, statsRes] = await Promise.all([getWeekPlans(), getStats()]);
    plans.value = planRes;
    stats.value = statsRes;
  } catch (e) {
    ElMessage.error('加载数据失败');
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  editingPlan.value = null;
  form.value = {
    planDate: new Date().toISOString().slice(0, 10),
    title: '',
    type: '行测',
    content: '',
    target: ''
  };
  showDialog.value = true;
}

function openEdit(plan) {
  editingPlan.value = plan;
  form.value = {
    planDate: plan.planDate,
    title: plan.title,
    type: plan.type,
    content: plan.content || '',
    target: plan.target || ''
  };
  showDialog.value = true;
}

async function handleSave() {
  if (!form.value.title.trim()) { ElMessage.warning('请输入计划标题'); return; }
  try {
    if (editingPlan.value) {
      await updatePlan(editingPlan.value.id, form.value);
      ElMessage.success('计划已更新');
    } else {
      await createPlan(form.value);
      ElMessage.success('计划已创建');
    }
    showDialog.value = false;
    loadData();
  } catch (e) { ElMessage.error('保存失败'); }
}

async function handleDelete(id) {
  try {
    await ElMessageBox.confirm('确定删除该计划？', '确认', { type: 'warning' });
    await deletePlan(id);
    ElMessage.success('已删除');
    loadData();
  } catch (e) { /* cancelled */ }
}

async function handleComplete(plan) {
  try {
    await markComplete(plan.id, plan.target || '已完成');
    ElMessage.success('🎉 任务完成！');
    loadData();
  } catch (e) { ElMessage.error('操作失败'); }
}

function statusTag(status) {
  const map = { PENDING: 'info', IN_PROGRESS: 'warning', COMPLETED: 'success' };
  const text = { PENDING: '待完成', IN_PROGRESS: '进行中', COMPLETED: '已完成' };
  return { type: map[status] || 'info', text: text[status] || status };
}

function typeColor(type) {
  const map = { '行测': '#2563eb', '申论': '#39b38f', '面试': '#e67e22', '政策学习': '#8e44ad', '综合复习': '#607084' };
  return map[type] || '#607084';
}

onMounted(loadData);
</script>

<template>
  <div class="study-plan-page">
    <!-- 统计卡片 -->
    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-num">{{ stats.totalPlans }}</div>
        <div class="stat-label">总计划数</div>
      </div>
      <div class="stat-card done">
        <div class="stat-num">{{ stats.completedPlans }}</div>
        <div class="stat-label">已完成</div>
      </div>
      <div class="stat-card rate">
        <div class="stat-num">{{ stats.completionRate }}%</div>
        <div class="stat-label">完成率</div>
      </div>
      <div class="stat-card streak">
        <div class="stat-num">{{ stats.streakDays }}</div>
        <div class="stat-label">连续打卡(天)</div>
      </div>
    </div>

    <!-- 操作栏 -->
    <div class="toolbar">
      <h3>学习计划</h3>
      <el-button type="primary" :icon="Plus" @click="openCreate">新建计划</el-button>
    </div>

    <!-- 按日期分组列表 -->
    <div v-if="loading" style="text-align:center;padding:40px;color:#607084">加载中...</div>

    <div v-else-if="!groupedPlans.length" style="text-align:center;padding:60px;color:#a0b0c0">
      <el-icon :size="48"><Calendar /></el-icon>
      <p style="margin-top:12px">暂无学习计划，点击"新建计划"开始吧</p>
    </div>

    <div v-else v-for="group in groupedPlans" :key="group.date" class="day-group">
      <div class="day-header">
        <el-icon><Clock /></el-icon>
        <span>{{ group.date }}</span>
      </div>
      <div v-for="plan in group.dayPlans" :key="plan.id" class="plan-card" :class="{ completed: plan.status === 'COMPLETED' }">
        <div class="plan-left">
          <div class="plan-type-dot" :style="{ background: typeColor(plan.type) }"></div>
          <div class="plan-info">
            <div class="plan-title">{{ plan.title }}</div>
            <div class="plan-meta">
              <el-tag size="small" :type="statusTag(plan.status).type">{{ statusTag(plan.status).text }}</el-tag>
              <el-tag size="small" effect="plain">{{ plan.type }}</el-tag>
              <span v-if="plan.target" style="color:#607084;font-size:12px">目标：{{ plan.target }}</span>
              <span v-if="plan.actual" style="color:#39b38f;font-size:12px">完成：{{ plan.actual }}</span>
            </div>
            <div v-if="plan.content" class="plan-content">{{ plan.content }}</div>
          </div>
        </div>
        <div class="plan-actions">
          <el-button v-if="plan.status !== 'COMPLETED'" type="success" size="small" :icon="Check" circle @click="handleComplete(plan)" />
          <el-button size="small" :icon="Edit" circle @click="openEdit(plan)" />
          <el-button size="small" :icon="Delete" circle type="danger" @click="handleDelete(plan.id)" />
        </div>
      </div>
    </div>

    <!-- 新建/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="editingPlan ? '编辑计划' : '新建计划'" width="500px">
      <el-form label-width="80px">
        <el-form-item label="日期">
          <el-date-picker v-model="form.planDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width:100%">
            <el-option v-for="t in planTypes" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="如：行测专项训练 - 判断推理" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="3" placeholder="计划的具体内容..." />
        </el-form-item>
        <el-form-item label="目标">
          <el-input v-model="form.target" placeholder="如：30题 / 1篇 / 2小时" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.study-plan-page { max-width: 880px; margin: 0 auto; }

.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 24px; }
.stat-card {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-md);
  padding: 20px;
  text-align: center;
}
.stat-card.done { border-left: 3px solid var(--bamboo); }
.stat-card.rate { border-left: 3px solid var(--mineral); }
.stat-card.streak { border-left: 3px solid var(--gold); }
.stat-num { font-family: var(--font-display); font-size: 28px; font-weight: 900; color: var(--ink-700); }
.stat-label { font-size: 13px; color: var(--ink-300); margin-top: 4px; }

.toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.toolbar h3 { font-family: var(--font-display); font-size: 18px; }

.day-group { margin-bottom: 20px; }
.day-header {
  display: flex; align-items: center; gap: 8px;
  font-size: 14px; font-weight: 700; color: var(--ink-500);
  padding: 8px 12px; background: var(--paper-warm); border-radius: var(--radius-sm); margin-bottom: 8px;
}

.plan-card {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 16px;
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-md);
  margin-bottom: 8px;
  transition: all 0.2s;
}
.plan-card.completed { opacity: 0.6; }
.plan-card.completed .plan-title { text-decoration: line-through; }
.plan-left { display: flex; gap: 12px; flex: 1; }
.plan-type-dot {
  width: 8px; height: 8px; border-radius: 50%;
  margin-top: 6px; flex-shrink: 0;
}
.plan-info { flex: 1; }
.plan-title { font-weight: 600; font-size: 15px; margin-bottom: 6px; }
.plan-meta { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.plan-content { font-size: 13px; color: var(--ink-300); margin-top: 6px; }
.plan-actions { display: flex; gap: 6px; flex-shrink: 0; margin-left: 12px; }
</style>
