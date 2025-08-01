<template>
  <div v-if="authStore.ready" class="background">
    <NavBar v-if="authStore.isLoggedIn && showNavBar" />
    <router-view />
  </div>
</template>

<script setup lang="ts">
  import { useAuthStore } from '@/stores/auth';
  import { useRoute } from 'vue-router';
  import NavBar from '@/layouts/NavBar.vue';

  const authStore = useAuthStore();
  const route = useRoute();

  const showNavBar = computed(() => !['/welcome', '/login', '/register'].includes(route.path));
</script>

<style scoped>
.background {
  background: #f5f5f3;
}
</style>
