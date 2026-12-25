<template>
  <VisitorShell :bare="route.name === 'share-doc'">
    <template #bar>
      <div class="crumb">
        <router-link to="/">开始</router-link>
        <span>/</span>
        <router-link v-if="route.name === 'share-doc'" :to="basePath">{{ kb.title || '分享知识库' }}</router-link>
        <span v-else>{{ kb.title || '分享知识库' }}</span>
        <template v-if="route.name === 'share-doc' && docTitle">
          <span>/</span>
          <span>{{ docTitle }}</span>
        </template>
      </div>
    </template>
    <template #nav>
      <router-link to="/">
        <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-5v-6H10v6H5a1 1 0 0 1-1-1v-9.5z"/></svg>
        <span class="nav-label">首页</span>
      </router-link>
      <router-link :to="basePath" custom v-slot="{ href, navigate }">
        <a :href="href" :class="{ active: route.name === 'share-kb' }" @click="navigate">
          <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M8 6h12M8 12h12M8 18h12"/><path d="M4 6h.01M4 12h.01M4 18h.01"/></svg>
          <span class="nav-label">目录</span>
        </a>
      </router-link>
      <template v-for="doc in nested" :key="doc.docSlug || doc.id">
        <div
          v-if="doc.kind === 'group'"
          class="nav-item"
          :style="{ paddingLeft: (4 + doc.depth * 14) + 'px' }"
        >
          <button
            v-if="parents.has(String(doc.id))"
            type="button"
            class="tree-twist"
            :class="{ closed: collapsed.has(String(doc.id)) }"
            @click.stop="toggle(doc.id)"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
          </button>
          <span v-else class="tree-twist-spacer"></span>
          <svg class="nav-ico" viewBox="0 0 24 24" fill="currentColor"><path d="m9.17 6 2 2H20v10H4V6h5.17M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z"/></svg>
          <span class="nav-label">{{ doc.title }}</span>
        </div>
        <router-link
          v-else
          :class="[{ active: doc.docSlug === route.params.doc }]"
          :style="{ paddingLeft: (4 + doc.depth * 14) + 'px' }"
          :to="`${basePath}/${doc.docSlug}`"
        >
          <button
            v-if="parents.has(String(doc.id))"
            type="button"
            class="tree-twist"
            :class="{ closed: collapsed.has(String(doc.id)) }"
            @click.stop.prevent="toggle(doc.id)"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
          </button>
          <span v-else class="tree-twist-spacer"></span>
          <svg class="nav-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M19 5v14H5V5h14m0-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z"/><path d="M14 17H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z"/></svg>
          <span class="nav-label">{{ doc.title }}</span>
        </router-link>
      </template>
    </template>
    <p v-if="error" class="error" style="padding:16px">{{ error }}</p>
    <router-view v-else />
  </VisitorShell>
</template>

<script setup>
import { computed, onMounted, provide, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import VisitorShell from '../components/VisitorShell.vue'
import { api } from '../api'
import { filterCollapsed, parentIdSet, treeOrder } from '../util'

const route = useRoute()
const kb = ref({})
const tree = ref([])
const error = ref('')
const docTitle = ref('')
const collapsed = ref(new Set())
const basePath = computed(() => `/s/${route.params.token}`)
const parents = computed(() => parentIdSet(tree.value))
const nested = computed(() => filterCollapsed(treeOrder(tree.value), collapsed.value))

provide('visitorKb', kb)
provide('visitorTree', tree)
provide('visitorError', error)
provide('visitorDocTitle', docTitle)
provide('visitorCollapsed', collapsed)
provide('visitorBasePath', basePath)
provide('visitorShareToken', computed(() => route.params.token))

function toggle(id) {
  const next = new Set(collapsed.value)
  const key = String(id)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsed.value = next
}

async function load() {
  try {
    const res = await api(`/api/public/share/${route.params.token}`)
    kb.value = res.knowledgeBase || {}
    tree.value = res.documents || []
    error.value = ''
  } catch (e) {
    kb.value = {}
    tree.value = []
    error.value = e.message || '分享链接无效'
  }
}

onMounted(load)
watch(() => route.params.token, load)
watch(() => route.params.doc, (v) => {
  if (!v) docTitle.value = ''
})
</script>
