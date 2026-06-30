<template>
  <el-container class="layout-container">
    <el-header class="header">
      <div class="header-left">
        <span class="title">汽车维修经营管理平台</span>
      </div>
      <div class="header-right">
        <!-- 消息盒子 -->
        <el-popover
          placement="bottom-end"
          :width="300"
          trigger="click"
          v-model:visible="messageBoxVisible"
        >
          <template #reference>
            <el-badge :is-dot="hasUnreadMessages" style="margin-right: 16px; cursor: pointer;">
              <el-icon><Bell /></el-icon>
            </el-badge>
          </template>
          <div class="message-box">
            <div class="message-header">
              <span>消息通知</span>
              <el-button link size="small" @click="markAllAsRead">全部已读</el-button>
            </div>
            <div class="message-list">
              <div
                v-for="(message, index) in messages"
                :key="index"
                :class="['message-item', message.read ? 'read' : 'unread']"
                @click="markMessageAsRead(index)"
              >
                <div class="message-content">
                  <div class="message-text">{{ message.content }}</div>
                  <div class="message-time">{{ formatTime(message.timestamp) }}</div>
                </div>
                <el-icon v-if="!message.read" class="unread-dot"><WarningFilled /></el-icon>
              </div>
              <div v-if="messages.length === 0" class="no-messages">
                暂无消息
              </div>
            </div>
          </div>
        </el-popover>

        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-icon><User /></el-icon>
            <span>{{ userStore.username }}</span>
            <span class="store-tag" v-if="userStore.storeName">{{ userStore.storeName }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="changePassword">修改密码</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>
    <el-container>
      <el-aside width="200px" class="aside">
        <el-menu
          :default-active="activeMenu"
          router
          class="menu"
        >
          <!-- 超级管理员只显示员工管理 -->
          <template v-if="isSuperUser">
            <el-menu-item index="/accounts">
              <el-icon><User /></el-icon>
              <span>员工管理</span>
            </el-menu-item>
          </template>

          <!-- 普通用户的菜单 -->
          <template v-else>
            <el-menu-item index="/dashboard">
              <el-icon><House /></el-icon>
              <span>首页</span>
            </el-menu-item>

            <!-- 只有OWNER可见 -->
            <el-menu-item index="/stores" v-if="userStore.role === 'OWNER'">
              <el-icon><Shop /></el-icon>
              <span>门店管理</span>
            </el-menu-item>
            <el-menu-item index="/accounts" v-if="userStore.role === 'OWNER'">
              <el-icon><User /></el-icon>
              <span>员工管理</span>
            </el-menu-item>

            <!-- OWNER和RECEPTION可见 -->
            <el-menu-item index="/customers" v-if="userStore && userStore.role && ['OWNER', 'RECEPTION'].includes(userStore.role)">
              <el-icon><UserFilled /></el-icon>
              <span>客户管理</span>
            </el-menu-item>
            <el-menu-item index="/vehicles" v-if="userStore && userStore.role && ['OWNER', 'RECEPTION'].includes(userStore.role)">
              <el-icon><Van /></el-icon>
              <span>车辆管理</span>
            </el-menu-item>

            <!-- 所有角色可见，但权限不同 -->
            <el-menu-item index="/parts" v-if="userStore">
              <el-icon><Box /></el-icon>
              <span>配件管理</span>
            </el-menu-item>

            <!-- OWNER、RECEPTION、TECH可见 -->
            <el-menu-item index="/orders" v-if="userStore && ['OWNER', 'RECEPTION', 'TECH'].includes(userStore.role)">
              <el-icon><Document /></el-icon>
              <span>维修订单</span>
            </el-menu-item>

            <!-- OWNER和FINANCE可见 -->
            <el-menu-item index="/inventory-logs" v-if="['OWNER', 'FINANCE'].includes(userStore.role)">
              <el-icon><List /></el-icon>
              <span>库存记录</span>
            </el-menu-item>
            <el-menu-item index="/finance" v-if="['OWNER', 'FINANCE'].includes(userStore.role)">
              <el-icon><Money /></el-icon>
              <span>财务管理</span>
            </el-menu-item>
          </template>
        </el-menu>
      </el-aside>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>

    <!-- 修改密码对话框 -->
    <el-dialog v-model="changePasswordDialogVisible" title="修改密码" width="450px">
      <el-form :model="passwordForm" :rules="passwordRules" ref="passwordFormRef" label-width="100px">
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入旧密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmNewPassword">
          <el-input v-model="passwordForm.confirmNewPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="changePasswordDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleChangePassword" :loading="changePasswordLoading">确定</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { Bell, User, WarningFilled } from '@element-plus/icons-vue'
import { changePassword } from '@/api/account'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 判断是否是超级管理员
const isSuperUser = computed(() => userStore.userId === 999999)

// 修改密码相关
const changePasswordDialogVisible = ref(false)
const changePasswordLoading = ref(false)
const passwordFormRef = ref()
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmNewPassword: ''
})

// 监听旧密码变化，当旧密码改变时重新验证新密码
watch(() => passwordForm.value.oldPassword, () => {
  if (passwordFormRef.value && passwordForm.value.newPassword) {
    passwordFormRef.value.validateField('newPassword')
  }
})

// 验证确认密码是否一致
const validateConfirmPassword = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.value.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

// 验证新密码不能与旧密码相同
const validateNewPasswordNotSame = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请输入新密码'))
  } else if (value === passwordForm.value.oldPassword) {
    callback(new Error('新密码不能与旧密码相同'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { validator: validateNewPasswordNotSame, trigger: 'blur' }
  ],
  confirmNewPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 消息盒子状态
const messageBoxVisible = ref(false)
const messages = ref([])
const hasUnreadMessages = ref(false)

// 格式化时间
const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  return date.toLocaleString('zh-CN', {
    month: 'numeric',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 标记单个消息为已读
const markMessageAsRead = (index) => {
  messages.value[index].read = true
  updateUnreadStatus()
  if (!messageBoxVisible.value) {
    messageBoxVisible.value = true
  }
}

// 标记所有消息为已读
const markAllAsRead = () => {
  messages.value.forEach(msg => msg.read = true)
  updateUnreadStatus()
}

// 更新未读状态
const updateUnreadStatus = () => {
  hasUnreadMessages.value = messages.value.some(msg => !msg.read)
}

// 处理新订单通知
const handleNewOrderNotification = (event) => {
  const now = Date.now()
  
  // 获取notification对象（可能在event.detail.notification中，或者直接是notification）
  let notification
  if (event.detail && event.detail.notification) {
    notification = event.detail.notification
  } else if (event.notification) {
    notification = event.notification
  } else {
    notification = event
  }

  // 从通知中提取订单ID用于去重
  let orderId = null
  if (notification.content) {
    const match = notification.content.match(/订单 #(\d+)/)
    if (match) {
      orderId = parseInt(match[1])
    }
  }

  // 检查是否已经通知过（最近30秒内不重复）
  const alreadyNotified = messages.value.some(msg =>
    msg.orderId === orderId && (now - msg.timestamp < 30000)
  )

  if (alreadyNotified) {
    console.log('检测到重复消息通知，跳过:', notification)
    return
  }

  // 所有角色都需要收到订单通知：老板、技师、前台
  if (!['OWNER', 'TECH', 'RECEPTION'].includes(userStore.role)) {
    console.log('非目标角色，跳过通知:', userStore.role)
    return
  }

  const newMessage = {
    content: notification.content || notification.title || '有新订单待处理',
    timestamp: now,
    read: false,
    type: 'ORDER_NOTIFICATION',
    orderId: orderId
  }

  // 添加到消息列表（限制最多20条）
  if (messages.value.length >= 20) {
    messages.value.pop() // 移除最旧的消息
  }
  messages.value.unshift(newMessage)
  updateUnreadStatus()

  // 注意：不再这里显示ElMessage，完全由websocket.js处理显示
  // 避免双重通知
}

// 初始化消息系统
const initMessageSystem = () => {
  // 监听新订单通知（来自Orders.vue和WebSocket服务）
  window.addEventListener('newOrderNotification', handleNewOrderNotification)

  // 监听WebSocket模拟通知（当STOMP不可用时）
  window.addEventListener('websocketOrderNotification', handleNewOrderNotification)
  window.addEventListener('simulatedOrderNotification', handleNewOrderNotification)

  // 对于技师角色，显示欢迎信息
  if (userStore.role === 'TECH') {
    console.log('实时通知系统已启用')
  }

  // 启动WebSocket连接（技师、老板、前台角色都需要）
  if (['TECH', 'OWNER', 'RECEPTION'].includes(userStore.role)) {
    try {
      import('@/services/websocket').then(({ default: webSocketService }) => {
        webSocketService.connect()
      }).catch(error => {
        console.warn('WebSocket连接失败:', error)
      })
    } catch (error) {
      console.warn('WebSocket初始化失败:', error)
    }
  }
}

// 组件挂载时初始化
onMounted(() => {
  initMessageSystem()
})

// 组件卸载时清理
onUnmounted(() => {
  window.removeEventListener('newOrderNotification', handleNewOrderNotification)
})

const activeMenu = computed(() => route.path)

const handleCommand = (command) => {
  if (command === 'logout') {
    userStore.clearUserInfo()
    router.push('/login')
  } else if (command === 'changePassword') {
    // 重置表单
    passwordForm.value = {
      oldPassword: '',
      newPassword: '',
      confirmNewPassword: ''
    }
    changePasswordDialogVisible.value = true
  }
}

const handleChangePassword = async () => {
  if (!passwordFormRef.value) return

  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      changePasswordLoading.value = true
      try {
        await changePassword(passwordForm.value.oldPassword, passwordForm.value.newPassword)
        ElMessage.success('密码修改成功，请重新登录')
        changePasswordDialogVisible.value = false
        // 修改成功后退出登录
        userStore.clearUserInfo()
        router.push('/login')
      } catch (error) {
        console.error(error)
      } finally {
        changePasswordLoading.value = false
      }
    }
  })
}
</script>

<style scoped>
/* ========== 整体布局容器 ========== */
.layout-container {
  height: 100vh;            /* 占满整个视口高度 */
}

/* ========== 顶部导航栏 ========== */
.header {
  display: flex;            /* 弹性布局，让左右两部分横排 */
  justify-content: space-between; /* 两端对齐：左侧标题，右侧用户信息 */
  align-items: center;       /* 垂直居中对齐 */
  background: #409eff;       /* 蓝色背景（Element Plus 主题色） */
  color: white;              /* 文字白色 */
  padding: 0 20px;           /* 左右内边距20px，上下0 */
}

/* 左侧标题区域 */
.header-left .title {
  font-size: 28px;           /* 标题字体大小 */
  font-weight: bold;         /* 粗体 */
}

/* 右侧用户区域容器（用于点击下拉菜单） */
.header-right {
  cursor: pointer;           /* 鼠标悬浮显示手型，提示可点击 */
}

/* ========== 用户信息展示区域（含图标、用户名、门店名） ========== */
.user-info {
  display: flex;             /* 横向排列 */
  align-items: center;       /* 垂直居中 */
  gap: 8px;                 /* 子元素间距8px */
}

/* 用户信息中的图标（通常是 User 图标） */
.user-info .el-icon {
  font-size: 24px;           /* 将图标字体从默认16px放大到24px */
}

/* 用户信息中的文字（用户名和门店名） */
.user-info span {
  font-size: 18px;           /* 文字大小从默认14px放大到18px */
}

/* 门店标签样式（额外装饰） */
.store-tag {
  background: rgba(255, 255, 255, 0.2); /* 半透白背景 */
  padding: 2px 8px;          /* 上下2px，左右8px内边距 */
  border-radius: 4px;        /* 小圆角 */
  font-size: 12px;           /* 标签内文字默认12px（稍小） */
  margin-left: 4px;          /* 与用户名保持左间距 */
}

/* ========== 消息盒子下拉面板样式（用于通知列表） ========== */
.message-box {
  max-height: 400px;         /* 最大高度400px，超出滚动 */
  overflow-y: auto;          /* 垂直方向滚动 */
}

.message-header {
  display: flex;             /* 标题行横向布局 */
  justify-content: space-between; /* 两端对齐（如“消息”和“全部已读”按钮） */
  align-items: center;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5; /* 下边框分割线 */
  margin-bottom: 8px;
}

.message-list {
  max-height: 300px;         /* 消息列表最大高度 */
}

.message-item {
  padding: 8px 0;            /* 上下8px，左右0内边距 */
  cursor: pointer;           /* 手型光标 */
  border-bottom: 1px solid #f0f0f0; /* 浅色分割线 */
  transition: background-color 0.2s; /* 背景色变化过渡动画 */
}

.message-item:hover {
  background-color: #f5f7fa; /* 悬浮时浅灰背景 */
}

/* 未读消息项样式 */
.message-item.unread {
  background-color: #ecf5ff; /* 淡蓝色背景 */
  border-left: 3px solid #409eff; /* 左侧蓝色边框强调 */
  padding-left: 5px;          /* 微调左内边距，避免文字贴边 */
}

/* 已读消息项样式 */
.message-item.read {
  opacity: 0.7;              /* 降低透明度，视觉上弱化 */
}

.message-content {
  display: flex;
  flex-direction: column;    /* 消息内容纵向排列（文本在上，时间在下） */
  gap: 4px;
}

.message-text {
  font-size: 14px;
  color: #303133;            /* 深灰色文字 */
}

.message-time {
  font-size: 12px;
  color: #909399;            /* 浅灰色时间 */
}

.no-messages {
  text-align: center;
  padding: 20px;
  color: #909399;
  font-size: 14px;
}

.unread-dot {
  color: #409eff;            /* 蓝色未读红点（或标识） */
  font-size: 12px;
}

/* 铃铛图标（消息入口） */
.el-badge .el-icon {
  font-size: 24px;           /* 原默认约16px，放大到24px */
}
/* 消息列表中的未读点图标（WarningFilled） */
.message-item .unread-dot {
  font-size: 18px;           /* 适当放大，让未读标识更明显 */
}

/* ========== 左侧菜单区域 ========== */
.aside {
  background: #f5f5f5;       /* 浅灰色背景 */
}

.menu {
  border-right: none;        /* 去掉菜单右侧边框，更干净 */
  height: 100%;              /* 高度撑满父容器 */
}

/* 菜单项样式优化 */
.el-menu-item {
  font-size: 18px !important;      /* 菜单文字18px */
  height: 56px !important;         /* 菜单项高度56px */
  line-height: 56px !important;    /* 行高与高度一致，垂直居中 */
  transition: all var(--transition-normal); /* 使用CSS变量定义的过渡（需全局定义） */
}

.el-menu-item:hover {
  background-color: rgba(64, 158, 255, 0.1) !important; /* 悬浮时淡蓝色背景 */
}

.el-menu-item.is-active {
  background-color: rgba(64, 158, 255, 0.2) !important; /* 激活时稍深蓝背景 */
  color: #409eff !important;      /* 激活项文字蓝色 */
}

/* ========== 主要内容区域 ========== */
.main {
  padding: 24px;             /* 内边距24px，内容不贴边 */
  background: #f0f2f5;       /* 浅灰背景，与菜单区分 */
}
</style>