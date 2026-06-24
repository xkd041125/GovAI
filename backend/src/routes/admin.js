import { Router } from 'express';
import { policies, positions, questions } from '../data/sampleData.js';

export const adminRouter = Router();

adminRouter.get('/summary', (req, res) => {
  res.json({
    positionCount: positions.length,
    policyCount: policies.length,
    questionCount: questions.length,
    vectorizedCount: policies.length,
    lastImportTime: '2026-06-24 10:30'
  });
});
