<script setup>
import { ref, reactive, onMounted } from 'vue';
import * as adminApi from '@/api/modules/admin';
import { ElMessage, ElMessageBox } from 'element-plus';

const rules = reactive({
  positionName: [{ required: true, message: '请输入岗位名称', trigger: 'blur' }],
  department: [{ required: true, message: '请输入招录单位', trigger: 'blur' }],
  city: [{ required: true, message: '请输入地区', trigger: 'blur' }],
  category: [{ required: true, message: '请输入类别', trigger: 'blur' }],
});

const loading = ref(false);
const list = ref([]);
const total = ref(0);
const page = ref(1);
const dialogVisible = ref(false);
const isEdit = ref(false);
const form = ref({});
const formRef = ref(null);

const columns = [
  { prop: 'year', label: '年份', width: 80 },
  { prop: 'positionName', label: '岗位名称', minWidth: 180 },
  { prop: 'department', label: '招录单位', minWidth: 150 },
  { prop: 'city', label: '地区', width: 80 },
  { prop: 'category', label: '类别', width: 100 },
  { prop: 'recruitNum', label: '招录人数', width: 90 }
];

async function fetchData() {
  loading.value = true;
  try {
    const res = await adminApi.getPositions({ page: page.value, size: 10 });
    list.value = res.records || res;
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
}

function handleAdd() {
  isEdit.value = false;
  form.value = { year: 2026, city: '杭州', category: '综合管理', recruitNum: 1, isActive: 1 };
  dialogVisible.value = true;
}

function handleEdit(row) {
  isEdit.value = true;
  form.value = { ...row };
  dialogVisible.value = true;
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定删除该岗位？', '确认');
    await adminApi.deletePosition(row.id);
    ElMessage.success('已删除');
    fetchData();
  } catch (e) { /* */ }
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  try {
    if (isEdit.value) {
      await adminApi.updatePosition(form.value.id, form.value);
    } else {
      await adminApi.createPosition(form.value);
    }
    ElMessage.success(isEdit.value ? '已更新' : '已创建');
    dialogVisible.value = false;
    fetchData();
  } catch (e) {
    ElMessage.error('操作失败');
  }
}

onMounted(fetchData);
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div style="display:flex;justify-content:space-between">
        <strong>岗位管理</strong>
        <el-button type="primary" size="small" @click="handleAdd">新增岗位</el-button>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column v-for="col in columns" :key="col.prop" v-bind="col" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="handleEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > 10" v-model:current-page="page" :total="total" :page-size="10" layout="prev,pager,next" @current-change="fetchData" style="margin-top:16px;justify-content:center" />
  </el-card>

  <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑岗位' : '新增岗位'" width="600px">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="岗位名称" prop="positionName"><el-input v-model="form.positionName" maxlength="200" /></el-form-item>
      <el-form-item label="招录单位" prop="department"><el-input v-model="form.department" maxlength="200" /></el-form-item>
      <el-form-item label="地区" prop="city"><el-input v-model="form.city" maxlength="50" /></el-form-item>
      <el-form-item label="类别" prop="category"><el-input v-model="form.category" maxlength="50" /></el-form-item>
      <el-form-item label="学历要求"><el-input v-model="form.educationRequirement" maxlength="100" /></el-form-item>
      <el-form-item label="专业要求"><el-input v-model="form.majorRequirement" maxlength="500" /></el-form-item>
      <el-form-item label="招录人数"><el-input-number v-model="form.recruitNum" :min="1" /></el-form-item>
      <el-form-item label="岗位描述"><el-input v-model="form.description" type="textarea" maxlength="2000" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>
</template>
