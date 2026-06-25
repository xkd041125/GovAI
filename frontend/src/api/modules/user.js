import request from '../request';

export function getProfile() {
  return request.get('/user/profile');
}

export function updateProfile(data) {
  return request.put('/user/profile', data);
}

export function changePassword(data) {
  return request.put('/user/password', data);
}

export function getDashboard() {
  return request.get('/user/dashboard');
}

export function uploadAvatar(file) {
  const formData = new FormData();
  formData.append('file', file);
  return request.post('/user/avatar', formData, {
    timeout: 30000
  });
}
