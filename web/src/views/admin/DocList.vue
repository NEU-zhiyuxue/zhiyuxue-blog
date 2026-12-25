<template>
  <div>
    <p v-if="error" class="error">{{ error }}</p>
    <div class="main-card" style="padding:8px 0" ref="listEl" @click.capture="onNavClick">
      <a
        v-for="doc in rows"
        :key="doc.id"
        class="doc-row"
        :data-doc-id="doc.id"
        :style="{ paddingLeft: (8 + doc.depth * 16) + 'px' }"
        href="#"
        @click.prevent="doc.kind === 'group' ? null : router.push(`/admin/knowledge-bases/${kbId}/documents/${doc.id}`)"
        @pointerdown="onPointerDown(doc, $event)"
      >
        <button
          v-if="parents.has(String(doc.id))"
          type="button"
          class="tree-twist"
          :class="{ closed: collapsed && collapsed.has(String(doc.id)) }"
          @pointerdown.stop
          @click.stop.prevent="toggle(doc.id)"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
        </button>
        <span v-else class="tree-twist-spacer"></span>
        <svg v-if="doc.kind === 'group'" class="doc-row-ico" viewBox="0 0 24 24" fill="currentColor"><path d="m9.17 6 2 2H20v10H4V6h5.17M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z"/></svg>
        <svg v-else class="doc-row-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M19 5v14H5V5h14m0-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z"/><path d="M14 17H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z"/></svg>
        <div class="doc-row-title">{{ doc.title }}</div>
        <div class="doc-row-end">
          <span class="doc-ops" @click.stop>
            <button class="nav-rename" type="button" title="重命名" @click="rename(doc)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/></svg>
            </button>
            <button class="btn link danger-text" type="button" @click="remove(doc)">删除</button>
          </span>
          <div class="doc-row-time">{{ formatTime(doc.updatedAt) }}</div>
        </div>
      </a>
      <p v-if="!rows.length" class="muted" style="padding:8px 16px">暂无文档</p>
    </div>
  </div>
</template>

<script setup>
import { computed, inject, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../../api'
import { confirmDialog, promptDialog } from '../../dialog'
import { useTreeDrag } from '../../treeDrag'
import { filterCollapsed, formatTime, parentIdSet, treeOrder } from '../../util'

const route = useRoute()
const router = useRouter()
const adminDocTitle = inject('adminDocTitle', null)
const collapsed = inject('adminCollapsed', null)
const items = ref([])
const error = ref('')
const listEl = ref(null)
const kbId = computed(() => route.params.kbId)
const parents = computed(() => parentIdSet(items.value))
const rows = computed(() => {
  const ordered = treeOrder(items.value)
  return collapsed ? filterCollapsed(ordered, collapsed.value) : ordered
})
const treeTick = inject('kbTreeTick', null)
const reloadKbTree = inject('reloadKbTree', null)

async function load() {
  const res = await api(`/api/admin/knowledge-bases/${kbId.value}/documents`)
  items.value = res.items || []
}

async function reloadAll() {
  if (reloadKbTree) await reloadKbTree()
  else await load()
}

const { onPointerDown, onNavClick, cleanup } = useTreeDrag(items, listEl, reloadAll)

function toggle(id) {
  if (!collapsed) return
  const next = new Set(collapsed.value)
  const key = String(id)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsed.value = next
}

async function rename(doc) {
  const next = await promptDialog('名称', doc.title || '')
  if (next == null) return
  const title = next.trim()
  if (!title || title === doc.title) return
  await api(`/api/admin/documents/${doc.id}`, {
    method: 'PUT',
    body: JSON.stringify({ title })
  })
  if (String(route.params.id) === String(doc.id) && adminDocTitle) adminDocTitle.value = title
  await reloadAll()
}

async function remove(doc) {
  if (!await confirmDialog(`移入回收站「${doc.title}」？`)) return
  await api(`/api/admin/documents/${doc.id}`, { method: 'DELETE' })
  await reloadAll()
}

onMounted(load)
onBeforeUnmount(cleanup)
watch(() => treeTick && treeTick.value, load)
</script>

<style scoped>
.doc-ops {
  opacity: 0;
  display: flex;
  align-items: center;
  gap: 4px;
}
.doc-row:hover .doc-ops {
  opacity: 1;
}
.doc-row-end {
  display: flex;
  align-items: center;
  gap: 8px;
}
.doc-ops .nav-rename {
  opacity: 1;
  margin-left: 0;
}
</style>
