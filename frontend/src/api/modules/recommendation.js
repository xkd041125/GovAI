import request from '../request';

export function recommend(profile) {
  return request.post('/positions/recommend', profile);
}
