import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userId = ref(parseInt(localStorage.getItem('userId')) || '')
  const username = ref(localStorage.getItem('username') || '')
  const name = ref(localStorage.getItem('name') || '')
  const role = ref(localStorage.getItem('role') || '')
  const storeId = ref(parseInt(localStorage.getItem('storeId')) || '')
  const storeName = ref(localStorage.getItem('storeName') || '')

  function setUserInfo(data) {
    token.value = data.token
    userId.value = data.userId
    username.value = data.username
    name.value = data.name
    role.value = data.role
    storeId.value = data.storeId || ''
    storeName.value = data.storeName || ''

    localStorage.setItem('token', data.token)
    localStorage.setItem('userId', data.userId)
    localStorage.setItem('username', data.username)
    localStorage.setItem('name', data.name)
    localStorage.setItem('role', data.role)
    if (data.storeId != null) {
      localStorage.setItem('storeId', data.storeId)
    } else {
      localStorage.removeItem('storeId')
    }
    if (data.storeName) {
      localStorage.setItem('storeName', data.storeName)
    }
  }

  function clearUserInfo() {
    token.value = ''
    userId.value = ''
    username.value = ''
    name.value = ''
    role.value = ''
    storeId.value = ''
    storeName.value = ''

    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('username')
    localStorage.removeItem('name')
    localStorage.removeItem('role')
    localStorage.removeItem('storeId')
    localStorage.removeItem('storeName')
  }

  function setStoreId(newStoreId, newStoreName) {
    storeId.value = newStoreId
    storeName.value = newStoreName || ''
    localStorage.setItem('storeId', newStoreId)
    if (newStoreName) {
      localStorage.setItem('storeName', newStoreName)
    }
  }

  return {
    token,
    userId,
    username,
    name,
    role,
    storeId,
    storeName,
    setUserInfo,
    clearUserInfo,
    setStoreId
  }
})
