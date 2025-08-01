<template>
  <div class="main-container">
    <div class="upload-page">
      <div class="upload-card">
        <h1 class="title mb-3">Upload a Video</h1>
        <p v-if="errorMessage" class="error-message pa-2 mb-2"> {{ errorMessage }}</p>
        <div class="form-group">
          <label for="video-title">Video Title</label>
          <input
            id="video-title"
            v-model="videoTitle"
            class="title-input"
            placeholder="Enter your video title"
            type="text"
          >
        </div>

        <div v-if="!hasFile">
          <div
            class="dropzone"
            :class="{ 'dropzone-active': dragover }"
            @click="triggerFileInput"
            @dragleave="dragover = false"
            @dragover.prevent="dragover = true"
            @drop.prevent="handleDrop"
          >
            <div class="dropzone-content">
              <p>Drag & drop your video here</p>
              <p class="small-text">or click to browse files</p>
              <input
                ref="fileInput"
                accept="video/*"
                class="file-input"
                type="file"
                @change="handleFileSelect"
              >
            </div>
          </div>
        </div>

        <div v-if="selectedFile" class="file-display">
          <div class="file-info">
            <p>{{ selectedFile.name }}</p>
            <p class="file-size">{{ formatFileSize(selectedFile.size) }}</p>
          </div>
          <button aria-label="Remove file" class="remove-btn" @click="removeFile">
            ✖
          </button>
        </div>

        <video
          v-if="videoPreviewUrl"
          autoplay
          class="video-preview"
          controls
          :controlsList="'nodownload nofullscreen noremoteplayback noplaybackrate'"
          disablePictureInPicture
          loop
          muted
          preload="metadata"
          :src="videoPreviewUrl"
          style="margin-bottom: 1rem; border-radius: 8px"
          width="100%"
        />

        <div class="button-group">
          <button class="cancel-btn" @click="cancel">Cancel</button>
          <button
            class="upload-btn"
            :disabled="!canUpload"
            @click="uploadVideo"
          >
            Upload
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import { useAuthStore } from '@/stores/auth.ts';
  import axios from 'axios';
  import axiosR2 from '@/axiosR2.ts'

  const authStore = useAuthStore();
  const router = useRouter();

  const videoTitle = ref('');
  const selectedFile = ref<File | null>(null);
  const dragover = ref(false);
  const hasFile = ref(false);
  const videoDuration = ref(0);
  const errorMessage = ref('');
  const videoPreviewUrl = ref<string | null>(null);

  const canUpload = computed(() => {
    return videoTitle.value.trim() && selectedFile.value;
  });

  function triggerFileInput () {
    (fileInput.value as HTMLInputElement)?.click();
  }

  const fileInput = ref<HTMLInputElement | null>(null);

  function handleFileSelect (event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) validateAndSetFile(file);
  }

  function handleDrop (event: DragEvent) {
    dragover.value = false;
    const file = event.dataTransfer?.files[0];
    if (file) validateAndSetFile(file);
  }

  function getVideoDuration (file: File): Promise<number> {
    return new Promise((resolve, reject) => {
      const video = document.createElement('video');
      const url = URL.createObjectURL(file);
      video.src = url;
      video.onloadedmetadata = () => {
        resolve(video.duration);
        URL.revokeObjectURL(url);
      };
      video.onerror = () => {
        reject(new Error('Error loading metadata'));
        URL.revokeObjectURL(url);
      };
    });
  }

  async function validateAndSetFile (file: File) {
    if (!file.type.startsWith('video/')) {
      errorMessage.value = 'Please upload a .mp4 file.';
      return;
    }
    videoDuration.value = await getVideoDuration(file);
    if (videoDuration.value > 60) {
      errorMessage.value = 'Video duration exceeds 1 minute.'
      videoDuration.value = 0;
      return;
    }
    selectedFile.value = file;
    hasFile.value = true;
    videoPreviewUrl.value = URL.createObjectURL(file);
  }

  function formatFileSize (bytes: number) {
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(1024));
    return `${(bytes / Math.pow(1024, i)).toFixed(2)} ${sizes[i]}`;
  }

  function cancel () {
    router.go(-1);
  }

  function removeFile () {
    selectedFile.value = null;
    hasFile.value = false;
    if (videoPreviewUrl.value) {
      URL.revokeObjectURL(videoPreviewUrl.value);
    }
    videoPreviewUrl.value = null;
    selectedFile.value = null;
    hasFile.value = false;
  }

  async function existsInUser () {
    return axios.get('/api/video/exists-by-user', {
      params: {
        username: authStore.getUsername,
        title: videoTitle.value,
      },
    });
  }

  async function uploadVideo () {
    const file = selectedFile.value;
    if (!file) return;

    if ((await existsInUser()).data === true) {
      errorMessage.value = 'Title already exists'
      return;
    }
    try {
      await router.push('/videos');
      const { data } = await axios.post('/api/r2/presigned-url',
                                        new URLSearchParams({
                                          fileName: file.name,
                                          contentType: file.type,
                                          title: videoTitle.value,
                                        }), {
                                          headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                                        });

      const formData = new FormData();
      formData.append('username', authStore.getUsername ?? 'UNDEFINED');
      formData.append('title', videoTitle.value);
      formData.append('objectKey', data.objectKey);
      formData.append('status', 'Uploading');
      await axios.put('/api/video/upload', formData);
      console.log('starting upload')
      await axiosR2.put(data.url, file, {
        headers: { 'Content-Type': file.type },
        withCredentials: false,
        onUploadProgress: progressEvent => {
          const total = progressEvent.total;
          if (total) {
            const percentCompleted = Math.round((progressEvent.loaded * 100) / total);
            console.log('Upload progress:', percentCompleted + '%');
          }
        },
      });
      console.log('Finished??')

      const statusForm = new FormData();
      statusForm.append('username', authStore.getUsername ?? 'UNDEFINED');
      statusForm.append('title', videoTitle.value);
      await axios.put(`/api/video/update-status/Uploaded`, statusForm);

      console.log('Begin processing')
      await processVideo(data.objectKey);
    } catch (e) {
      errorMessage.value = 'Upload failed. Please try again'
      console.error(e);
    }
  }

  async function processVideo (objectKey: string) {
    const processData = new FormData();
    processData.append('username', authStore.getUsername ?? 'UNDEFINED');
    processData.append('title', videoTitle.value);
    await axios.put(`/api/video/update-status/Processing`, processData);

    const keyData = new FormData();
    keyData.append('videoKey', objectKey);
    console.log('Start processing')
    await axios.post('/api/video/process-video', keyData);
  }
</script>

<style scoped>
.main-container{
  display: flex;
  flex-direction: column;
  height: calc(100vh - 76px);
}

.upload-page {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #f5f5f3;
  padding: 20px;
}

.upload-card {
  background: #d1cdca;
  border-radius: 12px;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
  padding: 32px;
  max-width: 35vw;
  min-width: 30vw;
}

.title {
  text-align: center;
  margin-bottom: 24px;
  color: #21201c;
  font-size: 2rem;
  font-weight: 600;
}

.form-group {
  margin-bottom: 20px;
}

label {
  display: block;
  margin-bottom: 8px;
  color: #404040;
  font-weight: 500;
}

.title-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #404040;
  border-radius: 6px;
  font-size: 1rem;
  transition: border-color 0.2s;
}

.title-input:focus {
  outline: none;
  border-color: #7e7e7e;
}

.dropzone {
  border: 2px dashed #404040;
  border-radius: 8px;
  padding: 40px 20px;
  text-align: center;
  cursor: pointer;
  margin-bottom: 20px;
  transition: all 0.3s;
  position: relative;
}

.dropzone-active {
  border-color: #404040;
  background-color: #ebf8ff;
}

.dropzone-content {
  pointer-events: none;
}

.dropzone p {
  margin: 4px 0;
  color: #404040;
}

.small-text {
  font-size: 0.8rem;
  color: #404040;
}

.file-display {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background: #d1cdca;
  border-radius: 6px;
  border: 1px solid #404040;
  margin-bottom: 20px;
}

.file-input {
  position: absolute;
  width: 100%;
  height: 100%;
  top: 0;
  left: 0;
  opacity: 0;
  cursor: pointer;
}

.file-info {
  margin: 0;
  line-height: 1.4;
}

.file-info p {
  margin: 0;
  color: #21201c;
}

.file-size {
  color: #404040;
  font-size: 0.8rem;
}

.button-group {
  display: flex;
  gap: 12px;
}

.cancel-btn, .upload-btn {
  flex: 1;
  padding: 12px;
  border-radius: 6px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.cancel-btn {
  background: #f7fafc;
  border: 1px solid #e2e8f0;
  color: #21201c;
}

.cancel-btn:hover {
  background: #ececec;
  border-color: #cbd5e0;
}

.upload-btn {
  background: #21201c;
  border: none;
  color: white;
}

.upload-btn:disabled {
  background: #9e9e9e;
  cursor: not-allowed;
}

.upload-btn:not(:disabled):hover {
  background: #404040;
}

.error-message {
  text-align: center;
  border: 1px solid #6d2e36;
  border-radius: 5px;
  font-family: 'Avenir', Helvetica, Arial, sans-serif;
  color: #6d2e36;
}
</style>

<route lang="yaml">
meta:
  requiresAuth: true
  layout: withNavBar
</route>
