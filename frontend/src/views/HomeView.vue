<script setup lang="ts">
// Компонент использует setup script
</script>

<template>
  <v-container>
    <v-row justify="center" class="mt-10">
      <v-col cols="12" md="8">
        <v-card class="pa-6">
          <v-card-title class="text-h4 text-center mb-4">
            Добро пожаловать в Конвертер документов
          </v-card-title>
          
          <v-card-text>
            <p class="text-body-1 mb-4">
              Наш сервис позволяет конвертировать документы между различными форматами:
            </p>
            
            <v-list>
              <v-list-item>
                <v-list-item-title>PDF в TXT</v-list-item-title>
                <v-list-item-subtitle>Извлечение текста из PDF документов</v-list-item-subtitle>
              </v-list-item>
              
              <v-list-item>
                <v-list-item-title>DOCX в PDF</v-list-item-title>
                <v-list-item-subtitle>Конвертация Word документов в PDF</v-list-item-subtitle>
              </v-list-item>
              
              <v-list-item>
                <v-list-item-title>DOCX в TXT</v-list-item-title>
                <v-list-item-subtitle>Извлечение текста из Word документов</v-list-item-subtitle>
              </v-list-item>
            </v-list>
          </v-card-text>
          
          <v-card-actions class="justify-center">
            <v-btn
              color="primary"
              size="large"
              to="/convert"
              class="mt-4"
            >
              Начать конвертацию
            </v-btn>
          </v-card-actions>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>
