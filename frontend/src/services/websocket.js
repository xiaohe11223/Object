import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { Client } from '@stomp/stompjs'

class WebSocketService {
  constructor() {
    this.stompClient = null
    this.isConnected = false
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 10
    this.reconnectInterval = 3000
    this.userStore = null
    this.processedIds = new Set()
    this.subscriptions = []
  }

  connect() {
    if (!this.userStore) {
      this.userStore = useUserStore()
    }

    if (!['TECH', 'OWNER', 'RECEPTION'].includes(this.userStore.role)) {
      return
    }

    if (this.isConnected) {
      return
    }

    const wsUrl = 'ws://localhost:8080/api/ws'

    this.stompClient = new Client({
      brokerURL: wsUrl,
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000
    })

    this.stompClient.onConnect = () => {
      this.isConnected = true
      this.reconnectAttempts = 0
      this.subscribeToNotifications()
    }

    this.stompClient.onStompError = (frame) => {
      console.error('STOMP协议错误:', frame)
    }

    this.stompClient.onDisconnect = () => {
      this.isConnected = false
      this.scheduleReconnect()
    }

    this.stompClient.activate()
  }

  subscribeToNotifications() {
    if (!this.stompClient || !this.stompClient.connected) return

    this.unsubscribeAll()

    const userId = this.userStore.userId
    if (!userId) return

    // 所有角色统一订阅个人主题（后端按用户ID精准推送）
    const topic = `/topic/notifications/user/${userId}`
    const sub = this.stompClient.subscribe(topic, (message) => {
      try {
        const notification = JSON.parse(message.body)
        this.handleNotification(notification)
      } catch (error) {
        console.error('解析通知消息失败:', error)
      }
    })
    this.subscriptions.push(sub)
  }

  unsubscribeAll() {
    if (this.subscriptions.length > 0) {
      this.subscriptions.forEach(sub => {
        try { sub.unsubscribe() } catch (e) { /* ignore */ }
      })
      this.subscriptions = []
    }
  }

  handleNotification(notification) {
    // 用通知ID去重，防止同一条通知弹出多次
    const notifId = notification.id
    if (notifId && this.processedIds.has(notifId)) {
      return
    }
    if (notifId) {
      this.processedIds.add(notifId)
      // 只保留最近100个ID，避免内存无限增长
      if (this.processedIds.size > 100) {
        const first = this.processedIds.values().next().value
        this.processedIds.delete(first)
      }
    }

    // 弹出提示（只显示标题"新订单"）
    ElMessage({
      message: notification.title || '新订单',
      type: 'info',
      duration: 5000,
      showClose: true
    })

    // 触发全局事件，让消息盒子和仪表盘响应
    window.dispatchEvent(new CustomEvent('newOrderNotification', {
      detail: { notification }
    }))
  }

  scheduleReconnect() {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      return
    }
    this.reconnectAttempts++
    setTimeout(() => {
      if (!this.isConnected) this.connect()
    }, this.reconnectInterval)
  }

  disconnect() {
    if (this.stompClient) {
      this.stompClient.deactivate()
      this.isConnected = false
    }
  }
}

const webSocketService = new WebSocketService()
export default webSocketService
