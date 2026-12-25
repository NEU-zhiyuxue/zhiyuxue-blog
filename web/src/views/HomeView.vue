<template>
  <VisitorShell bar-title="开始" section-title="知识库">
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
        v-for="kb in data.knowledgeBases || []"
        :key="kb.kbSlug"
        :to="`/${kb.kbSlug}`"
      >
        <svg class="nav-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/><path d="M17.5 10.5c.88 0 1.73.09 2.5.26V9.24c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99zM13 12.49v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26V11.9c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.3-4.5.83zm4.5 1.84c-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26v-1.52c-.79-.16-1.64-.24-2.5-.24z"/></svg>
        <span class="nav-label">{{ kb.title }}</span>
      </router-link>
      <div v-if="!(data.knowledgeBases || []).length" class="muted" style="padding:8px 10px;font-size:12px">暂无知识库</div>
    </template>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-else-if="loading" class="muted">加载中…</p>
    <div v-else class="kb-grid">
      <article
        v-for="kb in data.knowledgeBases || []"
        :key="kb.kbSlug"
        class="kb-card"
        @click="$router.push(`/${kb.kbSlug}`)"
      >
        <div class="kb-card-hd">
          <svg class="book-ico" viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/><path d="M17.5 10.5c.88 0 1.73.09 2.5.26V9.24c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99zM13 12.49v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26V11.9c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.3-4.5.83zm4.5 1.84c-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26v-1.52c-.79-.16-1.64-.24-2.5-.24z"/></svg>
          <span class="kb-card-title">{{ kb.title }}</span>
        </div>
        <div v-for="doc in recentOf(kb)" :key="doc.path || doc.docSlug" class="kb-card-doc">
          <span>{{ doc.title }}</span>
          <span>{{ formatTime(doc.updatedAt) }}</span>
        </div>
      </article>
    </div>
    <p v-if="!loading && !error && !(data.knowledgeBases || []).length" class="muted">暂无知识库</p>
  </VisitorShell>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import VisitorShell from '../components/VisitorShell.vue'
import { api } from '../api'
import { formatTime } from '../util'

const data = reactive({ knowledgeBases: [], recentDocuments: [] })
const loading = ref(true)
const error = ref('')

function recentOf(kb) {
  if (Array.isArray(kb.recentDocuments) && kb.recentDocuments.length) {
    return kb.recentDocuments.slice(0, 3)
  }
  return (data.recentDocuments || []).filter(d => d.kbSlug === kb.kbSlug).slice(0, 3)
}

onMounted(async () => {
  try {
    const res = await api('/api/public/home')
    data.knowledgeBases = res.knowledgeBases || []
    data.recentDocuments = res.recentDocuments || []
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
})
</script>
