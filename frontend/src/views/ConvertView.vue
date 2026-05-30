<template>
  <v-container>
    <v-row justify="center">
      <v-col cols="12" md="8">
        <FileUploader @file-selected="handleFileSelected" />

        <ConversionForm
          v-if="selectedFile"
          :source-format="sourceFormat"
          @convert="handleConvert"
        />

        <v-snackbar
          v-model="showSnackbar"
          :color="snackbarColor"
          timeout="3000"
        >
          {{ snackbarText }}
        </v-snackbar>
      </v-col>
    </v-row>
  </v-container>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import FileUploader from '@/components/conversion/FileUploader.vue'
import ConversionForm from '@/components/conversion/ConversionForm.vue'
import { authService, conversionService } from '@/services/api'

const router = useRouter()
const selectedFile = ref<File | null>(null)
const sourceFormat = ref('')
const showSnackbar = ref(false)
const snackbarText = ref('')
const snackbarColor = ref('success')

const handleFileSelected = (file: File) => {
  selectedFile.value = file
  sourceFormat.value = file.name.split('.').pop()?.toLowerCase() || ''
}

const showError = (message: string) => {
  showSnackbar.value = true
  snackbarText.value = message
  snackbarColor.value = 'error'
}

const handleConvert = async (settings: { targetFormat: string; outputFileName: string }) => {
  if (!selectedFile.value) return

  if (!authService.isAuthenticated()) {
    router.push({ path: '/login', query: { redirect: '/convert' } })
    return
  }

  try {
    const response = await conversionService.convertFile({
      file: selectedFile.value,
      targetFormat: settings.targetFormat,
      outputFileName: settings.outputFileName
    })

    const blob = await conversionService.downloadFile(response.downloadUrl || response.fileUrl || response.fileName)
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = response.fileName
    document.body.appendChild(a)
    a.click()
    window.URL.revokeObjectURL(url)
    document.body.removeChild(a)

    showSnackbar.value = true
    snackbarText.value = 'Файл успешно конвертирован'
    snackbarColor.value = 'success'
  } catch (error) {
    showError(error instanceof Error ? error.message : 'Ошибка при конвертации файла')
    console.error('Conversion error:', error)
  }
}
</script>
