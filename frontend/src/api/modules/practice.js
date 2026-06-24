import request from '../request';

export function getQuestions(params) {
  return request.get('/practice/questions', { params });
}

export function submitAnswer(questionId, answer) {
  return request.post('/practice/submit', { questionId, answer });
}

export function getStats() {
  return request.get('/practice/stats');
}
