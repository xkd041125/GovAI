import { Router } from 'express';
import { history, positions, userProfile } from '../data/sampleData.js';
import { predictCompetition, recommendPositions } from '../services/recommendationService.js';

export const positionsRouter = Router();

positionsRouter.get('/', (req, res) => {
  const { city, keyword } = req.query;
  const list = positions.filter((position) => {
    const cityMatch = !city || position.city === city;
    const keywordMatch = !keyword || `${position.name}${position.department}${position.majorRequirement.join(',')}`.includes(keyword);
    return cityMatch && keywordMatch;
  });
  res.json(list);
});

positionsRouter.post('/recommend', (req, res) => {
  const profile = { ...userProfile, ...req.body };
  res.json({
    profile,
    list: recommendPositions(profile)
  });
});

positionsRouter.get('/analysis/summary', (req, res) => {
  const byYear = Object.values(
    history.reduce((acc, item) => {
      acc[item.year] ||= { year: item.year, positionCount: 0, recruitNum: 0, applyNum: 0, entryScore: 0, rows: 0 };
      acc[item.year].positionCount += item.positionCount;
      acc[item.year].recruitNum += item.recruitNum;
      acc[item.year].applyNum += item.applyNum;
      acc[item.year].entryScore += item.entryScore;
      acc[item.year].rows += 1;
      return acc;
    }, {})
  ).map((item) => ({
    ...item,
    ratio: Number((item.applyNum / item.recruitNum).toFixed(1)),
    entryScore: Number((item.entryScore / item.rows).toFixed(1))
  }));

  const byCity = history.filter((item) => item.year === 2026).map((item) => ({
    city: item.city,
    positionCount: item.positionCount,
    recruitNum: item.recruitNum,
    ratio: Number((item.applyNum / item.recruitNum).toFixed(1)),
    entryScore: item.entryScore
  }));

  res.json({ byYear, byCity });
});

positionsRouter.get('/:id/prediction', (req, res) => {
  const result = predictCompetition(req.params.id);
  if (!result) return res.status(404).json({ message: '岗位不存在' });
  res.json(result);
});
