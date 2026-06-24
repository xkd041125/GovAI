import { positions } from '../data/sampleData.js';

const educationRank = {
  '专科': 1,
  '本科': 2,
  '硕士': 3,
  '博士': 4
};

function matchEducation(userEducation, requirement) {
  if (!requirement || requirement === '不限') return 100;
  if (requirement.includes('本科')) return (educationRank[userEducation] || 0) >= 2 ? 100 : 0;
  if (requirement.includes('硕士')) return (educationRank[userEducation] || 0) >= 3 ? 100 : 0;
  return 70;
}

function matchMajor(userMajor, requirements) {
  if (requirements.includes('不限')) return 75;
  if (requirements.includes(userMajor)) return 100;
  const computerWords = ['计算机', '软件', '网络', '数据', '信息'];
  const isComputerUser = computerWords.some((word) => userMajor.includes(word));
  const isComputerPosition = requirements.some((major) => computerWords.some((word) => major.includes(word)));
  return isComputerUser && isComputerPosition ? 82 : 0;
}

function matchPolitical(userStatus, requirement) {
  if (!requirement || requirement === '不限') return 100;
  if (requirement === userStatus) return 100;
  if (requirement.includes('党员') && userStatus.includes('党员')) return 100;
  return 0;
}

function matchEnglish(userEnglish, requirement) {
  if (!requirement || requirement === '不限') return 100;
  return userEnglish === requirement ? 100 : 0;
}

function competitionScore(position) {
  const ratio = position.applyNum / position.recruitNum;
  if (ratio <= 50) return 95;
  if (ratio <= 80) return 82;
  if (ratio <= 120) return 68;
  return 52;
}

export function recommendPositions(profile) {
  return positions
    .map((position) => {
      const majorScore = matchMajor(profile.major, position.majorRequirement);
      const educationScore = matchEducation(profile.education, position.educationRequirement);
      const politicalScore = matchPolitical(profile.politicalStatus, position.politicalRequirement);
      const englishScore = matchEnglish(profile.englishLevel, position.englishRequirement);
      const regionScore = profile.targetCity === position.city ? 100 : 65;
      const recruitScore = Math.min(100, 55 + position.recruitNum * 8);
      const hotScore = competitionScore(position);
      const blockedReasons = [];

      if (majorScore === 0) blockedReasons.push('专业要求不匹配');
      if (educationScore === 0) blockedReasons.push('学历要求不匹配');
      if (politicalScore === 0) blockedReasons.push('政治面貌要求不匹配');
      if (englishScore === 0) blockedReasons.push('英语等级要求不匹配');

      const eligible = blockedReasons.length === 0;
      const score = eligible
        ? Math.round(
            majorScore * 0.35 +
              educationScore * 0.18 +
              politicalScore * 0.1 +
              englishScore * 0.07 +
              regionScore * 0.14 +
              recruitScore * 0.08 +
              hotScore * 0.08
          )
        : Math.min(49, Math.round((majorScore + educationScore + politicalScore + englishScore) / 4));

      const ratio = Number((position.applyNum / position.recruitNum).toFixed(1));
      const risk = ratio > 120 ? '极高' : ratio > 80 ? '较高' : ratio > 50 ? '中等' : '较低';

      return {
        ...position,
        ratio,
        score,
        eligible,
        risk,
        reasons: eligible
          ? [
              `专业匹配度 ${majorScore} 分`,
              profile.targetCity === position.city ? '符合目标地区' : '地区不完全一致，可作为备选',
              `预计竞争风险${risk}`
            ]
          : blockedReasons
      };
    })
    .sort((a, b) => b.eligible - a.eligible || b.score - a.score);
}

export function predictCompetition(positionId) {
  const position = positions.find((item) => item.id === Number(positionId));
  if (!position) return null;

  const predictedApplyNum = Math.round(position.applyNum * 1.08 + position.recruitNum * 4);
  const predictedRatio = Number((predictedApplyNum / position.recruitNum).toFixed(1));
  const level = predictedRatio > 120 ? '极高竞争' : predictedRatio > 80 ? '高竞争' : predictedRatio > 50 ? '中等竞争' : '低竞争';

  return {
    positionId: position.id,
    positionName: position.name,
    predictedApplyNum,
    predictedRatio,
    level,
    advice: predictedRatio > 100
      ? '建议谨慎报考，并准备 2 到 3 个备选岗位。'
      : '竞争压力相对可控，可结合专业匹配度重点考虑。'
  };
}
