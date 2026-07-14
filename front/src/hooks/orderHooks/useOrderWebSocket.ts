import { ref, onMounted, onUnmounted } from 'vue'

interface WsMessage {
  type: string
  data: any
  timestamp: number
}

interface NewOrderData {
  orderId: number
  orderNumber: string
  userName: string
  phone: string
  address: string
  amount: number
  status: number
}

interface OrderStatusChangeData {
  orderId: number
  status: number
  statusText: string
  riderName?: string
  riderPhone?: string
}

interface RiderLocationData {
  riderId: number
  lng: number
  lat: number
}

interface NoticeData {
  action: string
  notice: any
}

interface UseOrderWebSocketOptions {
  onNewOrder?: (data: NewOrderData) => void
  onOrderStatusChange?: (data: OrderStatusChangeData) => void
}

export function useOrderWebSocket(options?: UseOrderWebSocketOptions) {
  const ws = ref<WebSocket | null>(null)
  const connected = ref(false)
  const reconnectTimer = ref<number | null>(null)
  const reconnectCount = ref(0)
  const maxReconnectCount = 10
  const heartbeatTimer = ref<number | null>(null)

  const messageHandlers: Record<string, ((data: any) => void)[]> = {
    NEW_ORDER: [],
    ORDER_STATUS_CHANGE: [],
    ORDER_CANCELLED: [],
    RIDER_ACCEPTED: [],
    RIDER_COMPLETED: [],
    RIDER_LOCATION: [],
    SHOP_STATUS_CHANGE: [],
    NOTICE_CHANGE: [],
  }

  if (options?.onNewOrder) {
    messageHandlers.NEW_ORDER.push(options.onNewOrder)
  }
  if (options?.onOrderStatusChange) {
    messageHandlers.ORDER_STATUS_CHANGE.push(options.onOrderStatusChange)
  }

  function getWsUrl(): string {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const host = import.meta.env.VITE_WS_URL || window.location.host || 'localhost:8080'
    return `${protocol}//${host}/ws/order`
  }

  function connect() {
    if (ws.value && ws.value.readyState === WebSocket.OPEN) return

    try {
      ws.value = new WebSocket(getWsUrl())

      ws.value.onopen = () => {
        connected.value = true
        reconnectCount.value = 0
        startHeartbeat()
      }

      ws.value.onmessage = (event: MessageEvent) => {
        try {
          const message: WsMessage = JSON.parse(event.data)
          const handlers = messageHandlers[message.type]
          if (handlers) {
            handlers.forEach(handler => handler(message.data))
          }
        } catch (e) {
          console.error('[WebSocket] 解析消息失败:', e)
        }
      }

      ws.value.onclose = () => {
        connected.value = false
        stopHeartbeat()
        reconnect()
      }

      ws.value.onerror = (err: Event) => {
        console.error('[WebSocket] 连接错误:', err)
      }
    } catch (e) {
      console.error('[WebSocket] 创建连接失败:', e)
      reconnect()
    }
  }

  function reconnect() {
    if (reconnectCount.value >= maxReconnectCount) return
    reconnectCount.value++
    const delay = Math.min(3000 * Math.pow(1.5, reconnectCount.value - 1), 30000)
    reconnectTimer.value = window.setTimeout(() => {
      connect()
    }, delay)
  }

  function startHeartbeat() {
    stopHeartbeat()
    heartbeatTimer.value = window.setInterval(() => {
      if (ws.value && ws.value.readyState === WebSocket.OPEN) {
        ws.value.send(JSON.stringify({ type: 'PING' }))
      }
    }, 30000)
  }

  function stopHeartbeat() {
    if (heartbeatTimer.value !== null) {
      clearInterval(heartbeatTimer.value)
      heartbeatTimer.value = null
    }
  }

  function disconnect() {
    stopHeartbeat()
    if (reconnectTimer.value !== null) {
      clearTimeout(reconnectTimer.value)
      reconnectTimer.value = null
    }
    if (ws.value) {
      ws.value.close()
      ws.value = null
    }
    connected.value = false
  }

  function on(event: string, handler: (data: any) => void) {
    if (messageHandlers[event]) {
      messageHandlers[event].push(handler)
    }
  }

  function off(event: string, handler: (data: any) => void) {
    if (messageHandlers[event]) {
      const idx = messageHandlers[event].indexOf(handler)
      if (idx !== -1) messageHandlers[event].splice(idx, 1)
    }
  }

  onMounted(() => {
    connect()
  })

  onUnmounted(() => {
    disconnect()
  })

  return {
    connected,
    connect,
    disconnect,
    on,
    off,
  }
}

export type {
  WsMessage,
  NewOrderData,
  OrderStatusChangeData,
  RiderLocationData,
  NoticeData,
}