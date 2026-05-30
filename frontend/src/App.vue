<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/services/api'

const router = useRouter()
const isAuthenticated = ref(authService.isAuthenticated())

const syncAuthState = () => {
  isAuthenticated.value = authService.isAuthenticated()
}

const logout = async () => {
  await authService.logout()
  syncAuthState()
  router.push('/login')
}

onMounted(() => {
  window.addEventListener('auth-changed', syncAuthState)
  window.addEventListener('storage', syncAuthState)
})

onUnmounted(() => {
  window.removeEventListener('auth-changed', syncAuthState)
  window.removeEventListener('storage', syncAuthState)
})
</script>

<template>
  <v-app>
    <v-app-bar color="primary">
      <v-app-bar-title>Конвертер документов</v-app-bar-title>
      <v-spacer />

      <v-btn to="/" text>Главная</v-btn>
      <v-btn v-if="isAuthenticated" to="/convert" text>Конвертировать</v-btn>
      <v-btn v-if="isAuthenticated" to="/history" text>История</v-btn>
      <v-btn v-if="isAuthenticated" to="/profile" text>Профиль</v-btn>
      <v-btn v-if="!isAuthenticated" to="/login" text>Вход</v-btn>
      <v-btn v-else text @click="logout">Выйти</v-btn>
    </v-app-bar>

    <v-main>
      <v-container fluid>
        <router-view />
      </v-container>
    </v-main>

    <v-footer app color="primary" class="text-center d-flex justify-center">
      <span class="text-white">© {{ new Date().getFullYear() }} Конвертер документов</span>
    </v-footer>
  </v-app>
</template>

<style>
.v-application {
  font-family: 'Roboto', sans-serif;
}
</style>
