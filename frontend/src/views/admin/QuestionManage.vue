<script setup>
import { ref, reactive, onMounted } from 'vue';
import * as adminApi from '@/api/modules/admin';
import { ElMessage, ElMessageBox } from 'element-plus';

const questionRules = reactive({
  type: [{ required: true, message: '选择题型', trigger: 'change' }],
  title: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  optionA: [{ required: true, message: '请输入A选项', trigger: 'blur' }],
  optionB: [{ required: true, message: '请输入B选项', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入正确答案', trigger: 'blur' }],
});

const loading = ref(false);
const list = ref([]);
const total = ref(0);
const page = ref(1);
const dialogVisible = ref(false);
const isEdit = ref(false);
const form = ref({});

const columns = [
  { prop: 'type', label: '题型', width: 100 },
  { prop: 'title', label: '题干', minWidth: 250 },
  { prop: 'answer', label: '答案', width: 80 },
  { prop: 'difficulty', label: '难度', width: 80 }
];

async function fetchData() {
  loading.value = true;
  try {
    const res = await adminApi.getQuestions({ page: page.value, size: 10 });
    list.value = res.records || res;
    total.value = res.total || 0;
  } finally { loading.value = false; }
}

function handleAdd() {
  isEdit.value = false;
  form.value = { type: '言语理解', difficulty: 1 };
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
    await adminApi.deleteQuestion(row.id);
    ElMessage.success('已删除');
    fetchData();
  } catch (e) { /* */ }
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  try {
    if (isEdit.value) {
      await adminApi.updateQuestion(form.value.id, form.value);
    } else {
      await adminApi.createQuestion(form.value);
    }
    ElMessage.success(isEdit.value ? '已更新' : '已创建');
    dialogVisible.value = false;
    fetchData();
  } catch (e) { ElMessage.error('操作失败'); }
}

onMounted(fetchData);
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div style="display:flex;justify-content:space-between">
        <strong>题库管理</strong>
        <el-button type="primary" size="small" @click="handleAdd">新增题目</el-button>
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

  <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑题目' : '新增题目'" width="600px">
    <el-form ref="formRef" :model="form" :rules="questionRules" label-width="100px">
      <el-form-item label="题型" prop="type"><el-select v-model="form.type"><el-option v-for="t in ['言语理解','判断推理','数量关系','资料分析','常识判断']" :key="t" :label="t" :value="t" /></el-select></el-form-item>
      <el-form-item label="题干" prop="title"><el-input v-model="form.title" type="textarea" :rows="3" maxlength="2000" /></el-form-item>
      <el-form-item label="A选项" prop="optionA"><el-input v-model="form.optionA" maxlength="500" /></el-form-item>
      <el-form-item label="B选项" prop="optionB"><el-input v-model="form.optionB" maxlength="500" /></el-form-item>
      <el-form-item label="C选项"><el-input v-model="form.optionC" maxlength="500" /></el-form-item>
      <el-form-item label="D选项"><el-input v-model="form.optionD" maxlength="500" /></el-form-item>
      <el-form-item label="正确答案" prop="answer"><el-input v-model="form.answer" maxlength="100" /></el-form-item>
      <el-form-item label="解析"><el-input v-model="form.analysis" type="textarea" maxlength="2000" /></el-form-item>
      <el-form-item label="难度"><el-input-number v-model="form.difficulty" :min="1" :max="3" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>
</template>
