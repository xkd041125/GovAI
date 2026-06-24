import request from '../request';

export function getPositions(params) {
  return request.get('/positions', { params });
}

export function getDetail(id) {
  return request.get(`/positions/${id}`);
}

export function getHistory(id) {
  return request.get(`/positions/${id}/history`);
}

export function getPrediction(id) {
  return request.get(`/positions/${id}/prediction`);
}

export function getAnalysisSummary() {
  return request.get('/positions/analysis/summary');
}

export function getCityHeat(year) {
  return request.get('/positions/analysis/cities', { params: { year } });
}
