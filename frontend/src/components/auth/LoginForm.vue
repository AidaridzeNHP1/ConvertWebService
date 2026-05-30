<template>
  <v-card class="login-form elevation-3">
    <v-card-title class="text-h4 text-center mb-6 pt-6">
      {{ isRegisterMode ? 'Регистрация' : 'Вход в систему' }}
    </v-card-title>

    <v-card-text>
      <v-form ref="form" v-model="isFormValid" @submit.prevent="handleSubmit">
        <v-row v-if="isRegisterMode">
          <v-col cols="12" md="6">
            <v-text-field
              v-model="firstName"
              label="Имя"
              :rules="[requiredRule]"
              required
              variant="outlined"
            />
          </v-col>
          <v-col cols="12" md="6">
            <v-text-field
              v-model="lastName"
              label="Фамилия"
              :rules="[requiredRule]"
              required
              variant="outlined"
            />
          </v-col>
        </v-row>

        <v-text-field
          v-model="username"
          :label="isRegisterMode ? 'Имя пользователя' : 'Имя пользователя или email'"
          :rules="[requiredRule]"
          required
          variant="outlined"
          class="mb-4"
        />

        <v-text-field
          v-if="isRegisterMode"
          v-model="email"
          label="Email"
          :rules="[requiredRule, emailRule]"
          required
          variant="outlined"
          class="mb-4"
        />

        <v-text-field
          v-model="password"
          label="Пароль"
          type="password"
          :rules="[requiredRule, passwordRule]"
          required
          variant="outlined"
          class="mb-4"
        />

        <v-alert v-if="error" type="error" class="mb-4" variant="tonal">
          {{ error }}
        </v-alert>

        <v-btn
          type="submit"
          color="primary"
          block
          :loading="loading"
          :disabled="!isFormValid"
          class="mt-4"
          size="large"
        >
          {{ isRegisterMode ? 'Зарегистрироваться' : 'Войти' }}
        </v-btn>

        <v-btn variant="text" block class="mt-3" @click="toggleMode">
          {{ isRegisterMode ? 'Уже есть аккаунт? Войти' : 'Нет аккаунта? Зарегистрироваться' }}
        </v-btn>
      </v-form>
    </v-card-text>
  </v-card>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authService } from '@/services/api'

const router = useRouter()
const route = useRoute()
const form = ref()
const isFormValid = ref(false)
const isRegisterMode = ref(false)
const username = ref('')
const email = ref('')
const firstName = ref('')
const lastName = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

const requiredRule = (value: string) => !!value || 'Обязательное поле'
const emailRule = (value: string) => /.+@.+\..+/.test(value) || 'Некорректный email'
const passwordRule = (value: string) => value.length >= 6 || 'Минимум 6 символов'

const toggleMode = () => {
  isRegisterMode.value = !isRegisterMode.value
  error.value = ''
}

const handleSubmit = async () => {
  if (!isFormValid.value) return

  loading.value = true
  error.value = ''

  try {
    if (isRegisterMode.value) {
      await authService.register({
        username: username.value,
        email: email.value,
        firstName: firstName.value,
        lastName: lastName.value,
        password: password.value
      })
    } else {
      await authService.login({
        username: username.value,
        password: password.value
      })
    }

    const redirect = typeof route.query.redirect === 'string'
      ? route.query.redirect
      : '/profile'
    router.push(redirect)
  } catch (err) {
    error.value = isRegisterMode.value
      ? 'Не удалось зарегистрироваться. Проверьте данные.'
      : 'Неверное имя пользователя/email или пароль'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-form {
  width: 100%;
  margin: 0 auto;
  padding: 1rem;
  border-radius: 8px;
}

@media (min-width: 600px) {
  .login-form {
    padding: 2rem;
  }
}

.v-card-title {
  font-weight: 500;
}
</style>
