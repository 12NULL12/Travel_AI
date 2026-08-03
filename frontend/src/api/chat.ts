import { apiFetch, responseError } from './http'

export type StreamEventName = 'message' | 'status' | 'error'

export interface StreamEvent {
  name: StreamEventName
  data: string
}

interface ChatRequest {
  message: string
  sessionId: string
}

export interface ChatSessionSummary {
  id: string
  title: string
  createdAt: string
  updatedAt: string
}

export interface ChatHistoryMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
  createdAt: string
}

async function readJson<T>(url: string): Promise<T> {
  const response = await apiFetch(url)
  if (!response.ok) throw new Error('历史会话加载失败')
  return response.json() as Promise<T>
}

export function fetchChatSessions(): Promise<ChatSessionSummary[]> {
  return readJson('/api/chat/sessions')
}

export function fetchChatMessages(sessionId: string): Promise<ChatHistoryMessage[]> {
  return readJson(`/api/chat/sessions/${encodeURIComponent(sessionId)}/messages`)
}

export async function renameChatSession(sessionId: string, title: string): Promise<void> {
  const response = await apiFetch(`/api/chat/sessions/${encodeURIComponent(sessionId)}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ title }),
  })
  if (!response.ok) throw new Error('重命名失败')
}

export async function deleteChatSession(sessionId: string): Promise<void> {
  const response = await apiFetch(`/api/chat/sessions/${encodeURIComponent(sessionId)}`, { method: 'DELETE' })
  if (!response.ok) throw new Error('删除会话失败')
}

export interface MapContext { destinations: string[] }
export interface AmapConfig { key: string; securityCode: string }

export function fetchMapContext(sessionId: string): Promise<MapContext> {
  return readJson(`/api/map/context/${encodeURIComponent(sessionId)}`)
}

export function fetchAmapConfig(): Promise<AmapConfig> {
  return readJson('/api/map/config')
}

function parseEvent(raw: string): StreamEvent {
  let name: StreamEventName = 'message'
  const data: string[] = []

  raw.split('\n').forEach((line) => {
    if (line.startsWith('event:')) {
      name = line.slice(6).trim() as StreamEventName
    }
    if (line.startsWith('data:')) {
      data.push(line.slice(5).replace(/^ /, ''))
    }
  })

  return { name, data: data.join('\n') }
}

export async function streamChat(
  request: ChatRequest,
  onEvent: (event: StreamEvent) => void,
): Promise<void> {
  const response = await apiFetch('/api/chat/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
    },
    body: JSON.stringify(request),
  })

  if (!response.ok || !response.body) {
    throw await responseError(response, '无法连接规划服务')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  const consume = (raw: string) => {
    if (!raw.trim()) return
    onEvent(parseEvent(raw))
  }

  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true }).replace(/\r/g, '')
    const blocks = buffer.split('\n\n')
    buffer = blocks.pop() ?? ''
    blocks.forEach(consume)
  }

  buffer += decoder.decode().replace(/\r/g, '')
  consume(buffer)
}
