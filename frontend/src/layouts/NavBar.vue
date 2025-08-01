<template>
  <nav class="navbar">
    <v-container class="navbar-container">
      <router-link class="navbar-logo" to="/">TokTik</router-link>
      <div class="navbar-links">
        <router-link class="navbar-link align-content-center" to="/">
          <i class="pi pi-home" />
          <span class="nav-label pl-2">Home</span>
        </router-link>
        <v-divider class="border-opacity-100" color="#21201c" vertical />
        <router-link class="navbar-link align-content-center" to="/upload">
          <i class="pi pi-upload" />
          <span class="nav-label pl-2">Upload</span>
        </router-link>
        <v-divider class="border-opacity-100" color="#21201c" vertical />
        <router-link class="navbar-link align-content-center" to="/videos">
          <i class="pi pi-video" />
          <span class="nav-label pl-2">My Videos</span>
        </router-link>
        <v-divider class="border-opacity-100" color="#21201c" vertical />
        <div class="notif-box">
          <Button
            aria-controls="overlay_menu"
            aria-haspopup="true"
            :badge="unreadCount.valueOf() > 0 ? unreadCount.toString() : '0'"
            class="navbar-link pa-0 mr-0 pl-0"
            icon="pi pi-bell"
            label="Notifications"
            size="large"
            style="outline: none; border: none; background-color: transparent; --p-button-label-font-weight: normal;"
            type="button"
            @click="showMenu"
          />
        </div>
        <Menu id="overlay_menu" ref="menu" :model="menuItems" :popup="true" />
      </div>
      <v-btn class="custom-btn" size="large" @click="logout">
        Logout
      </v-btn>
    </v-container>
  </nav>
</template>

<script setup lang="ts">
  import { useRouter } from 'vue-router';
  import { useAuthStore } from '@/stores/auth.ts';
  import { useConnectionStore } from '@/stores/connection.ts';
  import 'primeicons/primeicons.css';
  import axios from 'axios';

  const router = useRouter();
  const authStore = useAuthStore();
  const connectionStore = useConnectionStore();
  const socket = connectionStore.getSocketInstance();

  const unreadCount = ref(0)
  const menu = ref()
  const menuItems = ref<MenuItem[]>([])

  interface Notification {
    notificationId: string
    notificationType: string
    message: string
    videoId: number
  }

  interface MenuItem {
    label?: string;
    icon?: string;
    disabled?: boolean;
    command?: () => void;
    styleClass?: string;
    items?: MenuItem[];
    separator?: boolean;
  }

  const logout = async () => {
    await axios.get('/api/user/logout');
    await authStore.logout();
    await router.push('/welcome');
  };

  onMounted(() => {
    updateMenuItems();
    socket.on('new-notification', async () => {
      await updateMenuItems();
    })
  })

  onUnmounted(() => {
    socket.off('new-notification')
  })

  const markAsRead = async (notificationId: string) => {
    const username = localStorage.getItem('username');
    await axios.delete(`/api/notification/clear-by-id?username=${username}&notificationId=${notificationId}`);
    unreadCount.value = Math.max(0, unreadCount.value - 1);
    await updateMenuItems();
  }

  const updateMenuItems = async () => {
    const username = localStorage.getItem('username');
    const { data: unreadItems } = await axios.get(`/api/notification/get-notifs?username=${username}`);

    if (!unreadItems || unreadItems.length === 0) {
      menuItems.value = [
        {
          label: 'No notifications',
          icon: 'pi pi-info-circle',
          disabled: true,
        },
      ];
      return;
    }

    menuItems.value = [
      {
        label: 'Notifications',
        items: unreadItems.map((notif: Notification) => ({
          label: notif.message,
          icon: getIcons(notif.notificationType),
          command: () => {
            console.log(notif.notificationId);
            markAsRead(notif.notificationId);
            router.push({ path: `/view/${notif.videoId}` });
          },
        })),
      },
    ]

    unreadCount.value = unreadItems.length;
  };

  const getIcons = (type: string) => {
    switch (type) {
      case 'view': return 'pi pi-eye';
      case 'like': return 'pi pi-heart';
      case 'comment': return 'pi pi-comment';
      default: return 'pi pi-bell';
    }
  }
  const showMenu = (event: Event) => {
    updateMenuItems();
    menu.value.toggle(event)
  }

</script>

<style scoped lang="sass">
.navbar
  background-color: #d1cdca
  padding: 1rem 2rem
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1)
  position: sticky
  top: 0
  z-index: 1000

.navbar-container
  display: flex
  justify-content: space-between
  align-items: center
  margin: 0 auto
  width: 100%
  height: 7vh

.navbar-logo
  font-family: 'Avenir', Helvetica, Arial, sans-serif
  font-size: 1.8rem
  color: #21201c
  text-decoration: none
  font-weight: bold

.navbar-links
  display: flex
  gap: 1.5rem

.navbar-link
  font-family: 'Avenir', Helvetica, Arial, sans-serif
  font-size: clamp(0.9rem, 1.8vw, 1.2rem)
  color: #21201c
  text-decoration: none
  transition: color 0.3s

.navbar-link:hover
  color: #404040

.custom-btn
  border: none
  border-radius: 5px
  font-family: 'Avenir', Helvetica, Arial, sans-serif
  font-size: 1.4rem
  color: #d1cdca
  transition: background-color 0.3s
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1)
  background-color: #21201c
  text-transform: none !important

.custom-btn:hover
  background-color: #404040

.custom-btn:disabled
  background-color: #666
  cursor: not-allowed

.notification-badge
  display: flex
  background: #6d2e36
  color: white
  border-radius: 999px
  padding: 2px 6px
  font-size: 0.7rem
  font-weight: bold
  align-items: center
  text-align: center

.notif-box
  display: flex
  align-items: center

.unread
  font-weight: bold

.read
  opacity: 0.7
</style>

<style lang="sass">
.nav-label
  display: inline

@media (max-width: 820px)
  .nav-label
    display: none !important
</style>
