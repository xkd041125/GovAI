import request from '../request';

export function ragAsk(question) {
  return request.post('/ai/rag/ask', { question });
}

export function chat(question, history) {
  return request.post('/ai/chat', { question, history });
}
