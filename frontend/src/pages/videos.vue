<template>
  <v-container class="video-list">
    <div v-if="loading" class="spinner">
      <v-progress-circular
        indeterminate
      />
    </div>
    <h1 v-else class="mb-4">Your Uploaded Videos</h1>
    <div v-if="videos.length === 0" class="error-message pa-2">
      <p class="error-text">No videos available.</p>
    </div>
    <div v-else>
      <v-row>
        <v-col class="mb-4" cols="12">
          <v-list class="pa-4" style="background: #f5f5f3">
            <v-list-item
              v-for="video in videos"
              :key="video.id"
              class="pa-2"
            >
              <v-row align="center">
                <v-col cols="2">
                  <v-img
                    aspect-ratio="16/9"
                    class="rounded"
                    max-width="150"
                    :src="video.thumbnailUrl || '/thumbnail-placeholder.jpg'"
                  />
                </v-col>
                <v-col cols="5">
                  <v-list-item-title class="text-h6">
                    {{ video.title }}
                  </v-list-item-title>
                  <v-list-item-subtitle>
                    Uploaded: {{ formatDate(video.uploadTime) }}
                  </v-list-item-subtitle>
                  <v-list-item-subtitle v-if="video.status === 'Uploading'">
                    Status: Uploading video...
                  </v-list-item-subtitle>
                  <v-list-item-subtitle v-else-if="video.status !== 'Published'" class="mt-1">
                    <ProgressBar class="progress-bar" :value="video.progress"> {{ }} </ProgressBar>
                  </v-list-item-subtitle>
                  <v-list-item-subtitle
                    v-else
                  >
                    Status: {{ video.status }}
                  </v-list-item-subtitle>
                </v-col>
                <v-col class="text-right pr-2" cols="3">
                  <v-btn
                    class="buttons"
                    :ripple="false"
                    size="small"
                    variant="outlined"
                    @click="viewVideo(video.id, video.title, username)"
                  >
                    View
                  </v-btn>
                </v-col>
                <v-col class="pl-2" cols="2">
                  <v-btn
                    class="buttons"
                    :ripple="false"
                    size="small"
                    variant="outlined"
                    @click="openEditDialog(video)"
                  >
                    <i class="pi pi-pen-to-square" />
                  </v-btn>
                </v-col>
              </v-row>
            </v-list-item>
          </v-list>
        </v-col>
      </v-row>
    </div>

    <v-dialog
      v-model="dialog"
      class="rounded"
      max-width="500"
    >
      <v-card>
        <v-card-title>Edit Video</v-card-title>
        <v-card-text>
          <v-text-field
            v-model="editedVideo.title"
            :error-messages="titleError"
            label="Video Title"
          />
        </v-card-text>
        <v-card-actions>
          <v-btn
            class="buttons"
            :ripple="false"
            variant="text"
            @click="confirmDelete"
          >
            Delete
          </v-btn>
          <v-spacer />
          <v-btn
            class="buttons"
            :ripple="false"
            variant="text"
            @click="dialog = false"
          >
            Cancel
          </v-btn>
          <v-btn
            class="buttons"
            :disabled="!editedVideo.title || editedVideo.title.trim() === ''"
            :ripple="false"
            variant="text"
            @click="saveTitle"
          >
            Save
          </v-btn>
        </v-card-actions>
      </v-card>

      <!-- Delete Confirmation Dialog -->
      <v-dialog
        v-model="deleteConfirmDialog"
        class="rounded"
        max-width="400"
      >
        <v-card>
          <v-card-title>Confirm Deletion</v-card-title>
          <v-card-text>
            Are you sure you want to delete "{{ editedVideo.title }}"? This cannot be undone.
          </v-card-text>
          <v-card-actions>
            <v-spacer />
            <v-btn
              class="buttons"
              :ripple="false"
              variant="text"
              @click="deleteConfirmDialog = false"
            >
              Cancel
            </v-btn>
            <v-btn
              class="buttons"
              :ripple="false"
              variant="text"
              @click="deleteVideo"
            >
              Delete
            </v-btn>
          </v-card-actions>
        </v-card>
      </v-dialog>
    </v-dialog>
  </v-container>
</template>

<script lang="ts" setup>
  import { onBeforeMount, onUnmounted, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import { useAuthStore } from '@/stores/auth';
  import { useConnectionStore } from '@/stores/connection.ts';
  import axios from 'axios';

  interface VideoListDTO {
    id: number;
    title: string;
    thumbnailUrl: string | null;
    m3u8Url: string | null;
    status: string;
    uploadTime: string | null;
    progress: number;
  }

  const connectionStore = useConnectionStore();
  const socket = connectionStore.getSocketInstance();

  const videos = ref<VideoListDTO[]>([]);
  const authStore = useAuthStore();
  const router = useRouter();
  const loading = ref(true);
  const pollInterval = ref<number | null>(null);
  const dialog = ref(false);
  const deleteConfirmDialog = ref(false);
  const editedVideo = ref<{ title: string; oldTitle: string }>({ title: '', oldTitle: '' });
  const username = authStore.getUsername || 'Unknown Author';
  const titleError = ref<string[]>([]);

  socket.on('video-progress', ({ videoId, progress }) => {
    const vid = videos.value.find(v => v.id === videoId);
    if (vid) vid.progress = progress;
  });

  const fetchVideos = async () => {

    try {
      const res = await axios.get('/api/video/get-user-videos', {
        params: { username: authStore.getUsername },
        headers: { 'Authorization': `Bearer ${authStore.getToken}` },
        withCredentials: true,
      });

      const newVideos = res.data as VideoListDTO[];
      videos.value = newVideos.map(newVid => {
        const existing = videos.value.find(v => v.id === newVid.id);

        if (!existing) return newVid;

        if (newVid.status !== 'Published') {
          return { ...existing, ...newVid }; // Update in-progress video
        }

        if (existing.status !== 'Published') {
          return { ...existing, ...newVid }; // Replace non-published with published version
        }

        return existing; // Keep existing published video
      }).sort((a, b) => new Date(b.uploadTime || '').getTime() - new Date(a.uploadTime || '').getTime());


      if (videos.value.length > 0 && videos.value.every(video => video.status === 'Published')) {
        await finalFetch();
        if (pollInterval.value) {
          clearInterval(pollInterval.value);
          pollInterval.value = null;
        }
      }
    } catch (error) {
      console.error('Failed to fetch user videos:', error);
    } finally {
      loading.value = false;
    }
  };

  const finalFetch = async () => {
    try {
      const res = await axios.get('/api/video/get-user-videos', {
        params: { username: authStore.getUsername },
        headers: { 'Authorization': `Bearer ${authStore.getToken}` },
        withCredentials: true,
      });

      const newVideos = res.data as VideoListDTO[];
      videos.value = newVideos.map(newVid => {
        const existing = videos.value.find(v => v.id === newVid.id);

        if (!existing) return newVid;

        if (newVid.status !== 'Published') {
          return { ...existing, ...newVid }; // Update in-progress video
        }

        if (existing.status !== 'Published') {
          return { ...existing, ...newVid }; // Replace non-published with published version
        }

        if (existing.title !== newVid.title) {
          return { ...existing, ...newVid }; // Replace if title is changed
        }

        return existing; // Keep existing published video
      }).sort((a, b) => new Date(b.uploadTime || '').getTime() - new Date(a.uploadTime || '').getTime());
    } catch (error) {
      console.error('Failed to fetch user videos:', error);
    } finally {
      loading.value = false;
    }
  }

  onBeforeMount(async () => {
    if (!authStore.isLoggedIn) {
      await router.replace('/welcome');
      return;
    }

    // Initial fetch
    await fetchVideos();

    // Start polling every 10 seconds if not already stopped
    if (!pollInterval.value) {
      pollInterval.value = setInterval(fetchVideos, 2000);
    }
  });

  onUnmounted(() => {
    // Stop polling
    if (pollInterval.value) {
      clearInterval(pollInterval.value);
      pollInterval.value = null;
    }
    socket.off('video-progress');
  });

  const formatDate = (date: string | null) => {
    if (!date) return 'Unknown';
    return new Date(date).toLocaleString();
  };

  const openEditDialog = (video: VideoListDTO) => {
    editedVideo.value = { title: video.title, oldTitle: video.title };
    titleError.value = [];
    dialog.value = true;
  };

  const saveTitle = async () => {
    if (editedVideo.value.oldTitle === editedVideo.value.title) {
      dialog.value = false
      return;
    }
    try {
      const response = await axios.put('/api/video/update-title', null, {
        params: {
          username: authStore.getUsername,
          oldTitle: editedVideo.value.oldTitle,
          newTitle: editedVideo.value.title,
        },
        withCredentials: true,
      });
      if (response.data.success) {
        await finalFetch(); // Refresh list
        dialog.value = false;
      } else {
        titleError.value = [response.data.message];
      }
    } catch (error) {
      titleError.value = ['Failed to update title'];
      console.error('Error updating title:', error);
    }
  };

  const viewVideo = async (id: number, title: string, author: string) => {
    await router.push(`/view/${id}?title=${title}&author=${author}`);
  };

  const confirmDelete = () => {
    deleteConfirmDialog.value = true;
  };

  const deleteVideo = async () => {
    try {
      const response = await axios.delete('/api/video/delete', {
        params: {
          username: authStore.getUsername,
          title: editedVideo.value.title,
        },
        withCredentials: true,
      });
      if (response.data.success) {
        await finalFetch(); // Refresh list
        dialog.value = false;
        deleteConfirmDialog.value = false;
      } else {
        titleError.value = [response.data.message];
      }
    } catch (error) {
      titleError.value = ['Failed to delete video'];
      console.error('Error deleting video:', error);
    }
  };
</script>

<style scoped>
.video-list {
  width: 70vw;
  background: #f5f5f3;
}

.rounded {
  border-radius: 8px;
}
.spinner {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  color: #21201c;
}

.buttons {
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

<style>
.progress-bar {
  height: 6px !important;
  background-color: #7e7e7e !important;
}

.progress-bar .p-progressbar-value {
  background: black !important;
}
</style>

<route lang="yaml">
meta:
  requiresAuth: true
  layout: withNavBar
</route>
