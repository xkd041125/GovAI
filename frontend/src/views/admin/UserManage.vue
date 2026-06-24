<script setup>
import { ref, onMounted } from 'vue';
import * as adminApi from '@/api/modules/admin';
import { ElMessage } from 'element-plus';

const loading = ref(false);
const list = ref([]);
const total = ref(0);
const page = ref(1);

const columns = [
  { prop: 'username', label: '用户名', width: 120 },
  { prop: 'realName', label: '真实姓名', width: 100 },
  { prop: 'major', label: '专业', width: 140 },
  { prop: 'education', label: '学历', width: 80 },
  { prop: 'targetCity', label: '意向地区', width: 100 },
  { prop: 'role', label: '角色', width: 80 }
];

async function fetchData() {
  loading.value = true;
  try {
    const res = await adminApi.getUsers({ page: page.value, size: 10 });
    list.value = res.records || res;
    total.value = res.total || 0;
  } finally { loading.value = false; }
}

async function toggleRole(row) {
  const newRole = row.role === 'ADMIN' ? 'USER' : 'ADMIN';
  try {
    await adminApi.updateUserRole(row.id, newRole);
    row.role = newRole;
    ElMessage.success('角色已更新');
  } catch (e) {
    ElMessage.error('更新失败');
  }
}

onMounted(fetchData);
</script>

<template>
  <el-card shadow="never">
    <template #header><strong>用户管理</strong></template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column v-for="col in columns" :key="col.prop" v-bind="col" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :type="row.role === 'ADMIN' ? 'warning' : 'primary'" @click="toggleRole(row)">
            {{ row.role === 'ADMIN' ? '取消管理员' : '设为管理员' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > 10" v-model:current-page="page" :total="total" :page-size="10" layout="prev,pager,next" @current-change="fetchData" style="margin-top:16px;justify-content:center" />
  </el-card>
</template>
