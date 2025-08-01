<script setup lang="ts">
  import { useRouter } from 'vue-router';

  const router = useRouter();
  const toLogin = () => {
    router.push('/login');
  };
  const toRegister = () => {
    router.push('/register');
  }
</script>

<template>
  <div class="background">
    <div class="welcome-container">
      <h1>Welcome to TokTik!</h1>
      <div class="button-group">
        <v-btn class="btn" size="x-large" @click="toLogin"><strong>Login</strong></v-btn>
        <v-btn class="btn" size="x-large" @click="toRegister"><strong>Register</strong></v-btn>
      </div>
    </div>
  </div>
</template>

<style scoped>
.background {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background-color: #f5f5f3;
}

.welcome-container {
  padding: 2rem 3rem;
  border-radius: 12px;
  box-shadow: 0 8px 12px rgba(0, 0, 0, 0.1);
  background-color: #d1cdca;
  text-align: center;
  font-family: 'Avenir', Helvetica, Arial, sans-serif;
  width: 40vw;
}

h1 {
  color: #21201c;
  margin-bottom: 2rem;
  font-size: clamp(1.5rem, 5vw, 4rem);
}

.button-group {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  width: 100%;
}

.btn {
  border: none;
  border-radius: 5px;
  font-family: 'Avenir', Helvetica, Arial, sans-serif;
  font-size: 1.2rem;
  color: #d1cdca;
  cursor: pointer;
  transition: background-color 0.3s;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
  background-color: #21201c;
}

.btn:hover {
  background-color: #404040;
}
</style>

<route lang="yaml">
meta:
  requiresAuth: false
</route>
