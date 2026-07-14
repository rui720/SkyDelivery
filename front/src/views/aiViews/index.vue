<template>
  <div class="ai-assistant">
    <!-- 左侧: 对话区 -->
    <div class="chat-panel">
      <!-- 消息列表 -->
      <div class="message-list" ref="messageListRef" @click="handleBubbleClick">
        <!-- 欢迎消息 -->
        <div class="message ai" v-if="messages.length === 0">
          <div class="avatar ai-avatar">AI</div>
          <div class="bubble ai-bubble welcome">
            <div class="welcome-title">您好，我是苍穹外卖AI助手</div>
            <div class="welcome-desc">我可以帮您查询经营数据、分析业务状况、生成报表：</div>
            <div class="welcome-features">
              <div class="feature-item">📊 查询营业额、订单数、好评率</div>
              <div class="feature-item">📈 分析订单趋势、菜品销量排名</div>
              <div class="feature-item">⚠️ 查看运营告警、效率数据</div>
              <div class="feature-item">📅 按日期范围统计销售数据</div>
              <div class="feature-item">📑 导出 Excel 报表（员工/骑手/订单）</div>
            </div>
          </div>
        </div>

        <!-- 消息气泡 -->
        <div
          v-for="msg in messages"
          :key="msg.id"
          class="message"
          :class="msg.role"
        >
          <div class="avatar" :class="msg.role + '-avatar'">
            {{ msg.role === 'user' ? '我' : 'AI' }}
          </div>
          <div class="bubble" :class="msg.role + '-bubble'" v-html="renderMarkdown(msg.content)"></div>
        </div>

        <!-- 正在输入指示器 -->
        <div class="message ai" v-if="loading">
          <div class="avatar ai-avatar">AI</div>
          <div class="bubble ai-bubble typing">
            <span class="typing-dot"></span>
            <span class="typing-dot"></span>
            <span class="typing-dot"></span>
          </div>
        </div>
      </div>

      <!-- 快捷操作 -->
      <div class="quick-actions" v-if="messages.length === 0 && !loading">
        <el-button v-for="action in quickActions" :key="action.text"
          size="small" round @click="sendQuickAction(action.message)">
          {{ action.text }}
        </el-button>
      </div>

      <!-- 输入区域 -->
      <div class="input-area">
        <el-input
          v-model="inputText"
          type="textarea"
          :autosize="{ minRows: 1, maxRows: 4 }"
          maxlength="1000"
          show-word-limit
          placeholder="输入您的问题，如：今天的营业额是多少？（Enter发送，Shift+Enter换行）"
          :disabled="loading"
          @keydown.enter.exact.prevent="sendMessage"
          resize="none"
        />
        <el-button
          v-if="!loading"
          type="primary"
          size="large"
          :disabled="!inputText.trim()"
          @click="sendMessage"
        >
          发送
        </el-button>
        <el-button
          v-else
          type="danger"
          size="large"
          @click="stopGeneration"
        >
          停止
        </el-button>
        <el-button size="large" @click="clearChat" :disabled="loading || messages.length === 0">
          清空
        </el-button>
      </div>
    </div>

    <!-- 右侧: 使用提示 -->
    <div class="tips-panel">
      <div class="tips-card">
        <div class="tips-title">💡 使用提示</div>
        <div class="tips-content">
          <div class="tip-section">
            <div class="tip-header">经营数据查询</div>
            <div class="tip-example" @click="fillInput('今天的营业额和订单数')">今天的营业额和订单数</div>
            <div class="tip-example" @click="fillInput('好评率怎么样')">好评率怎么样</div>
            <div class="tip-example" @click="fillInput('有什么告警需要处理')">有什么告警需要处理</div>
          </div>
          <div class="tip-section">
            <div class="tip-header">趋势分析</div>
            <div class="tip-example" @click="fillInput('近7天订单趋势')">近7天订单趋势</div>
            <div class="tip-example" @click="fillInput('菜品销量排名前10')">菜品销量排名前10</div>
            <div class="tip-example" @click="fillInput('差评最多的菜品')">差评最多的菜品</div>
          </div>
          <div class="tip-section">
            <div class="tip-header">效率与统计</div>
            <div class="tip-example" @click="fillInput('运营效率数据')">运营效率数据</div>
            <div class="tip-example" @click="fillInput('统计上个月的销售数据')">统计上个月的销售数据</div>
          </div>
          <div class="tip-section">
            <div class="tip-header">Excel导出</div>
            <div class="tip-example" @click="fillInput('导出订单Excel')">导出订单Excel</div>
            <div class="tip-example" @click="fillInput('导出员工数据')">导出员工数据</div>
            <div class="tip-example" @click="fillInput('导出骑手数据')">导出骑手数据</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { adminChatStream, downloadExcelWithToken, checkAIHealth } from '@/api/aiApi'

interface Message {
  id: string
  role: 'user' | 'ai'
  content: string
}

const userStore = useUserStore()

const messages = ref<Message[]>([])
const inputText = ref('')
const loading = ref(false)
const messageListRef = ref<HTMLElement>()
const aiServiceAvailable = ref(true)  // AI服务可用性
let abortController: AbortController | null = null  // 用于停止流式生成

// 页面加载时检查AI服务是否可用
onMounted(async () => {
  try {
    await checkAIHealth()
    aiServiceAvailable.value = true
  } catch {
    aiServiceAvailable.value = false
    ElMessage.warning('AI助手服务未启动，请先启动sky-ai-service')
  }
})

// session_id 持久化到 localStorage，刷新页面后可恢复对话上下文
const getSessionId = (): string => {
  const stored = localStorage.getItem('ai_admin_session_id')
  if (stored) return stored
  const newId = `admin_${userStore.userId}_${Date.now()}`
  localStorage.setItem('ai_admin_session_id', newId)
  return newId
}
const sessionId = ref(getSessionId())

const quickActions = [
  { text: '📊 今日营业额', message: '今天的营业额是多少' },
  { text: '📈 订单趋势', message: '近7天订单趋势如何' },
  { text: '🏆 菜品排名', message: '菜品销量排名前10' },
  { text: '⚠️ 运营告警', message: '有什么告警需要处理' },
  { text: '📑 导出订单', message: '导出订单Excel' },
]

const sendQuickAction = (message: string) => {
  inputText.value = message
  sendMessage()
}

// 填充输入框（不自动发送，让用户可编辑后发送）
const fillInput = (message: string) => {
  inputText.value = message
}

// 拦截 AI 回复中的下载链接点击，用带 token 的 fetch 下载
const handleBubbleClick = async (e: MouseEvent) => {
  const target = e.target as HTMLElement
  if (target.tagName === 'A' && target.classList.contains('md-link')) {
    const href = target.getAttribute('href')
    if (href && href.includes('/api/common/excel/export/')) {
      e.preventDefault()
      if (!userStore.token) {
        ElMessage.warning('登录已过期，请重新登录')
        return
      }
      // 从 URL 推断文件名
      const exportType = href.split('/').pop() || 'data'
      const filenameMap: Record<string, string> = {
        employees: '员工数据.xlsx',
        riders: '骑手数据.xlsx',
        orders: '订单记录.xlsx'
      }
      const filename = filenameMap[exportType] || '导出数据.xlsx'
      try {
        ElMessage.info('正在下载...')
        await downloadExcelWithToken(href, userStore.token, filename)
        ElMessage.success('下载完成')
      } catch (err: any) {
        ElMessage.error(`下载失败: ${err.message}`)
      }
    }
  }
}

const sendMessage = async () => {
  const text = inputText.value.trim()
  if (!text || loading.value) return

  // AI服务可用性检查
  if (!aiServiceAvailable.value) {
    ElMessage.error('AI助手服务未启动，请联系管理员')
    return
  }

  // token 前置检查
  if (!userStore.token) {
    ElMessage.warning('登录已过期，请重新登录后再使用AI助手')
    return
  }

  // 添加用户消息
  const userMsg: Message = {
    id: `msg_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
    role: 'user',
    content: text
  }
  messages.value.push(userMsg)
  inputText.value = ''
  loading.value = true

  // 创建 AbortController 用于停止生成
  abortController = new AbortController()

  // 添加AI占位消息 (用于流式填充)
  const aiMsg: Message = {
    id: `msg_${Date.now()}_${Math.random().toString(36).slice(2, 6)}_ai`,
    role: 'ai',
    content: ''
  }
  messages.value.push(aiMsg)

  await scrollToBottom()

  try {
    // 流式调用
    let fullContent = ''
    const generator = adminChatStream({
      user_id: userStore.userId || 1,
      session_id: sessionId.value,
      message: text,
      source: 'front',
      token: userStore.token
    }, abortController.signal)

    let lastScrollTime = 0
    for await (const chunk of generator) {
      fullContent += chunk
      aiMsg.content = fullContent
      // 节流: 每100ms最多滚动一次，避免高频渲染卡顿
      const now = Date.now()
      if (now - lastScrollTime > 100) {
        lastScrollTime = now
        await scrollToBottom()
      }
    }

    if (!fullContent) {
      aiMsg.content = '抱歉，我没有获取到相关数据，请尝试换个问法。'
    }
  } catch (error: any) {
    // 用户主动停止时不报错
    if (error.name === 'AbortError') {
      // 保留已生成的内容
      if (!aiMsg.content) {
        aiMsg.content = '（已停止生成）'
      }
    } else {
      aiMsg.content = `查询失败：${error.message || '服务暂时繁忙，请稍后再试'}`
      ElMessage.error('AI助手请求失败')
    }
  } finally {
    loading.value = false
    abortController = null
    await scrollToBottom()
  }
}

// 停止AI生成
const stopGeneration = () => {
  if (abortController) {
    abortController.abort()
  }
}

const clearChat = () => {
  messages.value = []
  // 重置 session_id 开启全新对话
  const newId = `admin_${userStore.userId}_${Date.now()}`
  localStorage.setItem('ai_admin_session_id', newId)
  sessionId.value = newId
}

const scrollToBottom = async () => {
  await nextTick()
  if (messageListRef.value) {
    messageListRef.value.scrollTop = messageListRef.value.scrollHeight
  }
}

/**
 * 简易 Markdown 渲染
 * 支持: 表格、加粗、链接、列表、标题、换行
 */
const renderMarkdown = (text: string): string => {
  if (!text) return ''
  let html = text

  // 转义 HTML 特殊字符
  html = html.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

  // Markdown 表格
  const lines = html.split('\n')
  const result: string[] = []
  let inTable = false
  let tableRows: string[] = []

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i].trim()
    if (line.startsWith('|') && line.endsWith('|')) {
      // 表格行
      tableRows.push(line)
      // 检查下一行是否还是表格
      const nextLine = (lines[i + 1] || '').trim()
      if (!nextLine.startsWith('|') || !nextLine.endsWith('|')) {
        // 表格结束，渲染
        if (tableRows.length >= 2) {
          result.push(renderTable(tableRows))
        } else {
          result.push(...tableRows)
        }
        tableRows = []
        inTable = false
      } else {
        inTable = true
      }
    } else {
      if (inTable && tableRows.length > 0) {
        if (tableRows.length >= 2) {
          result.push(renderTable(tableRows))
        } else {
          result.push(...tableRows)
        }
        tableRows = []
        inTable = false
      }
      result.push(line)
    }
  }
  if (tableRows.length > 0) {
    if (tableRows.length >= 2) {
      result.push(renderTable(tableRows))
    } else {
      result.push(...tableRows)
    }
  }

  html = result.join('\n')

  // 标题 (## ###)
  html = html.replace(/^### (.+)$/gm, '<h4 class="md-h4">$1</h4>')
  html = html.replace(/^## (.+)$/gm, '<h3 class="md-h3">$1</h3>')

  // 加粗 **text**
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')

  // 链接 [text](url) — 过滤危险协议防止 XSS
  html = html.replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, text, url) => {
    const trimmedUrl = url.trim()
    // 只允许 http/https 协议，过滤 javascript: data: 等危险协议
    if (/^https?:\/\//i.test(trimmedUrl)) {
      return `<a href="${trimmedUrl}" target="_blank" class="md-link">${text}</a>`
    }
    // 非安全链接，只显示文本不可点击
    return `<span class="md-link-disabled">${text}</span>`
  })

  // 无序列表 - item
  html = html.replace(/^- (.+)$/gm, '<div class="md-list-item">• $1</div>')

  // 换行
  html = html.replace(/\n/g, '<br>')

  // 清理多余 br
  html = html.replace(/<br><h/g, '<h')
  html = html.replace(/<\/h4><br>/g, '</h4>')
  html = html.replace(/<\/h3><br>/g, '</h3>')
  html = html.replace(/<br><table/g, '<table')
  html = html.replace(/<\/table><br>/g, '</table>')
  html = html.replace(/<br><div class="md-list-item">/g, '<div class="md-list-item">')
  html = html.replace(/<\/div><br><div class="md-list-item">/g, '</div><div class="md-list-item">')

  return html
}

const renderTable = (rows: string[]): string => {
  // 解析表格行
  const parsed = rows.map(row => {
    return row.split('|').slice(1, -1).map(cell => cell.trim())
  })

  // 第二行是分隔线 (|---|---|)
  if (parsed.length < 2) return rows.join('\n')

  const header = parsed[0]
  const body = parsed.slice(2) // 跳过分隔线

  let tableHtml = '<table class="md-table"><thead><tr>'
  header.forEach(cell => {
    tableHtml += `<th>${cell}</th>`
  })
  tableHtml += '</tr></thead><tbody>'

  body.forEach(row => {
    tableHtml += '<tr>'
    row.forEach(cell => {
      tableHtml += `<td>${cell}</td>`
    })
    tableHtml += '</tr>'
  })

  tableHtml += '</tbody></table>'
  return tableHtml
}
</script>

<style scoped lang="scss">
.ai-assistant {
  display: flex;
  gap: 20px;
  height: calc(100vh - 104px);
  padding: 0;
}

/* ========== 对话面板 ========== */
.chat-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 24px;

  &::-webkit-scrollbar {
    width: 6px;
  }
  &::-webkit-scrollbar-thumb {
    background: #ddd;
    border-radius: 3px;
  }
}

/* ========== 消息项 ========== */
.message {
  display: flex;
  margin-bottom: 20px;
  align-items: flex-start;

  &.user {
    flex-direction: row-reverse;
  }
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  flex-shrink: 0;
}

.ai-avatar {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  margin-right: 12px;
}

.user-avatar {
  background: #1989fa;
  margin-left: 12px;
}

/* ========== 气泡 ========== */
.bubble {
  max-width: 75%;
  padding: 14px 18px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.7;
  word-break: break-word;
}

.ai-bubble {
  background: #f5f7fa;
  border-top-left-radius: 4px;
  color: #333;
}

.user-bubble {
  background: #1989fa;
  border-top-right-radius: 4px;
  color: #fff;
}

.welcome {
  max-width: 500px;
}

.welcome-title {
  font-size: 18px;
  font-weight: 600;
  color: #1989fa;
  margin-bottom: 8px;
}

.welcome-desc {
  color: #666;
  margin-bottom: 12px;
}

.welcome-features {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.feature-item {
  font-size: 13px;
  color: #555;
}

/* ========== 打字指示器 ========== */
.typing {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 16px 18px;
}

.typing-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #1989fa;
  animation: typing-bounce 1.4s infinite;
}

.typing-dot:nth-child(2) { animation-delay: 0.2s; }
.typing-dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing-bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-6px); opacity: 1; }
}

/* ========== 快捷操作 ========== */
.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 0 24px 16px;
}

/* ========== 输入区域 ========== */
.input-area {
  display: flex;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid #eee;
  background: #fafafa;
}

/* ========== 提示面板 ========== */
.tips-panel {
  width: 320px;
  flex-shrink: 0;
}

.tips-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  height: 100%;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow-y: auto;
}

.tips-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 16px;
}

.tips-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.tip-section {
  .tip-header {
    font-size: 14px;
    font-weight: 600;
    color: #1989fa;
    margin-bottom: 8px;
    padding-bottom: 6px;
    border-bottom: 1px solid #eee;
  }

  .tip-example {
    font-size: 13px;
    color: #555;
    padding: 8px 12px;
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.2s;
    margin-bottom: 4px;

    &:hover {
      background: #f0f7ff;
      color: #1989fa;
    }
  }
}

/* ========== Markdown 样式 ========== */
:deep(.md-table) {
  border-collapse: collapse;
  width: 100%;
  margin: 8px 0;
  font-size: 13px;
  display: block;
  overflow-x: auto;  /* 表格横向滚动，适配小屏幕 */
  white-space: nowrap;

  th, td {
    border: 1px solid #ddd;
    padding: 6px 10px;
    text-align: left;
  }

  th {
    background: #f0f7ff;
    font-weight: 600;
    color: #333;
    position: sticky;
    top: 0;
  }

  tr:nth-child(even) {
    background: #fafafa;
  }
}

:deep(.md-h3) {
  font-size: 16px;
  font-weight: 600;
  color: #1989fa;
  margin: 8px 0 4px;
}

:deep(.md-h4) {
  font-size: 15px;
  font-weight: 600;
  color: #333;
  margin: 6px 0 4px;
}

:deep(.md-link) {
  color: #1989fa;
  text-decoration: underline;
  font-weight: 500;

  &:hover {
    color: #0d7ae8;
  }
}

:deep(.md-link-disabled) {
  color: #999;
  text-decoration: line-through;
}

:deep(.md-list-item) {
  padding: 2px 0;
}

:deep(strong) {
  font-weight: 600;
  color: #e6a23c;
}

.user-bubble :deep(strong) {
  color: #fff;
  font-weight: 700;
}
</style>
