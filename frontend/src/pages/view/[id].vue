<template>
  <v-container fluid>
    <v-row v-if="loading" class="spinner" justify="center">
      <v-progress-circular indeterminate size="64" />
    </v-row>

    <v-row v-else-if="error" justify="center">
      <v-alert class="error-message"> {{ error }} </v-alert>
    </v-row>

    <v-row v-else justify="center">
      <v-col cols="12" md="8">
        <div class="video-container mb-4">
          <video
            :key="videoId"
            ref="videoElement"
            class="video-js vjs-default-skin vjs-big-play-centered vjs-16-9 video-box"
            controls
            disablePictureInPicture
            preload="auto"
            width="100%"
          />
        </div>

        <div class="mb-4">
          <div class="d-flex align-center justify-space-between">
            <h3 class="title">{{ videoTitle }}</h3>
            <div class="d-flex align-center">
              <Button
                :class="[liked ? 'heart-button-liked' : 'heart-button-unliked']"
                icon="pi pi-heart"
                :label="likeCount.toString()"
                @click="toggleLike"
              />
            </div>
          </div>
          <p>
            <i class="pi pi-user" /> {{ author }} |
            <i class="pi pi-eye" /> {{ viewCount }} |
            <i class="pi pi-heart" /> {{ likeCount }}
          </p>
        </div>


        <div class="mb-2">
          <h2>Comments</h2>
        </div>
        <hr class="solid">

        <div class="pa-2 comment-form mb-3">
          <textarea
            v-model="comment"
            class="comment-input"
            placeholder="Add a comment."
            rows="1"
            style="width: 100%; resize: none;"
          />
          <Button
            icon="pi pi-arrow-up"
            style="background-color: #f5f5f3; border: none;"
            @click="submitComment"
          />
        </div>

        <VirtualScroller
          v-if="comments.length <= 0"
          class="comment-box mb-2 text-center"
          :item-size="60"
          :items="noComments"
        >
          <template #item="{ item }">
            <div class="comment-item pa-2 text-center mt-3">
              <div>
                {{ item }}
              </div>
            </div>
          </template>
        </VirtualScroller>
        <div v-else class="comment-box mb-2">
          <div
            v-for="(item, index) in comments"
            :key="index"
            class="comment-item pa-2"
          >
            <strong>{{ item.author }}</strong>
            <span class="date-font">{{ formatDate(item.uploadTime) }}</span>
            <div>{{ item.text }}</div>
          </div>
        </div>
      </v-col>
    </v-row>
  </v-container>
</template>

<script lang="ts" setup>
  import { useRoute } from 'vue-router';
  import { useAuthStore } from '@/stores/auth';
  import { useConnectionStore } from '@/stores/connection.ts';
  import { nextTick, onBeforeMount, onMounted, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import videojs from 'video.js';
  import 'video.js/dist/video-js.css';
  import axios from 'axios';
  import type Player from 'video.js/dist/types/player';
  import 'primeicons/primeicons.css';
  import Button from 'primevue/button';
  import { VirtualScroller } from 'primevue';

  const connectionStore = useConnectionStore();
  const socket = connectionStore.getSocketInstance();
  const route = useRoute();
  const videoId = computed(() => Number((route.params as { id: string }).id));
  const videoTitle = ref('');
  const author = ref('');
  const error = ref<string | null>(null);
  const loading = ref(true);
  const viewCount = ref<number>(0);
  const likeCount = ref<number>(0);
  const videoElement = ref<HTMLVideoElement | null>(null);
  const comment = ref('');
  const liked = ref(false);
  const comments = ref<{ author: string; text: string; uploadTime: string }[]>([]);
  const noComments = ref(['No Comments.']);

  let player: Player | null = null;
  let m3u8Url: string | null = null;

  onBeforeMount(() => {
    const authStore = useAuthStore();
    const router = useRouter();
    if (!authStore.isLoggedIn) {
      router.replace('/welcome');
    }
  });

  const getVideoInfo = async (videoId: number) => {
    const { data } = await axios.get(`/api/video/get-video?videoId=${videoId}`);
    videoTitle.value = data.title;
    author.value = data.author;
  }

  const getViewCount = (videoId: number) => {
    return axios.get(`/api/video/get-view-count?videoId=${videoId}`)
  }
  const getLikeCount = (videoId: number) => {
    return axios.get(`/api/video/get-like-count?videoId=${videoId}`)
  }
  const initializePlayer = async () => {
    try {
      const res = await axios.get(`/api/r2/presigned-streaming?id=${videoId.value}`);

      loading.value = false;

      await nextTick();

      if (!videoElement.value) {
        throw new Error('Video not found');
      }

      if (player) {
        player.dispose();
        player = null;
      }
      if (m3u8Url) {
        URL.revokeObjectURL(m3u8Url);
        m3u8Url = null;
      }

      const blob = new Blob([res.data], { type: 'application/vnd.apple.mpegurl' });
      m3u8Url = URL.createObjectURL(blob);

      player = videojs(videoElement.value, {
        fluid: true,
        autoplay: false,
        controls: true,
        sources: [{
          src: m3u8Url,
          type: 'application/x-mpegURL',
        }],
      })
    } catch (err) {
      error.value = 'Failed to load video. Please try again.';
      console.error('Error loading video:', err);
      loading.value = false;
    }
  }

  const incrementView = async () => {
    const username = localStorage.getItem('username');
    await axios.patch(`/api/video/increment-view?videoId=${videoId.value}&username=${username}`);
  }

  const getLikeStatus = async (id: number, videoId: number) => {
    const { data } = await axios.get(`/api/likes/get-like-status?id=${id}&videoId=${videoId}`);
    console.log(data);
    liked.value = data;
  }

  const getComments = async (videoId: number) => {
    try {
      const { data } = await axios.get(`/api/comments/get-comments?videoId=${videoId}`);
      comments.value = data;
    } catch (error) {
      console.error('Error loading comments:', error);
    }
  }

  const submitComment = async () => {
    const currComment = comment.value;
    comment.value = '';

    if (currComment.trim().length > 0) {
      console.log('submitComment');

      await saveComment(videoId.value, currComment);

      // update real-time for client
      const currentUsername = localStorage.getItem('username');
      const currentTime = new Date().toISOString();

      comments.value = [...comments.value, {
        author: currentUsername || 'Anonymous',
        text: currComment,
        uploadTime: currentTime,
      }];
    }
  }

  const saveComment = async (videoId: number, comment: string) => {
    const username = localStorage.getItem('username');
    await axios.put(`/api/comments/upload-comment?videoId=${videoId}&username=${username}&comment=${comment}`);
  }

  const formatDate = (isoString: string) => {
    const date = new Date(isoString);
    return date.toLocaleString(undefined, {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  const reloadVideo = async (videoId: number) => {
    await getVideoInfo(videoId);
    await getLikeStatus(Number(localStorage.getItem('userId')), videoId);
    await getComments(videoId);
    await initializePlayer();
    if (player) {
      player.one('play', () => {
        incrementView();
      })

      player.on('ended', () => {
        if (player) {
          player.one('play', () => {
            incrementView();
          })
        }
      });
    }

    const views = await getViewCount(videoId);
    const likes = await getLikeCount(videoId);

    viewCount.value = views.data;
    likeCount.value = likes.data;
  }

  onMounted(async () => {
    await reloadVideo(videoId.value);

    socket.on('updateViewBatch', ({ count }) => {
      console.log('Batch view update: ', count);
      viewCount.value = count;
    });

    socket.on('updateView', ({ count }) => {
      console.log('Updated view: ', count);
      viewCount.value = count;
    })

    socket.on('updateLike', ({ likes }) => {
      console.log('Updated like: ', likes);
      likeCount.value = likes;
    })

    socket.on('addComment', ({ author, comment, uploadTime }) => {
      const currentUsername = localStorage.getItem('username');

      if (author !== currentUsername) {
        console.log('Real-time comment from:', author);
        comments.value = [...comments.value, {
          author,
          text: comment,
          uploadTime,
        }];
      }
    });
  })

  onBeforeUnmount(() => {
    if (player) {
      player.dispose();
    }

    socket.off('updateView');
    socket.off('updateLike');
    socket.off('addComment');
    socket.off('updateViewBatch')
  });

  const toggleLike = async () => {
    const userId = Number(localStorage.getItem('userId'));
    const username = localStorage.getItem('username');
    liked.value = !liked.value;
    const params = {
      videoId: videoId.value,
      liked: liked.value,
      userId,
      username,
    };
    await axios.patch('/api/video/update-like', null, { params });
  };

  watch(() => videoId.value, async (newId, oldId) => {
    if (newId !== oldId) {
      await reloadVideo(Number(newId));
    }
  });

</script>

<style scoped>
.video-container {
  max-width: 100%;
  margin: 0 auto;
  border-radius: 1rem;
  overflow: hidden;
}
.spinner {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  color: #21201c;
}
.title {
  font-size: 1.8rem;
}
.error-message {
  border: 1px solid #6d2e36;
  border-radius: 5px;
  font-family: 'Avenir', Helvetica, Arial, sans-serif;
  color: #6d2e36;
}

hr.solid {
  margin-bottom: 0.7rem;
  margin-top: 0.4rem;
  border-top: 1px solid #21201c;
}

.comment-box {
  border: 1px solid #21201c;
  border-radius: 5px;
  overflow-y: auto;
  min-height: 60px;
  max-height: 300px;
}

.comment-item {
  border-bottom: 1px solid #eee;
  padding: 0.5rem;
  height: 60px;
}

.comment-item:last-child {
  border-bottom: none;
}

textarea:focus {
  outline: none;
}

.comment-input {
  padding: 0.5rem;
}

.comment-form {
  border: 1px solid #21201c;
  border-radius: 5px;
  display: flex;
  align-items: center;
}

.heart-button-liked {
  background-color: #21201c !important;
  color: #f5f5f3 !important;
  border: 1px solid #21201c !important;
  outline: none !important;
}

.heart-button-liked:hover {
  background-color: #323130 !important;
}

.heart-button-liked:active {
  background-color: #21201c !important;
  color: #f5f5f3 !important;
}

.heart-button-unliked {
  background-color: #f5f5f3 !important;
  color: #21201c !important;
  border: 1px solid #21201c !important;
  outline: none !important;
}

.heart-button-unliked:hover {
  background-color: #d8d7d7 !important;
}

.heart-button-unliked:active {
  background-color: #ccc !important;
  color: #21201c !important;
}

.date-font {
  font-size: 0.9rem;
  opacity: 0.4;
  margin-left: 0.5rem;
}
</style>

<route lang="yaml">
meta:
  requiresAuth: true
  layout: withNavBar
</route>
