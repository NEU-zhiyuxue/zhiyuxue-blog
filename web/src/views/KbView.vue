<template>
  <div class="main-card">
    <div class="kb-hero">
      <div class="kb-hero-left">
        <div class="kb-hero-icon">
          <svg viewBox="0 0 24 24" width="32" height="32" fill="currentColor"><path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/><path d="M17.5 10.5c.88 0 1.73.09 2.5.26V9.24c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99zM13 12.49v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26V11.9c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.3-4.5.83zm4.5 1.84c-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26v-1.52c-.79-.16-1.64-.24-2.5-.24z"/></svg>
        </div>
        <div>
          <h1>{{ kb.title || '知识库' }}</h1>
          <div class="kb-meta">
            <span>{{ tree.length }} 文档</span>
            <span v-if="kb.updatedAt">更新 {{ formatTime(kb.updatedAt) }}</span>
          </div>
        </div>
      </div>
    </div>

    <p v-if="kb.description" class="kb-intro">{{ kb.description }}</p>

    <p v-if="error" class="error">{{ error }}</p>
    <template v-for="doc in nested" :key="doc.docSlug || doc.id">
      <div
        v-if="doc.kind === 'group'"
        class="doc-row"
        :style="{ paddingLeft: (8 + doc.depth * 14) + 'px' }"
      >
        <button
          v-if="parents.has(String(doc.id))"
          type="button"
          class="tree-twist"
          :class="{ closed: collapsed && collapsed.has(String(doc.id)) }"
          @click.stop="toggle(doc.id)"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
        </button>
        <span v-else class="tree-twist-spacer"></span>
        <svg class="doc-row-ico" viewBox="0 0 24 24" fill="currentColor"><path d="m9.17 6 2 2H20v10H4V6h5.17M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z"/></svg>
        <div class="doc-row-title">{{ doc.title }}</div>
        <div class="doc-row-time">{{ formatTime(doc.updatedAt) }}</div>
      </div>
      <router-link
        v-else
        class="doc-row"
        :style="{ paddingLeft: (8 + doc.depth * 14) + 'px' }"
        :to="`${basePath}/${doc.docSlug}`"
      >
        <button
          v-if="parents.has(String(doc.id))"
          type="button"
          class="tree-twist"
          :class="{ closed: collapsed && collapsed.has(String(doc.id)) }"
          @click.stop.prevent="toggle(doc.id)"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
        </button>
        <span v-else class="tree-twist-spacer"></span>
        <svg class="doc-row-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M19 5v14H5V5h14m0-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z"/><path d="M14 17H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z"/></svg>
        <div class="doc-row-title">{{ doc.title }}</div>
        <div class="doc-row-time">{{ formatTime(doc.updatedAt) }}</div>
      </router-link>
    </template>
    <p v-if="!error && !nested.length" class="muted" style="padding:8px">暂无文档</p>
  </div>
</template>

<script setup>
import { computed, inject } from 'vue'
import { useRoute } from 'vue-router'
import { filterCollapsed, formatTime, parentIdSet, treeOrder } from '../util'

const route = useRoute()
const kb = inject('visitorKb')
const tree = inject('visitorTree')
const error = inject('visitorError')
const collapsed = inject('visitorCollapsed', null)
const injectedBase = inject('visitorBasePath', null)
const basePath = computed(() => injectedBase?.value || `/${route.params.kb}`)
const parents = computed(() => parentIdSet(tree.value))
const nested = computed(() => {
  const ordered = treeOrder(tree.value)
  return collapsed ? filterCollapsed(ordered, collapsed.value) : ordered
})

function toggle(id) {
  if (!collapsed) return
  const next = new Set(collapsed.value)
  const key = String(id)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsed.value = next
}
</script>
