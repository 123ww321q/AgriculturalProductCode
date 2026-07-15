import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  const user = ref(JSON.parse(localStorage.getItem('user') || '{}'))
  
  const isLoggedIn = computed(() => !!user.value.username)
  const isAdmin = computed(() => user.value.role === 'ADMIN')
  const fullName = computed(() => user.value.fullName || '')
  const role = computed(() => user.value.role || '')
  
  function setUser(userData) {
    user.value = userData
    localStorage.setItem('user', JSON.stringify(userData))
  }
  
  function logout() {
    user.value = {}
    localStorage.removeItem('user')
  }
  
  return {
    user,
    isLoggedIn,
    isAdmin,
    fullName,
    role,
    setUser,
    logout
  }
})
