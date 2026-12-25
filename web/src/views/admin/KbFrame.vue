<template>
  <div class="kb-work" :class="{ 'no-outline': !showOutline, 'side-open': sideOpen }">
    <div v-if="toast" class="toast">{{ toast }}</div>
    <div class="side-backdrop" @click="sideOpen = false"></div>
    <div class="kb-side-fill">
      <router-link class="brand" to="/admin/knowledge-bases" @click="sideOpen = false">
        <img class="brand-logo" :src="logo" alt="" />
        <div class="brand-title">志于学</div>
      </router-link>
      <div class="side-search-row">
        <form class="side-search" @submit.prevent>
          <input ref="searchEl" class="input side-search-input" v-model="q" placeholder="搜索" />
          <span class="kbd">Ctrl+J</span>
        </form>
        <button type="button" class="side-plus" title="新建" @click.stop="menuOpen = !menuOpen">
          <svg viewBox="0 0 24 24" width="16" height="16"><path d="M12 5v14M5 12h14"/></svg>
        </button>
        <div v-if="menuOpen" class="add-pop" @click.stop>
          <button type="button" @click="create('doc')">文档</button>
          <button type="button" @click="create('group')">新建分组</button>
        </div>
      </div>
      <nav class="nav" ref="navEl" @click.capture="onNavClick" @click="sideOpen = false">
        <router-link to="/admin/knowledge-bases" custom v-slot="{ href, navigate }">
          <a :href="href" @click="navigate">
            <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-5v-6H10v6H5a1 1 0 0 1-1-1v-9.5z"/></svg>
            <span class="nav-label">首页</span>
          </a>
        </router-link>
        <router-link :to="`/admin/knowledge-bases/${kbId}/docs`" custom v-slot="{ href, navigate }">
          <a :href="href" :class="{ active: route.name === 'admin-docs' }" @click="createParent = null; navigate($event)">
            <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M8 6h12M8 12h12M8 18h12"/><path d="M4 6h.01M4 12h.01M4 18h.01"/></svg>
            <span class="nav-label">目录</span>
          </a>
        </router-link>
        <template v-for="item in visible" :key="item.id">
          <div
            v-if="item.kind === 'group'"
            class="nav-item"
            :data-doc-id="item.id"
            :class="{ active: createParent === item.id }"
            :style="{ paddingLeft: (4 + item.depth * 14) + 'px' }"
            @click="createParent = item.id"
            @pointerdown="onPointerDown(item, $event)"
          >
            <button
              v-if="parents.has(String(item.id))"
              type="button"
              class="tree-twist"
              :class="{ closed: collapsed.has(String(item.id)) }"
              @pointerdown.stop
              @click.stop="toggle(item.id)"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
            </button>
            <span v-else class="tree-twist-spacer"></span>
            <svg class="nav-ico" viewBox="0 0 24 24" fill="currentColor"><path d="m9.17 6 2 2H20v10H4V6h5.17M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z"/></svg>
            <span class="nav-label">{{ item.title }}</span>
            <button type="button" class="nav-rename" title="重命名" @pointerdown.stop @click.stop="rename(item)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/></svg>
            </button>
          </div>
          <router-link
            v-else
            draggable="false"
            :data-doc-id="item.id"
            :class="{ active: String(item.id) === String(route.params.id) }"
            :style="{ paddingLeft: (4 + item.depth * 14) + 'px' }"
            :to="`/admin/knowledge-bases/${kbId}/documents/${item.id}`"
            @click="createParent = item.parentId || null"
            @pointerdown="onPointerDown(item, $event)"
          >
            <button
              v-if="parents.has(String(item.id))"
              type="button"
              class="tree-twist"
              :class="{ closed: collapsed.has(String(item.id)) }"
              @pointerdown.stop
              @click.stop.prevent="toggle(item.id)"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
            </button>
            <span v-else class="tree-twist-spacer"></span>
            <svg class="nav-ico" viewBox="0 0 24 24" fill="currentColor"><path d="M19 5v14H5V5h14m0-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z"/><path d="M14 17H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z"/></svg>
            <span class="nav-label">{{ item.title }}</span>
            <button type="button" class="nav-rename" title="重命名" @pointerdown.stop @click.stop.prevent="rename(item)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/></svg>
            </button>
          </router-link>
        </template>
      </nav>
    </div>
    <div class="kb-work-main">
      <button type="button" class="menu-btn kb-menu-btn" title="菜单" @click="sideOpen = !sideOpen">
        <svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/></svg>
      </button>
      <router-view />
    </div>
    <aside v-if="showOutline" class="outline">
      <div class="outline-title">大纲</div>
      <a
        v-for="(h, i) in outline"
        :key="h.id"
        :class="'l' + h.level"
        :title="h.text"
        href="#"
        @click.prevent="jump(i)"
        v-html="h.html != null ? h.html : escapeHtml(h.text || '')"
      ></a>
      <div v-if="!outline.length" class="muted">无标题</div>
    </aside>
  </div>
</template>

<script setup>
import { computed, inject, onBeforeUnmount, onMounted, provide, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import logo from '../../assets/zhiyuxue.jpg'
import { api } from '../../api'
import { promptDialog } from '../../dialog'
import { useTreeDrag } from '../../treeDrag'
import { escapeHtml, filterCollapsed, parentIdSet, treeOrder } from '../../util'

const route = useRoute()
const router = useRouter()
const kbId = computed(() => route.params.kbId)
const docs = ref([])
const q = ref('')
const menuOpen = ref(false)
const createParent = ref(null)
const searchEl = ref(null)
const outline = ref([])
const treeTick = ref(0)
const navEl = ref(null)
const toast = ref('')
const collapsed = ref(new Set())
const sideOpen = ref(false)
let toastTimer = null
const showOutline = computed(() => route.name === 'admin-edit' || route.name === 'admin-read')
const adminDocTitle = inject('adminDocTitle', null)

const ordered = computed(() => treeOrder(docs.value))
const parents = computed(() => parentIdSet(docs.value))
const visible = computed(() => {
  const text = q.value.trim()
  let list = ordered.value
  if (text) list = list.filter(d => (d.title || '').includes(text))
  else list = filterCollapsed(list, collapsed.value)
  return list
})

provide('adminOutline', outline)
provide('reloadKbTree', loadDocs)
provide('kbTreeTick', treeTick)
provide('adminCollapsed', collapsed)
provide('adminToast', (text) => {
  toast.value = text
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 1800)
})

const { onPointerDown, onNavClick, cleanup } = useTreeDrag(docs, navEl, loadDocs)

watch(() => route.fullPath, () => { sideOpen.value = false })

watch(() => adminDocTitle && adminDocTitle.value, (v) => {
  const id = route.params.id
  if (!id || !v) return
  const item = docs.value.find(d => String(d.id) === String(id))
  if (item) item.title = v
})

watch(() => route.params.id, () => {
  outline.value = []
})

function toggle(id) {
  const next = new Set(collapsed.value)
  const key = String(id)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsed.value = next
}

async function loadDocs() {
  const res = await api(`/api/admin/knowledge-bases/${kbId.value}/documents`)
  docs.value = res.items || []
  treeTick.value++
}

async function rename(item) {
  const next = await promptDialog('名称', item.title || '')
  if (next == null) return
  const title = next.trim()
  if (!title || title === item.title) return
  await api(`/api/admin/documents/${item.id}`, {
    method: 'PUT',
    body: JSON.stringify({ title })
  })
  if (String(route.params.id) === String(item.id) && adminDocTitle) adminDocTitle.value = title
  await loadDocs()
}

async function create(kind) {
  menuOpen.value = false
  const parentId = createParent.value
  if (kind === 'group') {
    const title = await promptDialog('分组名称', '未命名分组')
    if (!title || !title.trim()) return
    await api(`/api/admin/knowledge-bases/${kbId.value}/documents`, {
      method: 'POST',
      body: JSON.stringify({ title: title.trim(), kind: 'group', parentId, contentHtml: '', status: 'published' })
    })
    await loadDocs()
    return
  }
  const res = await api(`/api/admin/knowledge-bases/${kbId.value}/documents`, {
    method: 'POST',
    body: JSON.stringify({ title: '未命名文档', kind: 'doc', parentId, contentHtml: '', status: 'draft' })
  })
  await loadDocs()
  router.push(`/admin/knowledge-bases/${kbId.value}/documents/${res.item.id}`)
}

function jump(index) {
  const heads = document.querySelectorAll('.kb-work-main .tiptap h1, .kb-work-main .tiptap h2, .kb-work-main .tiptap h3, .kb-work-main .tiptap h4, .kb-work-main .tiptap h5, .kb-work-main .prose h1, .kb-work-main .prose h2, .kb-work-main .prose h3, .kb-work-main .prose h4, .kb-work-main .prose h5')
  heads[index]?.scrollIntoView({ block: 'start' })
}

function onKey(e) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'j') {
    e.preventDefault()
    searchEl.value?.focus()
  }
}

function closeMenu() {
  menuOpen.value = false
}

onMounted(() => {
  loadDocs()
  window.addEventListener('keydown', onKey)
  window.addEventListener('click', closeMenu)
})
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
  window.removeEventListener('click', closeMenu)
  clearTimeout(toastTimer)
  cleanup()
})
</script>
