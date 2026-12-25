<template>
  <VisitorShell bar-title="搜索" section-title="知识库">
    <template #nav>
      <router-link to="/">
        <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-5v-6H10v6H5a1 1 0 0 1-1-1v-9.5z"/></svg>
        <span class="nav-label">开始</span>
      </router-link>
      <router-link to="/focus">
        <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="13" r="7"/><path d="M12 13V9"/><path d="M9 3h6"/></svg>
        <span class="nav-label">专注</span>
      </router-link>
    </template>
    <template #section>
      <router-link
        v-for="kb in home.knowledgeBases || []"
        :key="kb.kbSlug"
        :to="`/${kb.kbSlug}`"
      >
        <svg class="nav-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/><path d="M17.5 10.5c.88 0 1.73.09 2.5.26V9.24c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99zM13 12.49v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26V11.9c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.3-4.5.83zm4.5 1.84c-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26v-1.52c-.79-.16-1.64-.24-2.5-.24z"/></svg>
        <span class="nav-label">{{ kb.title }}</span>
      </router-link>
    </template>

    <div class="main-card">
      <form class="search-bar" @submit.prevent="run">
        <input class="input" v-model="q" placeholder="搜索文章标题或正文" />
        <button class="btn" type="submit">搜索</button>
      </form>
      <p v-if="error" class="error">{{ error }}</p>
      <router-link
        v-for="item in items"
        :key="item.path"
        class="doc-row"
        :to="item.path"
      >
        <svg class="doc-row-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M19 5v14H5V5h14m0-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z"/><path d="M14 17H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z"/></svg>
        <div>
          <div class="doc-row-title">{{ item.title }}</div>
          <div class="doc-row-path">{{ item.excerpt || item.kbTitle }}</div>
        </div>
        <div class="doc-row-time">{{ item.kbTitle }}</div>
      </router-link>
      <p v-if="searched && !items.length" class="muted" style="padding:8px">无结果</p>
    </div>
  </VisitorShell>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import VisitorShell from '../components/VisitorShell.vue'
import { api } from '../api'

const route = useRoute()
const router = useRouter()
const home = reactive({ knowledgeBases: [] })
const q = ref(route.query.q || '')
const items = ref([])
const error = ref('')
const searched = ref(false)

async function run() {
  router.replace({ query: q.value ? { q: q.value } : {} })
  if (!q.value.trim()) {
    items.value = []
    searched.value = false
    return
  }
  error.value = ''
  try {
    const res = await api(`/api/public/search?q=${encodeURIComponent(q.value)}`)
    items.value = res.items || []
    searched.value = true
  } catch (e) {
    error.value = e.message
  }
}

onMounted(async () => {
  try {
    const res = await api('/api/public/home')
    home.knowledgeBases = res.knowledgeBases || []
  } catch (_) {}
  run()
})
</script>
