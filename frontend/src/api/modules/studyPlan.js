import request from '../request';

export function getByDate(date) {
  return request.get('/study-plans', { params: { date } });
}

export function getWeekPlans() {
  return request.get('/study-plans/week');
}

export function createPlan(data) {
  return request.post('/study-plans', data);
}

export function updatePlan(id, data) {
  return request.put(`/study-plans/${id}`, data);
}

export function deletePlan(id) {
  return request.delete(`/study-plans/${id}`);
}

export function markComplete(id, actual) {
  return request.put(`/study-plans/${id}/complete`, { actual });
}

export function getStats() {
  return request.get('/study-plans/stats');
}
