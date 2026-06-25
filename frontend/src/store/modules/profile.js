import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { getProfile, updateProfile, changePassword, uploadAvatar } from '@/api/modules/user';
import { ElMessage } from 'element-plus';

export const useProfileStore = defineStore('profile', () => {
  // 账号信息
  const username = ref('');
  const realName = ref('');
  const phone = ref('');
  const avatarUrl = ref('');
  // 画像信息
  const major = ref('计算机科学与技术');
  const education = ref('本科');
  const politicalStatus = ref('共青团员');
  const englishLevel = ref('CET-4');
  const targetCity = ref('杭州');
  const targetCategory = ref('综合管理');

  // 头像完整URL（后端返回 /uploads/... 需拼接 baseUrl）
  const apiBase = (import.meta.env.VITE_API_BASE || '/api').replace(/\/api$/, '');
  const avatarFullUrl = computed(() => {
    if (!avatarUrl.value) return '';
    if (avatarUrl.value.startsWith('http') || avatarUrl.value.startsWith('data:')) return avatarUrl.value;
    return apiBase + avatarUrl.value;
  });

  async function fetchProfile() {
    try {
      const data = await getProfile();
      if (data) {
        username.value = data.username || '';
        realName.value = data.realName || '';
        phone.value = data.phone || '';
        avatarUrl.value = data.avatarUrl || '';
        major.value = data.major || major.value;
        education.value = data.education || education.value;
        politicalStatus.value = data.politicalStatus || politicalStatus.value;
        englishLevel.value = data.englishLevel || englishLevel.value;
        targetCity.value = data.targetCity || targetCity.value;
        targetCategory.value = data.targetCategory || targetCategory.value;
      }
    } catch (e) {
      ElMessage.warning('获取个人画像失败，使用默认值');
      console.error('fetchProfile error:', e);
    }
  }

  // 保存账号信息（头像/姓名/手机号）
  async function saveAccount() {
    await updateProfile({
      realName: realName.value,
      phone: phone.value,
      avatarUrl: avatarUrl.value
    });
  }

  // 保存公考画像
  async function saveProfile() {
    await updateProfile({
      major: major.value,
      education: education.value,
      politicalStatus: politicalStatus.value,
      englishLevel: englishLevel.value,
      targetCity: targetCity.value,
      targetCategory: targetCategory.value
    });
  }

  // 修改密码
  async function savePassword(oldPassword, newPassword) {
    await changePassword({ oldPassword, newPassword });
  }

  // 上传头像
  async function uploadAvatarAction(file) {
    const data = await uploadAvatar(file);
    if (data && data.url) {
      avatarUrl.value = data.url;
    }
    return data;
  }

  function toRequest() {
    return {
      major: major.value,
      education: education.value,
      politicalStatus: politicalStatus.value,
      englishLevel: englishLevel.value,
      targetCity: targetCity.value,
      targetCategory: targetCategory.value
    };
  }

  return {
    username, realName, phone, avatarUrl, avatarFullUrl,
    major, education, politicalStatus, englishLevel, targetCity, targetCategory,
    fetchProfile, saveAccount, saveProfile, savePassword, uploadAvatarAction, toRequest
  };
});
