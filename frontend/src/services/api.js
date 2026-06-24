const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:3001/api';

async function request(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...options.headers
    },
    ...options
  });

  if (!response.ok) {
    const error = await response.json().catch(() => ({ message: '请求失败' }));
    throw new Error(error.message || '请求失败');
  }

  return response.json();
}

export const api = {
  overview: () => request('/dashboard/overview'),
  positions: () => request('/positions'),
  recommend: (profile) => request('/positions/recommend', {
    method: 'POST',
    body: JSON.stringify(profile)
  }),
  analysis: () => request('/positions/analysis/summary'),
  prediction: (id) => request(`/positions/${id}/prediction`),
  chat: (question) => request('/ai/chat', {
    method: 'POST',
    body: JSON.stringify({ question })
  }),
  interviewQuestion: (positionName) => request('/ai/interview/question', {
    method: 'POST',
    body: JSON.stringify({ positionName })
  }),
  evaluateInterview: (payload) => request('/ai/interview/evaluate', {
    method: 'POST',
    body: JSON.stringify(payload)
  }),
  questions: () => request('/practice/questions'),
  submitAnswer: (questionId, answer) => request('/practice/submit', {
    method: 'POST',
    body: JSON.stringify({ questionId, answer })
  }),
  wrongQuestions: () => request('/practice/wrong-questions'),
  adminSummary: () => request('/admin/summary')
};
