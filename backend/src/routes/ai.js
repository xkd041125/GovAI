import { Router } from 'express';
import { answerQuestion, evaluateInterview } from '../services/ragService.js';

export const aiRouter = Router();

const interviewQuestions = [
  '基层数字化系统上线后，部分群众不会使用线上服务窗口，你会如何处理？',
  '领导安排你负责一次跨部门数据共享协调会，但各部门积极性不高，你怎么办？',
  '有人认为公务员工作稳定但缺乏创新，请结合岗位谈谈你的理解。'
];

aiRouter.post('/chat', (req, res) => {
  res.json(answerQuestion(req.body.question));
});

aiRouter.post('/interview/question', (req, res) => {
  const index = Math.floor(Math.random() * interviewQuestions.length);
  res.json({
    positionName: req.body.positionName || '综合管理岗位',
    question: interviewQuestions[index],
    tips: ['先表明态度', '分析原因和影响', '提出分步骤措施', '最后形成反馈闭环']
  });
});

aiRouter.post('/interview/evaluate', (req, res) => {
  res.json(evaluateInterview(req.body));
});
