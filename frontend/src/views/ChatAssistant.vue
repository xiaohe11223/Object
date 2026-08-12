<template>
  <div class="chat-container">
    <div class="chat-header">
      <div class="header-left">
        <el-icon class="header-icon"><ChatDotRound /></el-icon>
        <div>
          <span class="header-title">AI维修助手</span>
          <span class="header-desc">智能汽车维修顾问，随时为您解答</span>
        </div>
      </div>
      <el-button type="danger" plain size="small" @click="handleClearHistory" :disabled="loading">
        <el-icon><Delete /></el-icon>
        清空对话
      </el-button>
    </div>

    <div class="chat-messages" ref="messagesRef">
      <div v-if="messages.length === 0" class="welcome-area">
        <el-icon class="welcome-icon"><Service /></el-icon>
        <h3>您好！我是AI维修助手</h3>
        <p>我可以帮您解答汽车维修、保养、故障诊断等问题</p>
        <div class="suggestions">
          <div class="suggestion-item" v-for="(s, i) in suggestions" :key="i" @click="sendQuickMessage(s)">
            {{ s }}
          </div>
        </div>
      </div>

      <div
        v-for="(msg, index) in messages"
        :key="index"
        :class="['message-wrapper', msg.role]"
      >
        <div v-if="msg.role === 'assistant'" class="avatar ai-avatar">
          <el-icon><Service /></el-icon>
        </div>
        <div class="message-bubble">
          <div class="message-content" v-html="formatMessage(msg.content)"></div>
        </div>
        <div v-if="msg.role === 'user'" class="avatar user-avatar">
          <el-icon><User /></el-icon>
        </div>
      </div>

      <div v-if="loading" class="message-wrapper assistant">
        <div class="avatar ai-avatar">
          <el-icon><Service /></el-icon>
        </div>
        <div class="message-bubble typing">
          <span class="typing-dot"></span>
          <span class="typing-dot"></span>
          <span class="typing-dot"></span>
        </div>
      </div>
    </div>

    <div class="chat-input-area">
      <el-input
        v-model="inputMessage"
        type="textarea"
        :rows="2"
        placeholder="请输入您的问题..."
        resize="none"
        @keydown.enter.exact.prevent="handleSend"
        :disabled="loading"
      />
      <el-button
        type="primary"
        :loading="loading"
        @click="handleSend"
        :disabled="!inputMessage.trim()"
        class="send-btn"
      >
        发送
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getHistory, clearHistory, sendMessageStream } from '@/api/chat'

const messages = ref([])
const inputMessage = ref('')
const loading = ref(false)
const messagesRef = ref(null)

const suggestions = [
  '汽车多久保养一次？',
  '发动机异响是什么原因？',
  '刹车油多久需要更换？',
  '轮胎磨损怎么判断？'
]

onMounted(() => {
  loadHistory()
})

const loadHistory = async () => {
  try {
    const res = await getHistory()
    if (res.data) {
      messages.value = res.data.map(m => ({
        role: m.role,
        content: m.content
      }))
    }
  } catch (e) {
    // ignore
  }
  scrollToBottom()
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

const handleSend = () => {
  const text = inputMessage.value.trim()
  if (!text || loading.value) return
  sendMessage(text)
}

const sendQuickMessage = (text) => {
  if (loading.value) return
  sendMessage(text)
}

const sendMessage = (text) => {
  messages.value.push({ role: 'user', content: text })
  inputMessage.value = ''
  loading.value = true
  scrollToBottom()

  const aiMessage = ref({ role: 'assistant', content: '' })
  messages.value.push(aiMessage.value)

  sendMessageStream(
    text,
    (chunk) => {
      aiMessage.value.content += chunk
      scrollToBottom()
    },
    () => {
      loading.value = false
      scrollToBottom()
    },
    (error) => {
      loading.value = false
      aiMessage.value.content = '抱歉，我遇到了一些问题：' + error
      ElMessage.error('AI服务异常')
      scrollToBottom()
    }
  )
}

const handleClearHistory = async () => {
  try {
    await ElMessageBox.confirm('确定要清空所有对话记录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await clearHistory()
    messages.value = []
    ElMessage.success('对话记录已清空')
  } catch (e) {
    // cancelled
  }
}

const formatMessage = (text) => {
  if (!text) return ''
  let html = text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  html = html.replace(/\n/g, '<br>')
  html = html.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
  html = html.replace(/`([^`]+)`/g, '<code>$1</code>')
  return html
}
</script>

<style scoped>
.chat-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  background: #f5f7fa;
  border-radius: 8px;
  overflow: hidden;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: white;
  border-bottom: 1px solid #e4e7ed;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-icon {
  font-size: 32px;
  color: #409eff;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  display: block;
}

.header-desc {
  font-size: 12px;
  color: #909399;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.welcome-area {
  text-align: center;
  padding: 60px 20px;
  color: #606266;
}

.welcome-icon {
  font-size: 64px;
  color: #409eff;
  margin-bottom: 16px;
}

.welcome-area h3 {
  margin: 0 0 8px;
  font-size: 20px;
  color: #303133;
}

.welcome-area p {
  margin: 0 0 24px;
  color: #909399;
}

.suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
  max-width: 600px;
  margin: 0 auto;
}

.suggestion-item {
  padding: 8px 16px;
  background: white;
  border: 1px solid #dcdfe6;
  border-radius: 20px;
  font-size: 14px;
  color: #606266;
  cursor: pointer;
  transition: all 0.2s;
}

.suggestion-item:hover {
  border-color: #409eff;
  color: #409eff;
  background: #ecf5ff;
}

.message-wrapper {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 16px;
}

.message-wrapper.user {
  flex-direction: row-reverse;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 18px;
}

.ai-avatar {
  background: #409eff;
  color: white;
}

.user-avatar {
  background: #67c23a;
  color: white;
}

.message-bubble {
  max-width: 70%;
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.assistant .message-bubble {
  background: white;
  color: #303133;
  border-top-left-radius: 4px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

.user .message-bubble {
  background: #409eff;
  color: white;
  border-top-right-radius: 4px;
}

.message-content :deep(code) {
  background: #f0f0f0;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 13px;
}

.user .message-content :deep(code) {
  background: rgba(255,255,255,0.2);
}

.typing {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 14px 20px;
}

.typing-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #909399;
  animation: typing 1.4s infinite;
}

.typing-dot:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-dot:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  30% {
    transform: translateY(-6px);
    opacity: 1;
  }
}

.chat-input-area {
  display: flex;
  gap: 12px;
  padding: 16px 20px;
  background: white;
  border-top: 1px solid #e4e7ed;
  align-items: flex-end;
}

.send-btn {
  height: auto;
  align-self: stretch;
  min-width: 72px;
}
</style>
