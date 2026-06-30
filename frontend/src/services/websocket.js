import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { Client } from '@stomp/stompjs'

/**
 * WebSocket 实时通知服务
 */
class WebSocketService {
  constructor() {
    this.stompClient = null
    this.isConnected = false
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 5
    this.reconnectInterval = 3000 // 3秒重连间隔
    this.userStore = useUserStore()
    this.lastNotificationTime = 0
    this.lastNotificationOrderId = null
    this.processedNotifications = new Set() // 已处理的通知ID
    this.subscriptions = [] // 订阅引用列表
  }

  /**
   * 建立WebSocket连接
   */
  connect() {
    // 所有相关角色都需要WebSocket连接：技师、老板、前台
    if (!['TECH', 'OWNER', 'RECEPTION'].includes(this.userStore.role)) {
      console.log('非目标角色，跳过WebSocket连接:', this.userStore.role)
      return
    }

    if (this.isConnected) {
      console.log('WebSocket已连接，无需重复连接')
      return
    }

    // 前端主动连上后端的“总机”，注意context-path是/api
    const wsUrl = 'ws://localhost:8080/api/ws'

    console.log('正在建立WebSocket连接:', wsUrl)

    this.stompClient = new Client({
      brokerURL: wsUrl,
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      debug: (msg) => {
        console.log('[STOMP Debug]', msg)
      }
    })

    this.stompClient.onConnect = (frame) => {
      console.log('WebSocket连接成功:', frame)
      this.isConnected = true
      this.reconnectAttempts = 0

      // 订阅订单通知主题
      this.subscribeToOrderNotifications()

      // 显示连接成功的提示
      ElMessage.success('实时通知已连接')
    }

    this.stompClient.onStompError = (frame) => {
      console.error('STOMP协议错误:', frame)
      ElMessage.error('实时通知连接异常')
    }

    this.stompClient.onDisconnect = () => {
      console.log('WebSocket连接断开')
      this.isConnected = false
      this.scheduleReconnect()
    }

    //使用 STOMP 协议连接
    this.stompClient.activate()
  }

  /**
   * 订阅订单通知
   */
  subscribeToOrderNotifications() {
    if (!this.stompClient || !this.stompClient.connected) {
      return
    }

    try {
      // 先取消所有旧的订阅，避免重复
      this.unsubscribeAll()

      // 打印userStore的完整信息，用于调试
      console.log('=== 用户信息调试 ===')
      console.log('userStore:', this.userStore)
      console.log('userStore.role:', this.userStore.role)
      console.log('userStore.userId:', this.userStore.userId)
      console.log('userStore.userId类型:', typeof this.userStore.userId)

      // 根据当前用户角色订阅对应的通知主题
      const userRole = this.userStore.role
      const userId = this.userStore.userId

      console.log('订阅通知 - 用户角色:', userRole, '用户ID:', userId, 'ID类型:', typeof userId)

      // 店长和前台订阅角色主题，STOMP 的订阅操作
      if (userRole === 'OWNER' || userRole === 'RECEPTION') {
        const sub = this.stompClient.subscribe(`/topic/notifications/${userRole}`, (message) => {
          try {
            const notification = JSON.parse(message.body)
            console.log('收到角色通知:', notification)
            this.handleOrderNotification(notification)//弹出element plus提示框
          } catch (error) {
            console.error(`解析${userRole}角色通知消息失败:`, error)
          }
        })
        this.subscriptions.push(sub)
        console.log(`已订阅${userRole}角色的通知主题`)
      }

      // 技师订阅自己的用户ID主题
      if (userRole === 'TECH' && userId) {
        const userIdStr = String(userId)
        const topic = `/topic/notifications/user/${userIdStr}`
        console.log(`技师订阅主题: ${topic}`)
        const sub = this.stompClient.subscribe(topic, (message) => {
          try {
            const notification = JSON.parse(message.body)
            console.log('收到用户通知:', notification)
            this.handleOrderNotification(notification)
          } catch (error) {
            console.error(`解析用户${userIdStr}通知消息失败:`, error)
          }
        })
        this.subscriptions.push(sub)
        console.log(`已订阅用户${userIdStr}的通知主题`)
      }

      // 注意：不再订阅全局通知主题，避免重复
      console.log('订阅完成，共订阅', this.subscriptions.length, '个主题')

    } catch (error) {
      console.error('订阅订单通知失败:', error)
    }
  }

  /**
   * 取消所有订阅
   */
  unsubscribeAll() {
    if (this.subscriptions && this.subscriptions.length > 0) {
      console.log('取消', this.subscriptions.length, '个旧订阅')
      this.subscriptions.forEach(sub => {
        try {
          sub.unsubscribe()
        } catch (e) {
          console.warn('取消订阅失败:', e)
        }
      })
      this.subscriptions = []
    }
  }

  /**
   * 处理订单通知
   */
  handleOrderNotification(notification) {
    console.log('收到订单通知:', notification)

    // 从通知中提取订单ID
    let orderId = null
    if (notification.content) {
      const match = notification.content.match(/订单 #(\d+)/)
      if (match) {
        orderId = parseInt(match[1])
      }
    }

    // 生成通知唯一ID
    const notificationId = `${notification.type}_${orderId}_${notification.title}_${Date.now()}`
    
    // 检查是否已经处理过相同的通知（在2秒内）
    const now = Date.now()
    if (orderId && this.lastNotificationOrderId === orderId && 
        (now - this.lastNotificationTime) < 2000) {
      console.log('检测到重复通知，跳过处理:', notification)
      return
    }

    // 更新最后通知记录
    this.lastNotificationOrderId = orderId
    this.lastNotificationTime = now

    // 显示通知
    if (typeof ElMessage !== 'undefined') {
      ElMessage({
        message: notification.title || '有新订单',
        type: 'info',
        duration: 5000,
        showClose: true
      })
    }

    // 触发全局事件
    const event = new CustomEvent('newOrderNotification', {
      detail: {
        notification,
        timestamp: now
      }
    })
    window.dispatchEvent(event)
  }

  /**
   * 计划重连
   */
  scheduleReconnect() {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.error('达到最大重连次数，停止重连')
      ElMessage.error('实时通知连接失败，请刷新页面重试')
      return
    }

    this.reconnectAttempts++
    console.log(`尝试第 ${this.reconnectAttempts} 次重连...`)

    setTimeout(() => {
      if (!this.isConnected) {
        this.connect()
      }
    }, this.reconnectInterval)
  }

  /**
   * 断开连接
   */
  disconnect() {
    if (this.stompClient) {
      this.stompClient.deactivate()
      this.isConnected = false
      console.log('WebSocket连接已断开')
    }
  }

  /**
   * 获取连接状态
   */
  getConnectionStatus() {
    return {
      isConnected: this.isConnected,
      reconnectAttempts: this.reconnectAttempts,
      userRole: this.userStore.role
    }
  }
}

// 创建单例实例
const webSocketService = new WebSocketService()

export default webSocketService
