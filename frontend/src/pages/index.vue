<template>
  <v-container class="background">
    <div v-if="loading" class="spinner">
      <v-progress-circular
        indeterminate
      />
    </div>
    <h1 class="mb-6">Browse Videos</h1>
    <div v-if="videos.length === 0" class="error-message pa-2">
      <p class="error-text">No videos available.</p>
    </div>
    <div v-else>
      <v-row>
        <v-col
          v-for="video in videos"
          :key="video.id"
          cols="8"
          md="3"
          sm="4"
        >
          <v-card
            class="video-card"
            flat
            :ripple="false"
            :to="`/view/${video.id}?title=${encodeURIComponent(video.title)}&author=${encodeURIComponent(video.username)}`"
          >
            <v-img
              alt="Video thumbnail"
              class="thumbnail"
              cover
              :src="video.thumbnailUrl || '/thumbnail-placeholder.jpg'"
            />
            <v-card-title class="text-h5" flat>{{ video.title }}</v-card-title>
            <v-card-text class="text-h7" flat>{{ video.username }} • {{ formatDate(video.uploadTime) }} <br>
              {{ video.viewCount }} views | {{ video.likeCount }} likes<br>
            </v-card-text>
          </v-card>
        </v-col>
      </v-row>
    </div>
    <v-row />
  </v-container>
</template>

<script lang="ts" setup>
  import { onBeforeMount, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import { useAuthStore } from '@/stores/auth.ts';
  import { useConnectionStore } from '@/stores/connection.ts';
  import axios from 'axios';

  type Video = {
    id: number;
    title: string;
    thumbnailUrl: string | null;
    m3u8Key: string | null;
    username: string;
    uploadTime: string | null;
    viewCount: number;
    likeCount: number;
  };

  const videos = ref<Video[]>([]);

  const connectionStore = useConnectionStore();
  const socket = connectionStore.getSocketInstance();
  const authStore = useAuthStore();
  const router = useRouter();
  const loading = ref(true);

  onBeforeMount(async () => {
    if (!authStore.isLoggedIn) {
      await router.replace('/welcome');
      return;
    }

    try {
      const res = await axios.get('/api/video/browse-videos');
      videos.value = res.data;
    } catch (error) {
      console.error('Failed to fetch videos:', error);
    } finally {
      loading.value = false;
    }
  });

  onMounted( async () => {
    socket.on('updateViewAll', ({ videoId, count }) => {
      const index = videos.value.findIndex(video => video.id === videoId);
      if (index !== -1) {
        videos.value[index].viewCount = count;
      }
    })

    socket.on('updateLikeAll', ({ videoId, likes }) => {
      const index = videos.value.findIndex(video => video.id === videoId);
      if (index !== -1) {
        videos.value[index].likeCount = likes;
      }
    })

    socket.on('new-video-all', (video: Video) => {
      console.log('new video');
      videos.value.unshift(video);
    });
  })

  onUnmounted( async () => {
    socket.off('updateViewAll');
    socket.off('updateLikeAll');
    socket.off('new-video-all');
  })

  const formatDate = (date: string | null) => {
    if (!date) return 'Unknown';
    return new Date(date).toLocaleString().split(',')[0];
  };
</script>

<style scoped>
.background {
  background-color: #f5f5f3;
}

.video-card {
  transition: color 0.4s, transform 0.3s;
}

.video-card:hover {
  color: #21201c;
  transform: scale(1.01);
}

.thumbnail {
  display: block;
  height: 25vh;
}

.text-h5, .text-h7 {
  font-family: 'Avenir', Helvetica, Arial, sans-serif;
  color: #21201c;
  background: #f5f5f3;
}

.spinner {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  color: #21201c;
}

.error-message {
  border: 1px solid #6d2e36;
  border-radius: 5px;
  font-family: 'Avenir', Helvetica, Arial, sans-serif;
  color: #6d2e36;
  text-align: center;
}

.error-text {
  font-size: 1.25rem;
}
</style>

<route lang="yaml">
meta:
  requiresAuth: true
  layout: withNavBar
</route>
