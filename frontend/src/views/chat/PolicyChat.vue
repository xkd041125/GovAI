<script setup>
import { ref, nextTick, watch } from 'vue';
import { ragAsk, chat } from '@/api/modules/ai';
import { ElMessage } from 'element-plus';
import { ChatLineSquare, Document, EditPen, User, MagicStick } from '@element-plus/icons-vue';

// 模式切换: rag | chat
const mode = ref('rag');
const question = ref('');
const messages = ref([]);
const loading = ref(false);
const chatContainer = ref(null);

const presetRagQuestions = [
  '计算机专业可以报哪些岗位？',
  '英语四级是硬性要求吗？',
  '面试主要考什么？',
  '报考需要哪些材料？'
];

const presetChatQuestions = [
  '请帮我分析一下综合管理岗位的面试备考策略',
  '申论写作有什么技巧？',
  '行测数量关系题如何快速提高？',
  '如何制定3个月的备考计划？'
];

// 切换模式时清空对话
watch(mode, () => {
  messages.value = [];
  question.value = '';
});

async function sendMessage(q) {
  const query = (q || question.value).trim();
  if (!query) return;

  messages.value.push({ role: 'user', content: query });
  loading.value = true;
  question.value = '';

  try {
    if (mode.value === 'rag') {
      const result = await ragAsk(query);
      messages.value.push({
        role: 'assistant',
        content: result.answer || '未检索到相关信息',
        sources: result.sources || [],
        mode: 'rag'
      });
    } else {
      // 通用AI对话：传入历史上下文
      const history = messages.value
        .filter(m => m.role === 'user' || m.role === 'assistant')
        .slice(-10)
        .map(m => ({ role: m.role, content: m.content }));
      // 去掉最后一条（刚加的user消息）
      history.pop();

      const answer = await chat(query, history);
      messages.value.push({
        role: 'assistant',
        content: answer || '抱歉，AI暂时无法回复，请稍后重试。',
        mode: 'chat'
      });
    }

    // 限制消息数量
    if (messages.value.length > 100) {
      messages.value = messages.value.slice(-50);
    }
  } catch (e) {
    const errorMsg = e?.response?.data?.message || e?.message || '请求失败，请检查网络连接';
    ElMessage.error(errorMsg);
    messages.value.push({
      role: 'assistant',
      content: '抱歉，服务暂时不可用。请稍后再试。\n错误信息：' + errorMsg,
      isError: true
    });
  } finally {
    loading.value = false;
    await nextTick();
    scrollToBottom();
  }
}

function scrollToBottom() {
  if (chatContainer.value) {
    chatContainer.value.scrollTop = chatContainer.value.scrollHeight;
  }
}

function clearChat() {
  messages.value = [];
}

function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault();
    sendMessage();
  }
}
</script>

<template>
  <div class="ai-chat-page">
    <!-- 左侧预设问题区 -->
    <aside class="chat-sidebar">
      <div class="sidebar-header">
        <el-icon :size="20"><MagicStick /></el-icon>
        <span>AI 备考助手</span>
      </div>

      <!-- 模式切换 -->
      <div class="mode-switch">
        <el-radio-group v-model="mode" size="small">
          <el-radio-button value="rag">
            <el-icon><Document /></el-icon> 政策问答
          </el-radio-button>
          <el-radio-button value="chat">
            <el-icon><ChatLineSquare /></el-icon> 智能对话
          </el-radio-button>
        </el-radio-group>
      </div>

      <div class="sidebar-section">
        <div class="section-title">
          <el-icon><EditPen /></el-icon> 常见问题
        </div>
        <div class="preset-list">
          <div
            v-for="q in (mode === 'rag' ? presetRagQuestions : presetChatQuestions)"
            :key="q"
            class="preset-item"
            @click="sendMessage(q)"
          >
            {{ q }}
          </div>
        </div>
      </div>

      <div class="sidebar-footer">
        <el-button text size="small" @click="clearChat" :disabled="!messages.length">
          清空对话
        </el-button>
      </div>
    </aside>

    <!-- 主聊天区 -->
    <main class="chat-main">
      <div class="chat-header">
        <el-tag :type="mode === 'rag' ? 'success' : 'primary'" effect="dark" size="small">
          {{ mode === 'rag' ? 'RAG 政策知识库' : 'AI 通用对话' }}
        </el-tag>
        <span class="header-hint">
          {{ mode === 'rag' ? '基于浙江省考政策文件检索回答' : '自由对话，获取备考建议和指导' }}
        </span>
      </div>

      <div ref="chatContainer" class="chat-messages">
        <!-- 空状态 -->
        <div v-if="!messages.length" class="empty-state">
          <div class="empty-icon">
            <el-icon :size="48"><MagicStick /></el-icon>
          </div>
          <h3>{{ mode === 'rag' ? '政策知识库问答' : 'AI 智能对话' }}</h3>
          <p>
            {{ mode === 'rag'
              ? '输入问题，系统将基于浙江省公务员招录政策知识库为您解答'
              : '与AI助手自由对话，获取备考策略、答题技巧等个性化建议' }}
          </p>
          <div class="empty-presets">
            <el-button
              v-for="q in (mode === 'rag' ? presetRagQuestions : presetChatQuestions)"
              :key="q"
              size="small"
              @click="sendMessage(q)"
            >
              {{ q }}
            </el-button>
          </div>
        </div>

        <!-- 消息列表 -->
        <div
          v-for="(msg, index) in messages"
          :key="index"
          :class="['message', msg.role === 'user' ? 'msg-user' : 'msg-ai', { 'msg-error': msg.isError }]"
        >
          <div class="msg-avatar">
            <el-icon v-if="msg.role === 'user'" :size="20"><User /></el-icon>
            <el-icon v-else :size="20"><MagicStick /></el-icon>
          </div>
          <div class="msg-body">
            <div class="msg-role">{{ msg.role === 'user' ? '您' : 'AI 助手' }}</div>
            <div class="msg-content">{{ msg.content }}</div>

            <!-- RAG来源引用 -->
            <div v-if="msg.sources && msg.sources.length" class="msg-sources">
              <div class="sources-label">参考来源：</div>
              <div v-for="src in msg.sources" :key="src.title" class="source-card">
                <div class="source-title">{{ src.title }}</div>
                <div class="source-meta">{{ src.source }} {{ src.publishTime }}</div>
                <div class="source-excerpt">{{ src.excerpt }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 加载状态 -->
        <div v-if="loading" class="loading-indicator">
          <div class="typing-dots">
            <span></span><span></span><span></span>
          </div>
          <span class="loading-text">AI 正在思考...</span>
        </div>
      </div>

      <!-- 输入区 -->
      <div class="chat-input-area">
        <el-input
          v-model="question"
          type="textarea"
          :rows="2"
          :placeholder="mode === 'rag' ? '输入政策相关问题...' : '输入您想咨询的备考问题...'"
          maxlength="2000"
          show-word-limit
          @keydown="handleKeydown"
          resize="none"
          :disabled="loading"
        />
        <el-button
          type="primary"
          :loading="loading"
          @click="sendMessage()"
          :disabled="!question.trim()"
          size="large"
          style="margin-left: 8px; height: auto;"
        >
          <el-icon><ChatLineSquare /></el-icon>
          发送
        </el-button>
      </div>
    </main>
  </div>
</template>

<style scoped>
.ai-chat-page {
  display: flex;
  gap: 0;
  height: calc(100vh - 140px);
  background: var(--paper-white);
  border-radius: var(--radius-lg);
  border: 1px solid var(--el-border-color);
  overflow: hidden;
}

/* 侧边栏 */
.chat-sidebar {
  width: 240px;
  background: #f8fafc;
  border-right: 1px solid var(--el-border-color);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}
.sidebar-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px;
  font-weight: 700;
  font-size: 15px;
  color: var(--ink-700);
  border-bottom: 1px solid var(--el-border-color);
}
.mode-switch {
  padding: 12px 16px;
}
.mode-switch :deep(.el-radio-group) {
  width: 100%;
  display: flex;
}
.mode-switch :deep(.el-radio-button__inner) {
  flex: 1;
  text-align: center;
  font-size: 12px;
}
.sidebar-section {
  flex: 1;
  padding: 0 16px;
  overflow-y: auto;
}
.section-title {
  font-size: 12px;
  color: var(--ink-300);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 4px;
}
.preset-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.preset-item {
  padding: 8px 12px;
  font-size: 13px;
  color: var(--ink-600);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all 0.15s;
  line-height: 1.5;
}
.preset-item:hover {
  background: var(--mineral-light);
  color: var(--mineral);
}
.sidebar-footer {
  padding: 12px 16px;
  border-top: 1px solid var(--el-border-color);
}

/* 主聊天区 */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  border-bottom: 1px solid var(--el-border-color);
  background: #fafbfc;
}
.header-hint {
  font-size: 12px;
  color: var(--ink-300);
}

/* 消息区 */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #fafbfc;
}
.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--ink-300);
}
.empty-icon {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: var(--mineral-light);
  color: var(--mineral);
  margin: 0 auto 20px;
  display: grid;
  place-items: center;
}
.empty-state h3 {
  font-family: var(--font-display);
  font-size: 20px;
  margin-bottom: 8px;
  color: var(--ink-700);
}
.empty-state p {
  margin-bottom: 24px;
  max-width: 400px;
  margin-inline: auto;
}
.empty-presets {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

/* 消息体 */
.message {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}
.msg-user {
  flex-direction: row-reverse;
}
.msg-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  background: #e8edf4;
  color: var(--ink-400);
}
.msg-user .msg-avatar {
  background: var(--mineral-light);
  color: var(--mineral);
}
.msg-body {
  max-width: 75%;
}
.msg-user .msg-body {
  text-align: right;
}
.msg-role {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-300);
  margin-bottom: 4px;
}
.msg-content {
  padding: 12px 16px;
  border-radius: 14px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}
.msg-ai .msg-content {
  background: #fff;
  border: 1px solid #dce4ec;
  border-top-left-radius: 4px;
}
.msg-user .msg-content {
  background: #2563eb;
  color: #fff;
  border-top-right-radius: 4px;
}
.msg-error .msg-content {
  background: #fff5f5;
  border-color: #fecaca;
  color: #991b1b;
}

/* 来源 */
.msg-sources {
  margin-top: 8px;
}
.sources-label {
  font-size: 12px;
  color: var(--ink-300);
  margin-bottom: 6px;
}
.source-card {
  padding: 8px 12px;
  margin-bottom: 4px;
  background: #f0fdf6;
  border-left: 3px solid var(--mineral);
  border-radius: 4px;
  font-size: 12px;
}
.source-title {
  font-weight: 600;
  color: var(--ink-700);
}
.source-meta {
  color: var(--ink-300);
  font-size: 11px;
  margin: 2px 0;
}
.source-excerpt {
  color: var(--ink-500);
  font-size: 12px;
  margin-top: 4px;
  line-height: 1.5;
}

/* 加载动画 */
.loading-indicator {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
}
.typing-dots {
  display: flex;
  gap: 4px;
}
.typing-dots span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--ink-200);
  animation: typing 1.4s infinite;
}
.typing-dots span:nth-child(2) { animation-delay: 0.2s; }
.typing-dots span:nth-child(3) { animation-delay: 0.4s; }
@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); background: var(--ink-200); }
  30% { transform: translateY(-6px); background: var(--mineral); }
}
.loading-text {
  font-size: 13px;
  color: var(--ink-300);
}

/* 输入区 */
.chat-input-area {
  display: flex;
  align-items: flex-end;
  padding: 12px 20px;
  border-top: 1px solid var(--el-border-color);
  background: #fff;
}
.chat-input-area :deep(.el-textarea__inner) {
  border-radius: 12px;
}

/* 响应式 */
@media (max-width: 768px) {
  .ai-chat-page {
    flex-direction: column;
    height: auto;
  }
  .chat-sidebar {
    width: 100%;
    flex-direction: row;
    flex-wrap: wrap;
    padding: 12px;
  }
  .chat-main {
    min-height: 400px;
  }
}
</style>
