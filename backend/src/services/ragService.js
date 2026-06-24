import { policies } from '../data/sampleData.js';

function tokenize(text) {
  return [...new Set(String(text).replace(/[^\u4e00-\u9fa5a-zA-Z0-9]/g, '').split(''))];
}

function relevance(question, document) {
  const q = tokenize(question);
  const content = `${document.title}${document.content}`;
  return q.reduce((score, token) => score + (content.includes(token) ? 1 : 0), 0);
}

export function answerQuestion(question) {
  const ranked = policies
    .map((doc) => ({ ...doc, score: relevance(question, doc) }))
    .sort((a, b) => b.score - a.score)
    .slice(0, 2);

  if (!question || ranked[0]?.score === 0) {
    return {
      answer: '知识库中未检索到明确依据，建议查看最新公告或咨询招录单位。',
      sources: []
    };
  }

  const context = ranked.map((doc) => doc.content).join(' ');
  let answer = '根据知识库检索结果，';

  if (question.includes('计算机') || question.includes('专业')) {
    answer += '计算机相关专业通常可重点关注数字政府、信息安全、大数据分析等岗位；若职位表专业要求为“不限”，满足其他资格条件也可报考。';
  } else if (question.includes('四级') || question.includes('英语')) {
    answer += '只有职位表明确要求英语等级时，才需要在资格复审前提供相应证明；未明确要求时通常不作为限制条件。';
  } else if (question.includes('面试')) {
    answer += '面试重点考查综合分析、计划组织协调、应变、语言表达和岗位匹配性，训练时应重视结构化表达和对策可行性。';
  } else {
    answer += `${context.slice(0, 90)}。建议结合具体职位表逐项核对资格条件。`;
  }

  return {
    answer,
    sources: ranked.map((doc) => ({
      title: doc.title,
      source: doc.source,
      publishTime: doc.publishTime,
      excerpt: doc.content
    }))
  };
}

export function evaluateInterview({ question, answer, positionName }) {
  const length = String(answer || '').length;
  const structureBonus = /首先|其次|再次|最后|第一|第二|第三/.test(answer) ? 12 : 4;
  const publicValueBonus = /群众|服务|依法|效率|公平|责任|沟通/.test(answer) ? 12 : 5;
  const contentScore = Math.min(30, Math.floor(length / 8));
  const score = Math.min(96, 45 + structureBonus + publicValueBonus + contentScore);

  return {
    positionName,
    question,
    score,
    dimensions: {
      审题准确性: Math.min(95, score + 2),
      逻辑结构: Math.min(95, 58 + structureBonus * 3),
      内容充实度: Math.min(95, 55 + contentScore),
      岗位匹配度: Math.min(95, 60 + publicValueBonus * 2),
      表达规范性: Math.min(95, score - 3)
    },
    followUp: '如果群众对处理结果仍不满意，你会如何进一步沟通并形成闭环？',
    report: score >= 80
      ? '回答结构较完整，能够体现公共服务意识。建议继续补充具体措施和结果反馈机制。'
      : '回答具备基本方向，但层次和细节不足。建议使用“表态、分析、措施、总结”的结构展开。'
  };
}
