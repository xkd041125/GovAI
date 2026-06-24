import request from '../request';

export function getList(params) {
  return request.get('/wrong-questions', { params });
}

export function redo(id, answer) {
  return request.post(`/wrong-questions/${id}/redo`, { answer });
}

export function remove(id) {
  return request.delete(`/wrong-questions/${id}`);
}
