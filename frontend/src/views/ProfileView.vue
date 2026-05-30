<template>
  <v-container>
    <v-row justify="center">
      <v-col cols="12" md="8">
        <v-card class="pa-6">
          <v-card-title class="text-h4 mb-6">Профиль пользователя</v-card-title>

          <v-card-text>
            <v-form ref="form" v-model="isFormValid">
              <v-row>
                <v-col cols="12" md="6">
                  <v-text-field v-model="profile.firstName" label="Имя" :disabled="!isEditing" />
                </v-col>
                <v-col cols="12" md="6">
                  <v-text-field v-model="profile.lastName" label="Фамилия" :disabled="!isEditing" />
                </v-col>
                <v-col cols="12" md="6">
                  <v-text-field v-model="profile.username" label="Имя пользователя" disabled />
                </v-col>
                <v-col cols="12" md="6">
                  <v-text-field
                    v-model="profile.email"
                    label="Email"
                    :rules="[requiredRule, emailRule]"
                    :disabled="!isEditing"
                  />
                </v-col>
              </v-row>

              <v-row>
                <v-col cols="12" md="6">
                  <v-text-field v-model="profile.totalConversions" label="Всего конвертаций" disabled />
                </v-col>
                <v-col cols="12" md="6">
                  <v-text-field v-model="profile.lastLogin" label="Последний вход" disabled />
                </v-col>
              </v-row>

              <v-row v-if="isEditing">
                <v-col cols="12">
                  <v-text-field
                    v-model="newPassword"
                    label="Новый пароль"
                    type="password"
                    :rules="[passwordRule]"
                  />
                </v-col>
              </v-row>
            </v-form>
          </v-card-text>

          <v-card-actions class="justify-end">
            <v-btn v-if="!isEditing" color="primary" @click="startEditing">
              Редактировать
            </v-btn>
            <template v-else>
              <v-btn color="error" class="mr-2" @click="cancelEditing">Отмена</v-btn>
              <v-btn color="success" :disabled="!isFormValid" :loading="loading" @click="saveProfile">
                Сохранить
              </v-btn>
            </template>
          </v-card-actions>
        </v-card>
      </v-col>
    </v-row>

    <v-snackbar v-model="showSnackbar" :color="snackbarColor" timeout="3000">
      {{ snackbarText }}
    </v-snackbar>
  </v-container>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { authService } from '@/services/api'
import type { UserProfile } from '@/types'

const profile = ref<UserProfile>({
  id: 0,
  username: '',
  email: '',
  firstName: '',
  lastName: '',
  role: '',
  totalConversions: 0,
  lastLogin: '',
  createdAt: ''
})

const isEditing = ref(false)
const isFormValid = ref(false)
const loading = ref(false)
const newPassword = ref('')
const showSnackbar = ref(false)
const snackbarText = ref('')
const snackbarColor = ref('success')

const requiredRule = (value: string) => !!value || 'Обязательное поле'
const emailRule = (value: string) => /.+@.+\..+/.test(value) || 'Некорректный email'
const passwordRule = (value: string) => !value || value.length >= 6 || 'Минимум 6 символов'

const startEditing = () => {
  isEditing.value = true
  newPassword.value = ''
}

const cancelEditing = () => {
  isEditing.value = false
  newPassword.value = ''
  loadProfile()
}

const saveProfile = async () => {
  if (!isFormValid.value) return

  loading.value = true
  try {
    const updatedProfile = await authService.updateProfile({
      email: profile.value.email,
      firstName: profile.value.firstName,
      lastName: profile.value.lastName,
      ...(newPassword.value && { password: newPassword.value })
    })

    profile.value = updatedProfile
    isEditing.value = false
    newPassword.value = ''
    showSnackbar.value = true
    snackbarText.value = 'Профиль успешно обновлен'
    snackbarColor.value = 'success'
  } catch (error) {
    showSnackbar.value = true
    snackbarText.value = 'Ошибка при обновлении профиля'
    snackbarColor.value = 'error'
  } finally {
    loading.value = false
  }
}

const loadProfile = async () => {
  try {
    profile.value = await authService.getProfile()
  } catch (error) {
    showSnackbar.value = true
    snackbarText.value = 'Ошибка при загрузке профиля'
    snackbarColor.value = 'error'
  }
}

onMounted(loadProfile)
</script>
