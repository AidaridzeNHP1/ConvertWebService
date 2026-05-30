<template>
  <v-container>
    <v-row>
      <v-col cols="12">
        <h1 class="text-h4 mb-6">История конвертаций</h1>
      </v-col>
    </v-row>

    <v-row>
      <v-col cols="12">
        <v-card>
          <v-data-table
            :headers="headers"
            :items="conversions"
            :loading="loading"
            :items-per-page="10"
            class="elevation-1"
          >
            <template v-slot:item.status="{ item }">
              <v-chip
                :color="getStatusColor(item.status)"
                size="small"
              >
                {{ getStatusText(item.status) }}
              </v-chip>
            </template>

            <template v-slot:item.fileSize="{ item }">
              {{ formatFileSize(item.fileSize) }}
            </template>

            <template v-slot:item.createdAt="{ item }">
              {{ formatDate(item.createdAt) }}
            </template>

            <template v-slot:item.actions="{ item }">
              <v-btn
                v-if="item.status === 'COMPLETED'"
                icon
                size="small"
                color="primary"
                @click="downloadFile(item)"
              >
                <v-icon>mdi-download</v-icon>
              </v-btn>
            </template>
          </v-data-table>
        </v-card>
      </v-col>
    </v-row>

    <v-snackbar
      v-model="showSnackbar"
      :color="snackbarColor"
      timeout="3000"
    >
      {{ snackbarText }}
    </v-snackbar>
  </v-container>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService, conversionService } from '@/services/api'
import type { ConversionHistory } from '@/types'

const router = useRouter()
const conversions = ref<ConversionHistory[]>([])
const loading = ref(true)
const showSnackbar = ref(false)
const snackbarText = ref('')
const snackbarColor = ref('success')

const headers = [
  { title: 'Имя файла', key: 'fileName' },
  { title: 'Исходный формат', key: 'originalFormat' },
  { title: 'Целевой формат', key: 'targetFormat' },
  { title: 'Размер', key: 'fileSize' },
  { title: 'Статус', key: 'status' },
  { title: 'Дата', key: 'createdAt' },
  { title: 'Действия', key: 'actions', sortable: false }
]

const getStatusColor = (status: string) => {
  switch (status) {
    case 'COMPLETED':
      return 'success'
    case 'FAILED':
      return 'error'
    case 'IN_PROGRESS':
      return 'warning'
    default:
      return 'grey'
  }
}

const getStatusText = (status: string) => {
  switch (status) {
    case 'COMPLETED':
      return 'Завершено'
    case 'FAILED':
      return 'Ошибка'
    case 'IN_PROGRESS':
      return 'В процессе'
    default:
      return status
  }
}

const formatFileSize = (bytes: number) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const formatDate = (date: string) => {
  return new Date(date).toLocaleString('ru-RU')
}

const showError = (message: string) => {
  showSnackbar.value = true
  snackbarText.value = message
  snackbarColor.value = 'error'
}

const downloadFile = async (item: ConversionHistory) => {
  try {
    const blob = await conversionService.downloadFile(item.downloadUrl || item.fileUrl || item.fileName)
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = item.fileName
    document.body.appendChild(a)
    a.click()
    window.URL.revokeObjectURL(url)
    document.body.removeChild(a)
  } catch (error) {
    showError(error instanceof Error ? error.message : 'Ошибка при скачивании файла')
  }
}

onMounted(async () => {
  if (!authService.isAuthenticated()) {
    router.push({ path: '/login', query: { redirect: '/history' } })
    return
  }

  try {
    conversions.value = await conversionService.getConversionHistory()
  } catch (error) {
    showError(error instanceof Error ? error.message : 'Ошибка при загрузке истории')
  } finally {
    loading.value = false
  }
})
</script>
