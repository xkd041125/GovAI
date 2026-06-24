<script setup>
import { ref, onMounted } from 'vue';
import * as adminApi from '@/api/modules/admin';
import { ElMessage, ElMessageBox } from 'element-plus';

const loading = ref(false);
const list = ref([]);
const total = ref(0);
const page = ref(1);
const dialogVisible = ref(false);
const isEdit = ref(false);
const form = ref({});

async function fetchData() {
  loading.value = true;
  try {
    const res = await adminApi.getPolicies({ page: page.value, size: 10 });
    list.value = res.records || res;
    total.value = res.total || 0;
  } finally { loading.value = false; }
}

function handleAdd() {
  isEdit.value = false;
  form.value = { category: '招录公告' };
  dialogVisible.value = true;
}

function handleEdit(row) {
  isEdit.value = true;
  form.value = { ...row };
  dialogVisible.value = true;
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定删除？', '确认');
    await adminApi.deletePolicy(row.id);
    ElMessage.success('已删除');
    fetchData();
  } catch (e) { /* */ }
}

async function handleSave() {
  try {
    if (isEdit.value) {
      await adminApi.updatePolicy(form.value.id, form.value);
    } else {
      await adminApi.createPolicy(form.value);
    }
    ElMessage.success(isEdit.value ? '已更新' : '已创建');
    dialogVisible.value = false;
    fetchData();
  } catch (e) { ElMessage.error('操作失败'); }
}

async function handleVectorize(row) {
  try {
    ElMessage.info('正在向量化...');
    await adminApi.vectorizeDoc(row.id);
    ElMessage.success('向量化完成');
    fetchData();
  } catch (e) { ElMessage.error('向量化失败'); }
}

async function handleVectorizeAll() {
  try {
    ElMessage.info('正在批量向量化...');
    await adminApi.vectorizeAll();
    ElMessage.success('批量向量化完成');
    fetchData();
  } catch (e) { ElMessage.error('批量向量化失败'); }
}

onMounted(fetchData);
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div style="display:flex;justify-content:space-between">
        <strong>政策文档管理</strong>
        <div>
          <el-button size="small" @click="handleVectorizeAll">全部向量化</el-button>
          <el-button type="primary" size="small" @click="handleAdd">新增文档</el-button>
        </div>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="title" label="标题" minWidth="200" />
      <el-table-column prop="source" label="来源" width="150" />
      <el-table-column prop="category" label="分类" width="100" />
      <el-table-column label="向量化状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.vectorStatus === 'PROCESSED' ? 'success' : row.vectorStatus === 'FAILED' ? 'danger' : 'info'">
            {{ row.vectorStatus === 'PROCESSED' ? '已完成' : row.vectorStatus === 'FAILED' ? '失败' : '待处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="publishTime" label="发布时间" width="120" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="handleVectorize(row)" :disabled="row.vectorStatus === 'PROCESSED'">向量化</el-button>
          <el-button size="small" @click="handleEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > 10" v-model:current-page="page" :total="total" :page-size="10" layout="prev,pager,next" @current-change="fetchData" style="margin-top:16px;justify-content:center" />
  </el-card>

  <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑文档' : '新增文档'" width="700px">
    <el-form :model="form" label-width="100px">
      <el-form-item label="标题"><el-input v-model="form.title" maxlength="300" /></el-form-item>
      <el-form-item label="来源"><el-input v-model="form.source" maxlength="200" /></el-form-item>
      <el-form-item label="分类"><el-input v-model="form.category" maxlength="50" /></el-form-item>
      <el-form-item label="内容"><el-input v-model="form.content" type="textarea" :rows="10" maxlength="50000" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>
</template>
