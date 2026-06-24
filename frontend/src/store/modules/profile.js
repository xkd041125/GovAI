import { defineStore } from 'pinia';
import { ref } from 'vue';
import { getProfile, updateProfile } from '@/api/modules/user';
import { ElMessage } from 'element-plus';

export const useProfileStore = defineStore('profile', () => {
  const major = ref('计算机科学与技术');
  const education = ref('本科');
  const politicalStatus = ref('共青团员');
  const englishLevel = ref('CET-4');
  const targetCity = ref('杭州');
  const targetCategory = ref('综合管理');

  async function fetchProfile() {
    try {
      const data = await getProfile();
      if (data) {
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

  return { major, education, politicalStatus, englishLevel, targetCity, targetCategory, fetchProfile, saveProfile, toRequest };
});
