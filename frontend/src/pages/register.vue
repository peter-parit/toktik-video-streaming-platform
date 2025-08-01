<script setup lang="ts">
  import { ref } from 'vue';
  import { useRouter } from 'vue-router';
  import axios from 'axios';
  import type { VForm } from 'vuetify/components';

  const router = useRouter();

  const valid = ref(true);
  const username = ref('');
  const password = ref('');
  const confirmPassword = ref('');
  const errorMessage = ref('');

  const usernameRules = [
    (v: string) => !!v || 'Username is required',
    (v: string) =>
      (v && v.length >= 3) || 'Username must be at least 3 characters',
  ];

  const passwordRules = [
    (v: string) => !!v || 'Password is required',
    (v: string) =>
      (v && v.length >= 6) || 'Password must be at least 6 characters',
  ];

  const confirmPasswordRules = [
    (v: string) => !!v || 'Please confirm your password',
    (v: string) => v === password.value || 'Passwords do not match',
  ];

  const form = ref<VForm | null>(null);

  const submit = async () => {
    if (form.value?.validate()) {
      const formData = new FormData();
      formData.append('username', username.value);
      formData.append('password', password.value);
      try {
        const response = await axios.post('/api/user/register', formData);

        if (response.data.success) {
          await router.push({ path: '/login' , query: {} });
        } else {
          errorMessage.value = 'This user already exists. Try again.'
          username.value = '';
          password.value = '';
          confirmPassword.value = '';
          form.value?.reset();
          form.value?.resetValidation();
        }

      } catch (error) {
        errorMessage.value = 'Registration failed. Please try again.';
        alert('Error: ' + error);
      }
    }
  };

  const cancel = () => {
    if (usernameRules.length !== 0 || passwordRules.length !== 0) {
      username.value = '';
      password.value = '';
      confirmPassword.value = '';
      errorMessage.value = '';
    }
    if (form.value) {
      form.value.reset();
      form.value.resetValidation();
    }
    router.go(-1);
  };
</script>

<template>
  <v-main>
    <div class="background">
      <div class="form-container">
        <h1>Register to TokTik</h1>
        <p v-if="errorMessage !== ''" class="error-message pa-2"><strong>{{ errorMessage }}</strong></p>
        <v-form ref="form" v-model="valid">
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
            <v-row>
              <v-col>
                <v-text-field
                  v-model="confirmPassword"
                  label="Confirm Password"
                  required
                  :rules="confirmPasswordRules"
                  type="password"
                />
              </v-col>
            </v-row>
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
                    Register
                  </v-btn>
                </div>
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
  font-size: clamp(1.5rem, 5vw, 4rem)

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
