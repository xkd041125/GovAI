import request from '../request';

export function getDailyRecommend() {
  return request.get('/daily');
}
