<script setup>
import { ref, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { useProfileStore } from '@/store/modules/profile';
import { useUserStore } from '@/store/modules/user';
import { Camera, Lock } from '@element-plus/icons-vue';

const profileStore = useProfileStore();
const userStore = useUserStore();
const loading = ref(true);
const avatarUploading = ref(false);

// 头像上传（调用后端接口）
const avatarInput = ref(null);

// 密码表单
const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' });

onMounted(async () => {
  await profileStore.fetchProfile();
  loading.value = false;
});

function triggerAvatarUpload() {
  if (avatarUploading.value) return;
  avatarInput.value?.click();
}

async function handleAvatarChange(e) {
  const file = e.target.files[0];
  if (!file) return;
  e.target.value = '';
  // 校验
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件');
    return;
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 2MB');
    return;
  }
  // 调用后端上传接口
  avatarUploading.value = true;
  try {
    await profileStore.uploadAvatarAction(file);
    // 同步更新 userStore 头像
    if (userStore.userInfo) {
      userStore.userInfo.avatarUrl = profileStore.avatarUrl;
    }
    ElMessage.success('头像更换成功');
  } catch (err) {
    ElMessage.error(err.message || '头像上传失败');
  } finally {
    avatarUploading.value = false;
  }
}

async function handleSaveAccount() {
  // 手机号校验
  const phone = profileStore.phone;
  if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
    ElMessage.warning('手机号格式不正确（需为11位）');
    return;
  }
  try {
    await profileStore.saveAccount();
    // 同步更新 userStore 中的 realName（侧边栏显示）
    if (userStore.userInfo) {
      userStore.userInfo.realName = profileStore.realName;
    }
    ElMessage.success('账号信息更新成功');
  } catch (e) {
    ElMessage.error(e.message || '更新失败');
  }
}

async function handleSaveProfile() {
  try {
    await profileStore.saveProfile();
    ElMessage.success('画像更新成功');
  } catch (e) {
    ElMessage.error(e.message || '更新失败');
  }
}

async function handleChangePassword() {
  const { oldPassword, newPassword, confirmPassword } = pwdForm.value;
  if (!oldPassword || !newPassword) {
    ElMessage.warning('请填写完整');
    return;
  }
  if (newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位');
    return;
  }
  if (newPassword !== confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致');
    return;
  }
  try {
    await profileStore.savePassword(oldPassword, newPassword);
    ElMessage.success('密码修改成功');
    pwdForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' };
  } catch (e) {
    ElMessage.error(e.message || '密码修改失败');
  }
}
</script>

<template>
  <div class="profile-page" v-loading="loading">
    <!-- 账号信息卡片 -->
    <el-card shadow="never" class="section-card">
      <template #header><strong>账号信息</strong></template>
      <div class="account-row">
        <!-- 头像 -->
        <div class="avatar-area">
          <div class="avatar-box" v-loading="avatarUploading">
            <img v-if="profileStore.avatarFullUrl" :src="profileStore.avatarFullUrl" alt="头像" />
            <span v-else class="avatar-text">
              {{ (profileStore.realName || profileStore.username || '?').charAt(0) }}
            </span>
            <div class="avatar-mask" @click="triggerAvatarUpload">
              <el-icon><Camera /></el-icon>
              <span>更换</span>
            </div>
          </div>
          <input ref="avatarInput" type="file" accept="image/*" style="display:none" @change="handleAvatarChange" />
        </div>
        <!-- 表单 -->
        <el-form label-width="90px" style="flex:1;max-width:480px">
          <el-form-item label="用户名">
            <el-input :model-value="profileStore.username" disabled />
          </el-form-item>
          <el-form-item label="真实姓名">
            <el-input v-model="profileStore.realName" placeholder="请输入真实姓名" maxlength="50" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="profileStore.phone" placeholder="请输入11位手机号" maxlength="11" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSaveAccount">保存账号信息</el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-card>

    <!-- 修改密码卡片 -->
    <el-card shadow="never" class="section-card">
      <template #header>
        <strong><el-icon style="vertical-align:-2px"><Lock /></el-icon> 修改密码</strong>
      </template>
      <el-form label-width="90px" style="max-width:480px">
        <el-form-item label="旧密码">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-50位新密码" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleChangePassword">确认修改</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 公考画像卡片 -->
    <el-card shadow="never" class="section-card">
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
          <el-button type="primary" @click="handleSaveProfile">保存画像</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-width: 800px;
  margin: 0 auto;
}

.section-card {
  border-radius: var(--radius-md, 8px);
}

.account-row {
  display: flex;
  gap: 32px;
  align-items: flex-start;
}

/* ---- 头像区 ---- */
.avatar-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}
.avatar-box {
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  overflow: hidden;
  background: var(--cinnabar, #c0392b);
  cursor: pointer;
  flex-shrink: 0;
}
.avatar-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-text {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 40px;
  font-weight: 700;
  font-family: var(--font-display);
}
.avatar-mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.55);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #fff;
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.2s;
}
.avatar-mask .el-icon {
  font-size: 20px;
}
.avatar-box:hover .avatar-mask {
  opacity: 1;
}

@media (max-width: 600px) {
  .account-row {
    flex-direction: column;
    align-items: center;
  }
}
</style>
