import { Router } from 'express';
import { positions, questions, userProfile, wrongQuestions } from '../data/sampleData.js';

export const dashboardRouter = Router();

dashboardRouter.get('/overview', (req, res) => {
  res.json({
    profile: userProfile,
    stats: [
      { label: '可推荐岗位', value: positions.length, unit: '个' },
      { label: '题库样题', value: questions.length, unit: '道' },
      { label: '错题记录', value: wrongQuestions.length, unit: '条' },
      { label: '备考天数', value: userProfile.studyDays, unit: '天' }
    ],
    tasks: [
      '完成 20 道判断推理专项练习',
      '复盘 1 道结构化面试题',
      '查看杭州地区岗位竞争趋势',
      '补充个人报考条件信息'
    ]
  });
});
