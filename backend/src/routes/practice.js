import { Router } from 'express';
import { questions, wrongQuestions } from '../data/sampleData.js';

export const practiceRouter = Router();

practiceRouter.get('/questions', (req, res) => {
  const { type } = req.query;
  res.json(type ? questions.filter((item) => item.type === type) : questions);
});

practiceRouter.post('/submit', (req, res) => {
  const question = questions.find((item) => item.id === Number(req.body.questionId));
  if (!question) return res.status(404).json({ message: '题目不存在' });
  const correct = question.answer === req.body.answer;
  res.json({
    correct,
    answer: question.answer,
    analysis: question.analysis,
    message: correct ? '回答正确，继续保持。' : '已加入错题本，建议稍后重做。'
  });
});

practiceRouter.get('/wrong-questions', (req, res) => {
  res.json(
    wrongQuestions.map((wrong) => ({
      ...wrong,
      question: questions.find((item) => item.id === wrong.questionId)
    }))
  );
});
