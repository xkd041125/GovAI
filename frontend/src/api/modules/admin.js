import request from '../request';

export function getSummary() {
  return request.get('/admin/summary');
}

export function getPositions(params) {
  return request.get('/admin/positions', { params });
}

export function createPosition(data) {
  return request.post('/admin/positions', data);
}

export function updatePosition(id, data) {
  return request.put(`/admin/positions/${id}`, data);
}

export function deletePosition(id) {
  return request.delete(`/admin/positions/${id}`);
}

export function getQuestions(params) {
  return request.get('/admin/questions', { params });
}

export function createQuestion(data) {
  return request.post('/admin/questions', data);
}

export function updateQuestion(id, data) {
  return request.put(`/admin/questions/${id}`, data);
}

export function deleteQuestion(id) {
  return request.delete(`/admin/questions/${id}`);
}

export function getPolicies(params) {
  return request.get('/admin/policies', { params });
}

export function createPolicy(data) {
  return request.post('/admin/policies', data);
}

export function updatePolicy(id, data) {
  return request.put(`/admin/policies/${id}`, data);
}

export function deletePolicy(id) {
  return request.delete(`/admin/policies/${id}`);
}

export function vectorizeDoc(id) {
  return request.post(`/admin/policies/${id}/vectorize`);
}

export function vectorizeAll() {
  return request.post('/admin/policies/vectorize-all');
}

export function getUsers(params) {
  return request.get('/admin/users', { params });
}

export function updateUserRole(id, role) {
  return request.put(`/admin/users/${id}/role`, { role });
}
