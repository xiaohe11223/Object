<template>
  <div class="container">
    <div class="logo">
      <div class="logo-icon">🚗</div>
      <h1>汽车维修经营管理系统</h1>
      <p>Car Repair Management System</p>
    </div>

    <form @submit.prevent="handleLogin">
      <div class="form-group">
        <label for="username">用户名</label>
        <input
          type="text"
          id="username"
          v-model="loginForm.username"
          placeholder="请输入账号"
          autocomplete="username"
          @keypress="handleEnter"
        >
      </div>

      <div class="form-group">
        <label for="password">密码</label>
        <input
          type="password"
          id="password"
          v-model="loginForm.password"
          placeholder="请输入密码"
          autocomplete="current-password"
          @keypress="handleEnter"
        >
      </div>

      <div class="form-options">
        <label class="remember-me">
          <input type="checkbox" id="remember" v-model="rememberMe">
          记住我
        </label>
        <a href="#" class="forgot-password" @click.prevent="handleForgot">忘记密码?</a>
      </div>

      <button type="submit" class="btn-login" :disabled="loading">
        {{ loading ? '登录中...' : '登 录' }}
      </button>
    </form>

    <div class="footer">
      <p>© 2026 汽车维修经营管理系统 | <a href="https://v8.chaoxing.com/">帮助中心</a></p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { login } from '@/api/auth'
import '@/assets/css/login.css'

const router = useRouter()
const userStore = useUserStore()

const loginForm = ref({
  username: '',
  password: ''
})

const loading = ref(false)
const rememberMe = ref(false)

// 组件挂载时添加登录页面样式类
onMounted(() => {
  document.body.classList.add('login-page')
  // 检查是否有记住的用户名
  const savedUsername = localStorage.getItem('rememberedUsername')
  if (savedUsername) {
    loginForm.value.username = savedUsername
    rememberMe.value = true
  }
})

// 组件卸载时移除登录页面样式类
onUnmounted(() => {
  document.body.classList.remove('login-page')
})

const handleEnter = (e) => {
  if (e.key === 'Enter') {
    handleLogin()
  }
}

const handleForgot = () => {
  ElMessage.info('请联系系统管理员重置密码')
}

const handleLogin = async () => {
  const { username, password } = loginForm.value

  if (!username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!password) {
    ElMessage.warning('请输入密码')
    return
  }

  loading.value = true
  try {
    const res = await login({ username, password })
    userStore.setUserInfo(res.data)

    // 记住我功能
    if (rememberMe.value) {
      localStorage.setItem('rememberedUsername', username)
    } else {
      localStorage.removeItem('rememberedUsername')
    }

    ElMessage.success('登录成功')
    // 超级管理员直接跳转到员工管理
    if (res.data.userId === 999999) {
      router.push('/accounts')
    } else {
      router.push('/')
    }
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
/* scoped样式为空，所有样式都在login.css中定义 */
</style>
