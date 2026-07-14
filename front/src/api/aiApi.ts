/**
 * AI 客服服务 API
 * AI 微服务运行在 http://localhost:8000
 */

const AI_BASE_URL = import.meta.env.VITE_AI_SERVICE_URL || 'http://localhost:8000'

/**
 * 检查 AI 服务是否可用
 */
export const checkAIHealth = async (): Promise<void> => {
  const response = await fetch(`${AI_BASE_URL}/health`, {
    method: 'GET',
    signal: AbortSignal.timeout(3000)  // 3秒超时
  })
  if (!response.ok) {
    throw new Error('AI服务不可用')
  }
}

export interface ChatRequestData {
  user_id: number
  session_id: string
  message: string
  source: string
  token: string
}

export interface ChatResponseData {
  session_id: string
  reply: string
  intent: string | null
  sources: string[] | null
}

/**
 * 管理端 AI 助手对话 (非流式)
 */
export const adminChat = async (data: ChatRequestData): Promise<ChatResponseData> => {
  const response = await fetch(`${AI_BASE_URL}/api/admin/chat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  })
  if (!response.ok) {
    throw new Error(`AI服务异常: ${response.status}`)
  }
  return response.json()
}

/**
 * 管理端 AI 助手流式对话 (SSE)
 * 返回一个 async generator，逐字 yield 回复内容
 * @param signal AbortSignal 用于停止生成
 */
export async function* adminChatStream(data: ChatRequestData, signal?: AbortSignal): AsyncGenerator<string> {
  const response = await fetch(`${AI_BASE_URL}/api/admin/chat/stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
    signal  // 传入 AbortSignal 用于停止生成
  })

  if (!response.ok || !response.body) {
    throw new Error(`AI流式服务异常: ${response.status}`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  // 处理一行 SSE data
  const processLine = (line: string): { content?: string; done?: boolean; error?: string } => {
    if (!line.startsWith('data: ')) return {}
    try {
      return JSON.parse(line.slice(6))
    } catch {
      return {}  // 忽略不完整的 JSON
    }
  }

  while (true) {
    const { done, value } = await reader.read()
    if (done) {
      // 流结束，处理 buffer 中剩余的数据
      buffer += decoder.decode()
      if (buffer.startsWith('data: ')) {
        const result = processLine(buffer)
        if (result.content) yield result.content
        if (result.error) throw new Error(result.error)
      }
      break
    }

    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop() || ''

    for (const line of lines) {
      const result = processLine(line)
      if (result.content) {
        yield result.content
      }
      if (result.done) {
        return
      }
      if (result.error) {
        throw new Error(result.error)
      }
    }
  }
}

/**
 * 用户端 AI 客服对话 (非流式, 供调试用)
 */
export const userChat = async (data: ChatRequestData): Promise<ChatResponseData> => {
  const response = await fetch(`${AI_BASE_URL}/api/chat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  })
  if (!response.ok) {
    throw new Error(`AI服务异常: ${response.status}`)
  }
  return response.json()
}

/**
 * 带 JWT token 下载 Excel 文件
 * Java 后端的 /api/common/excel/export/* 需要 admin JWT 认证
 */
export const downloadExcelWithToken = async (url: string, token: string, filename: string = '导出数据.xlsx') => {
  const response = await fetch(url, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${token}`
    }
  })
  if (!response.ok) {
    throw new Error(`下载失败: ${response.status}`)
  }
  const blob = await response.blob()
  // 创建下载链接
  const downloadUrl = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = downloadUrl
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(downloadUrl)
}
