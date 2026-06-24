import request from '../request';

export function getQuestion(positionCategory) {
  return request.post('/ai/interview/question', { positionCategory });
}

export function evaluate(data) {
  return request.post('/ai/interview/evaluate', data);
}

export function followup(data) {
  return request.post('/ai/interview/followup', data);
}

export function getRecords(params) {
  return request.get('/ai/interview/records', { params });
}

export function getRecordDetail(id) {
  return request.get(`/ai/interview/records/${id}`);
}

export function deleteRecord(id) {
  return request.delete(`/ai/interview/records/${id}`);
}
