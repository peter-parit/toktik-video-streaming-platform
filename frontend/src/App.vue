npm
<template>
  <v-app>
    <router-view />
  </v-app>
</template>

<script lang="ts" setup>
  import { useConnectionStore } from '@/stores/connection.ts';
  import { useAuthStore } from '@/stores/auth.ts';

  const connectionStore = useConnectionStore();
  const authStore = useAuthStore();

  watch(
    () => [authStore.loggedIn, connectionStore.isConnected],
    ([loggedIn, connected]) => {
      if (loggedIn && authStore.token && !connected) {
        connectionStore.connect(authStore.token);
      }

      if (loggedIn && connected && authStore.username) {
        const socket = connectionStore.getSocketInstance();
        socket.emit('join-room', `user:${authStore.username}`);
      }
    },
    { immediate: true }
  );

  onUnmounted(() => {
    const socket = connectionStore.getSocketInstance();
    socket.disconnect();
  });
</script>

<style>
  body {
    background-color: #f5f5f3;
    font-family: 'Avenir', Helvetica, Arial, sans-serif;
  }
</style>
