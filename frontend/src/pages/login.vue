<script setup lang="ts">
  import { ref } from 'vue';
  import { useRouter } from 'vue-router';
  import axios from 'axios';
  import type { VForm } from 'vuetify/components';
  import { useAuthStore } from '@/stores/auth.ts';

  const router = useRouter();
  const authStore = useAuthStore();

  const valid = ref(true);
  const username = ref('');
  const password = ref('');
  const errorCredentials = ref<string>('');

  const usernameRules = [(v: string) => !!v || 'Username is required'];
  const passwordRules = [(v: string) => !!v || 'Password is required'];

  const form = ref<VForm | null>(null);

  const submit = async () => {
    if (form.value?.validate()) {
      try {
        const formData = new FormData();
        formData.append('username', username.value);
        formData.append('password', password.value);

        const { data } = await axios.post('/api/user/login', formData);

        if (data.loggedIn) {
          await authStore.login(data.token, username.value, data.userId);

          if (errorCredentials.value !== '') {
            errorCredentials.value = '';
          }

          await router.push({ path: '/' });
        } else {
          alert('Unable to login. Please try again.')
        }
      } catch (error) {
        if (axios.isAxiosError(error)) {
          if (error.response?.status === 401) {
            errorCredentials.value = 'Invalid username or password.'
            username.value = '';
            password.value = '';
            form.value?.reset();
            form.value?.resetValidation();
          } else {
            alert('Login failed: ' + (error.response?.data?.message || error.message));
          }
        } else {
          alert('Unexpected error: ' + error);
        }
      }
    }
  };

  const cancel = () => {
    router.push('/welcome')
  };
</script>

<template>
  <v-main>
    <div class="background">
      <div class="form-container">
        <h1>Login to TokTik</h1>
        <p v-if="errorCredentials !== ''" class="error-message pa-2"><strong>{{ errorCredentials }}</strong></p>
        <v-form ref="form" v-model="valid">
          <v-container>
            <v-row>
              <v-col>
                <v-container>
                  <v-row>
                    <v-col>
                      <v-text-field
                        v-model="username"
                        label="Username"
                        required
                        :rules="usernameRules"
                      />
                    </v-col>
                  </v-row>
                  <v-row>
                    <v-col>
                      <v-text-field
                        v-model="password"
                        label="Password"
                        required
                        :rules="passwordRules"
                        type="password"
                      />
                    </v-col>
                  </v-row>
                </v-container>
                <v-row>
                  <v-col>
                    <div class="button-group">
                      <v-btn class="btn" size="x-large" @click="cancel">
                        Cancel
                      </v-btn>
                      <v-btn
                        class="btn"
                        :disabled="!valid"
                        size="x-large"
                        @click="submit"
                      >
                        Login
                      </v-btn>
                    </div>
                  </v-col>
                </v-row>

              </v-col>
            </v-row>
          </v-container>
        </v-form>
      </div>
    </div>
  </v-main>
</template>

<style scoped lang="sass">
.background
  display: flex
  justify-content: center
  align-items: center
  height: 100vh
  width: 100vw
  background-color: #f5f5f3

.form-container
  padding: 1rem 2rem
  border-radius: 12px
  box-shadow: 0 8px 12px rgba(0, 0, 0, 0.1)
  background-color: #d1cdca
  text-align: center
  font-family: 'Avenir', Helvetica, Arial, sans-serif
  width: 40vw

h1
  color: #21201c
  font-size: clamp(1.3rem, 5vw, 4rem)

.button-group
  display: flex
  justify-content: center
  gap: 1rem
  width: 100%

.btn
  border: none
  border-radius: 5px
  font-family: 'Avenir', Helvetica, Arial, sans-serif
  font-size: 1.2rem
  color: #d1cdca
  cursor: pointer
  transition: background-color 0.3s
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1)
  background-color: #21201c
  text-transform: none !important

.btn:hover
  background-color: #404040

.btn:disabled
  background-color: #787878
  cursor: not-allowed

.input-field
  font-family: 'Avenir', Helvetica, Arial, sans-serif

.error-message
  border: 1px solid #6d2e36
  border-radius: 5px
  font-family: 'Avenir', Helvetica, Arial, sans-serif
  color: #6d2e36
</style>

<route lang="yaml">
meta:
  requiresAuth: false
</route>
