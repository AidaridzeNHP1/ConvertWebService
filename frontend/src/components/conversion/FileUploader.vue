<template>
  <v-card class="file-uploader">
    <v-card-text>
      <v-row justify="center">
        <v-col cols="12" class="text-center">
          <v-icon
            size="64"
            color="primary"
            class="mb-4"
          >
            mdi-file-upload
          </v-icon>

          <h3 class="text-h5 mb-2">Загрузите файл для конвертации</h3>
          <p class="text-body-1 mb-4">
            Поддерживаемые форматы: PDF, DOCX, DOC, TXT, HTML, EPUB
          </p>
        </v-col>
      </v-row>

      <v-row justify="center">
        <v-col cols="12" md="8">
          <v-file-input
            v-model="file"
            :rules="fileRules"
            accept=".pdf,.docx,.doc,.txt,.html,.htm,.epub"
            label="Выберите файл"
            prepend-icon="mdi-file"
            show-size
            counter
            @change="handleFileChange"
          />
        </v-col>
      </v-row>

      <v-row justify="center" class="mt-4">
        <v-col cols="12" md="8">
          <v-alert
            v-if="error"
            type="error"
            class="mb-4"
          >
            {{ error }}
          </v-alert>

          <v-alert
            v-if="file"
            type="success"
            class="mb-4"
          >
            Файл успешно загружен: {{ file.name }}
          </v-alert>
        </v-col>
      </v-row>
    </v-card-text>
  </v-card>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const emit = defineEmits(['file-selected'])
const file = ref<File | null>(null)
const error = ref<string>('')

const fileRules = [
  (v: File | null) => !v || v.size < 10000000 || 'Размер файла должен быть меньше 10MB',
  (v: File | null) => {
    if (!v) return true
    const allowedTypes = ['.pdf', '.docx', '.doc', '.txt', '.html', '.htm', '.epub']
    const extension = '.' + v.name.split('.').pop()?.toLowerCase()
    return allowedTypes.includes(extension) || 'Неподдерживаемый формат файла'
  }
]

const handleFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  if (target.files && target.files.length > 0) {
    const selectedFile = target.files[0]
    file.value = selectedFile
    error.value = ''
    emit('file-selected', selectedFile)
  }
}
</script>

<style scoped>
.file-uploader {
  border: 2px dashed #ccc;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: border-color 0.3s ease;
}

.file-uploader:hover {
  border-color: var(--v-primary-base);
}
</style>
