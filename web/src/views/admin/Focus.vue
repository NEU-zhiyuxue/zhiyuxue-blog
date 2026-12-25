<template>
  <div class="main-card">
    <p class="muted" style="margin-top:0">作者的专注统计</p>
    <p v-if="error" class="error">{{ error }}</p>
    <p v-else-if="loading" class="muted">加载中…</p>
    <FocusStatsPanel v-else :sessions="sessions" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import FocusStatsPanel from '../../components/FocusStatsPanel.vue'
import { api } from '../../api'

const sessions = ref([])
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  try {
    const res = await api('/api/public/focus-sessions')
    sessions.value = res.items || []
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
})
</script>
