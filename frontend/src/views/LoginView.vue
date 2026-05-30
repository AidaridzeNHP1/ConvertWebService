<template>
  <v-container fluid class="fill-height pa-0">
    <v-row no-gutters class="fill-height">
      <v-col cols="12" class="fill-height d-flex align-center justify-center">
        <div class="login-container">
          <LoginForm />
        </div>
      </v-col>
    </v-row>
  </v-container>
</template>

<script setup lang="ts">
import LoginForm from '@/components/auth/LoginForm.vue'
</script>

<style scoped>
.login-container {
  width: 100%;
  max-width: 450px;
  padding: 1rem;
}

@media (min-width: 600px) {
  .login-container {
    padding: 2rem;
  }
}
</style>