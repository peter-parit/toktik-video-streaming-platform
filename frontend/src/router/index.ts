/**
 * router/index.ts
 *
 * Automatic routes for `./src/pages/*.vue`
 */

// Composables
import { createRouter, createWebHashHistory } from 'vue-router/auto';
import { setupLayouts } from 'virtual:generated-layouts';
import { routes } from 'vue-router/auto-routes';
import { useAuthStore } from '@/stores/auth.ts';
import axios from 'axios';

const router = createRouter({
  history: createWebHashHistory(import.meta.env.BASE_URL),
  routes: setupLayouts(routes),
});

// Workaround for https://github.com/vitejs/vite/issues/11804
router.onError((err, to) => {
  if (err?.message?.includes?.('Failed to fetch dynamically imported module')) {
    if (!localStorage.getItem('vuetify:dynamic-reload')) {
      console.log('Reloading page to fix dynamic import error');
      localStorage.setItem('vuetify:dynamic-reload', 'true');
      location.assign(to.fullPath);
    } else {
      console.error('Dynamic import error, reloading page did not fix it', err);
    }
  } else {
    console.error(err);
  }
});

router.isReady().then(() => {
  localStorage.removeItem('vuetify:dynamic-reload');
});

router.beforeEach(async (to, from, next) => {
  const authStore = useAuthStore();
  if (!authStore.ready) {
    try {
      const response = await axios.get('/api/user/whoami');
      const token = localStorage.getItem('jwtToken');
      if (response.data.username && token) {
        await authStore.login(token, response.data.username, response.data.userId);
      } else {
        await authStore.logout();
      }
    } catch (error) {
      console.error('Error fetching user details:', error);
      await authStore.logout();
    } finally {
      authStore.ready = true;
    }
  }
  const requiresAuth = to.matched.some(record => record.meta.requiresAuth);

  if (requiresAuth && !authStore.isLoggedIn) {
    next('/welcome');
  } else if (to.path === '/welcome' && authStore.isLoggedIn) {
    next('/');
  } else {
    next();
  }
});

export default router;
