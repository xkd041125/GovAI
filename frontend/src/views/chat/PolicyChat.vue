<script setup>
import { ref, nextTick } from 'vue';
import { ragAsk } from '@/api/modules/ai';
import { ElMessage } from 'element-plus';

const question = ref('计算机专业可以报哪些岗位？');
const messages = ref([]);
const loading = ref(false);
const chatContainer = ref(null);

const presetQuestions = [
  '计算机专业可以报哪些岗位？',
  '英语四级是硬性要求吗？',
  '面试主要考什么？',
  '报考需要哪些材料？'
];

async function ask(q) {
  const query = q || question.value;
  if (!query.trim()) return;
  messages.value.push({ role: 'user', content: query });
  loading.value = true;
  try {
    const result = await ragAsk(query);
    messages.value.push({ role: 'assistant', content: result.answer, sources: result.sources || [] });
    // 限制消息历史上限，防止内存无限增长
    if (messages.value.length > 100) {
      messages.value = messages.value.slice(-50);
    }
    question.value = '';
  } catch (e) {
    ElMessage.error('问答请求失败');
  } finally {
    loading.value = false;
    await nextTick();
    if (chatContainer.value) {
      chatContainer.value.scrollTop = chatContainer.value.scrollHeight;
    }
  }
}
</script>

<template>
  <el-card shadow="never" style="max-width:900px">
    <template #header><strong>RAG 政策知识库问答</strong></template>

    <div ref="chatContainer" class="chat-area">
      <div v-if="!messages.length" style="text-align:center;padding:40px;color:#607084">
        <p>请输入问题，系统将基于浙江省考政策知识库为您解答</p>
        <div style="display:flex;gap:8px;justify-content:center;flex-wrap:wrap;margin-top:12px">
          <el-button v-for="q in presetQuestions" :key="q" size="small" @click="ask(q)">{{ q }}</el-button>
        </div>
      </div>

      <div v-for="(msg, index) in messages" :key="index" :class="['msg', msg.role === 'user' ? 'msg-user' : 'msg-ai']">
        <div class="msg-bubble">
          <div v-if="msg.role === 'user'"><strong>您</strong></div>
          <div v-else><strong style="color:#39b38f">AI 助手</strong></div>
          <div style="margin-top:6px;line-height:1.7;white-space:pre-wrap">{{ msg.content }}</div>

          <div v-if="msg.sources && msg.sources.length" class="sources">
            <div v-for="src in msg.sources" :key="src.title" class="source-item">
              <strong>{{ src.title }}</strong>
              <span style="color:#607084;font-size:12px">{{ src.source }} · {{ src.publishTime }}</span>
              <p style="font-size:13px;color:#536174;margin:4px 0 0">{{ src.excerpt }}</p>
            </div>
          </div>
        </div>
      </div>

      <div v-if="loading" style="text-align:center;padding:12px;color:#607084">AI正在思考...</div>
    </div>

    <div class="input-area">
      <el-input v-model="question" placeholder="输入您的问题..." maxlength="2000" show-word-limit @keyup.enter="ask()" />
      <el-button type="primary" :loading="loading" @click="ask()" style="margin-left:8px">发送</el-button>
    </div>
  </el-card>
</template>

<style scoped>
.chat-area {
  min-height: 300px;
  max-height: 500px;
  overflow-y: auto;
  margin-bottom: 16px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 8px;
}
.msg {
  margin-bottom: 16px;
  display: flex;
}
.msg-user {
  justify-content: flex-end;
}
.msg-bubble {
  max-width: 80%;
  padding: 12px 16px;
  border-radius: 12px;
}
.msg-user .msg-bubble {
  background: #2563eb;
  color: #fff;
}
.msg-ai .msg-bubble {
  background: #fff;
  border: 1px solid #dce4ec;
}
.sources {
  margin-top: 12px;
  padding-top: 8px;
  border-top: 1px solid #e6edf4;
}
.source-item {
  padding: 8px;
  margin-bottom: 6px;
  border-left: 3px solid #39b38f;
  background: #f5f8fb;
  border-radius: 4px;
}
.input-area {
  display: flex;
}
</style>
