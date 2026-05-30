<template>
  <v-card class="conversion-form">
    <v-card-text>
      <v-row>
        <v-col cols="12">
          <h3 class="text-h5 mb-4">Настройки конвертации</h3>
        </v-col>
      </v-row>

      <v-row>
        <v-col cols="12" md="6">
          <v-select
            :model-value="sourceFormat"
            :items="availableFormats"
            label="Исходный формат"
            disabled
          />
        </v-col>

        <v-col cols="12" md="6">
          <v-select
            v-model="targetFormat"
            :items="targetFormats"
            label="Целевой формат"
            :rules="[v => !!v || 'Выберите целевой формат']"
          />
        </v-col>
      </v-row>

      <v-row>
        <v-col cols="12">
          <v-text-field
            v-model="outputFileName"
            label="Имя выходного файла"
            :rules="[v => !!v || 'Введите имя файла']"
            :hint="targetFormat ? 'Будет добавлено расширение .' + targetFormat : 'Выберите целевой формат'"
            persistent-hint
          />
        </v-col>
      </v-row>

      <v-row>
        <v-col cols="12" class="text-center">
          <v-btn
            color="primary"
            size="large"
            :loading="loading"
            :disabled="!isFormValid"
            @click="handleConvert"
          >
            Конвертировать
          </v-btn>
        </v-col>
      </v-row>
    </v-card-text>
  </v-card>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

const props = defineProps<{
  sourceFormat: string
}>()

const emit = defineEmits(['convert'])

const targetFormat = ref('')
const outputFileName = ref('')
const loading = ref(false)

const availableFormats = ['pdf', 'docx', 'doc', 'txt', 'html', 'htm', 'epub']

const targetFormats = computed(() => {
  switch (props.sourceFormat) {
    case 'pdf':
      return ['txt', 'html', 'docx', 'pdf']
    case 'docx':
      return ['pdf', 'txt', 'html', 'docx']
    case 'doc':
      return ['pdf', 'txt', 'html', 'docx']
    case 'txt':
    case 'html':
    case 'htm':
    case 'epub':
      return ['txt', 'html', 'docx', 'pdf']
    default:
      return []
  }
})

const isFormValid = computed(() => {
  return !!targetFormat.value && !!outputFileName.value
})

watch(() => props.sourceFormat, () => {
  targetFormat.value = targetFormats.value[0] || ''
})

watch(targetFormats, (formats) => {
  if (!formats.includes(targetFormat.value)) {
    targetFormat.value = formats[0] || ''
  }
}, { immediate: true })

const handleConvert = () => {
  if (!isFormValid.value) return

  loading.value = true
  emit('convert', {
    targetFormat: targetFormat.value,
    outputFileName: outputFileName.value
  })
  loading.value = false
}
</script>

<style scoped>
.conversion-form {
  margin-top: 20px;
}
</style>
