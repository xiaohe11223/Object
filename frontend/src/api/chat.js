import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

export function getHistory() {
  return request({
    url: '/chat/history',
    method: 'get'
  })
}

export function clearHistory() {
  return request({
    url: '/chat/history',
    method: 'delete'
  })
}

export async function sendMessageStream(message, onChunk, onDone, onError) {
  const userStore = useUserStore()
  const token = userStore.token || localStorage.getItem('token')
  let finished = false

  const finish = () => {
    if (!finished) {
      finished = true
      onDone()
    }
  }

  try {
    const response = await fetch('/api/chat/send', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({ message })
    })

    if (!response.ok) {
      const errData = await response.json().catch(() => ({}))
      throw new Error(errData.message || `请求失败 (${response.status})`)
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        const trimmed = line.trim()
        if (!trimmed.startsWith('data:')) continue

        const data = trimmed.slice(5).trim()
        if (!data) continue

        try {
          const parsed = JSON.parse(data)
          if (parsed.type === 'chunk' && parsed.content) {
            onChunk(parsed.content)
          } else if (parsed.type === 'done') {
            finish()
          } else if (parsed.type === 'error') {
            throw new Error(parsed.content || 'AI 服务异常')
          }
        } catch (e) {
          if (e.message && !e.message.includes('JSON')) {
            throw e
          }
        }
      }
    }

    finish()
  } catch (err) {
    if (!finished) {
      finished = true
      onError(err.message || 'AI 服务异常')
    }
  }
}
