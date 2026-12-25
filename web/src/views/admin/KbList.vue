<template>
  <div>
    <div class="page-head">
      <span></span>
      <button class="btn" @click="showCreate = true">新建知识库</button>
    </div>
    <p v-if="error" class="error">{{ error }}</p>

    <div class="kb-section">
      <div class="kb-section-title">公开</div>
      <div class="kb-grid" ref="publicEl">
        <article
          v-for="kb in publicItems"
          :key="kb.id"
          class="kb-card"
          :data-kb-id="kb.id"
          @click="openDocs(kb)"
          @pointerdown="onPointerDown(kb, 'public', $event)"
        >
          <div class="kb-card-hd">
            <svg class="book-ico" viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/><path d="M17.5 10.5c.88 0 1.73.09 2.5.26V9.24c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99zM13 12.49v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26V11.9c-.79-.15-1.64-.24-2.5-.24-1.7 0-3.24.3-4.5.83zm4.5 1.84c-1.7 0-3.24.29-4.5.83v1.66c1.13-.64 2.7-.99 4.5-.99.88 0 1.73.09 2.5.26v-1.52c-.79-.16-1.64-.24-2.5-.24z"/></svg>
            <span class="kb-card-title">{{ kb.title }}</span>
            <span class="kb-card-ops" @click.stop @pointerdown.stop>
              <button class="btn link" type="button" @click="edit(kb)">编辑</button>
              <button class="btn link danger-text" type="button" @click="remove(kb)">删除</button>
            </span>
          </div>
          <div v-for="doc in kb.recentDocuments || []" :key="doc.id" class="kb-card-doc">
            <span>{{ doc.title }}</span>
            <span>{{ formatTime(doc.updatedAt) }}</span>
          </div>
        </article>
      </div>
      <p v-if="!publicItems.length" class="muted">暂无公开知识库</p>
    </div>

    <div class="kb-section">
      <div class="kb-section-title">私密</div>
      <div class="kb-grid" ref="privateEl">
        <article
          v-for="kb in privateItems"
          :key="kb.id"
          class="kb-card"
          :data-kb-id="kb.id"
          @click="openDocs(kb)"
          @pointerdown="onPointerDown(kb, 'private', $event)"
        >
          <div class="kb-card-hd">
            <svg class="book-ico" viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zM9 6c0-1.66 1.34-3 3-3s3 1.34 3 3v2H9V6zm9 14H6V10h12v10zm-6-3c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2z"/></svg>
            <span class="kb-card-title">{{ kb.title }}</span>
            <span class="kb-card-ops" @click.stop @pointerdown.stop>
              <button class="btn link" type="button" @click="edit(kb)">编辑</button>
              <button class="btn link danger-text" type="button" @click="remove(kb)">删除</button>
            </span>
          </div>
          <div v-for="doc in kb.recentDocuments || []" :key="doc.id" class="kb-card-doc">
            <span>{{ doc.title }}</span>
            <span>{{ formatTime(doc.updatedAt) }}</span>
          </div>
        </article>
      </div>
      <p v-if="!privateItems.length" class="muted">暂无私密知识库</p>
    </div>

    <div v-if="showCreate || editing" class="modal-mask">
      <div class="modal">
        <div class="modal-hd">{{ editing ? '编辑知识库' : '新建知识库' }}</div>
        <div class="modal-bd">
          <label class="field">标题<input class="input" v-model="form.title" /></label>
          <label class="field">简介<textarea class="input" v-model="form.description" /></label>
          <label class="field">可见性
            <select class="input" v-model="form.visibility">
              <option value="public">公开</option>
              <option value="private">私密</option>
            </select>
          </label>
          <p v-if="formError" class="error">{{ formError }}</p>
        </div>
        <div class="modal-ft">
          <button class="btn ghost" @click="close">取消</button>
          <button class="btn" @click="save">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../../api'
import { confirmDialog } from '../../dialog'
import { formatTime } from '../../util'

const router = useRouter()

const items = ref([])
const error = ref('')
const showCreate = ref(false)
const editing = ref(null)
const form = reactive({ title: '', description: '', visibility: 'public' })
const formError = ref('')
const publicEl = ref(null)
const privateEl = ref(null)

const publicItems = computed(() => items.value.filter(k => k.visibility !== 'private'))
const privateItems = computed(() => items.value.filter(k => k.visibility === 'private'))

let dragKb = null
let dragGroup = null
let dragging = false
let suppressClick = false
let moveFn = null
let upFn = null
let holdTimer = null
let lineEl = null
let ghostEl = null
let dropIndex = -1

const HOLD_MS = 400
const CANCEL_PX = 8
const MOUSE_PX = 6

function needsHold(e) {
  return e.pointerType === 'touch' || e.pointerType === 'pen'
}

function clearHold() {
  if (holdTimer) {
    clearTimeout(holdTimer)
    holdTimer = null
  }
}

function detachPointer() {
  if (moveFn) window.removeEventListener('pointermove', moveFn)
  if (upFn) window.removeEventListener('pointerup', upFn)
  if (upFn) window.removeEventListener('pointercancel', upFn)
  moveFn = null
  upFn = null
}

async function load() {
  const res = await api('/api/admin/knowledge-bases')
  items.value = res.items || []
}

function openDocs(kb) {
  if (suppressClick) {
    suppressClick = false
    return
  }
  router.push(`/admin/knowledge-bases/${kb.id}/docs`)
}

function close() {
  showCreate.value = false
  editing.value = null
  formError.value = ''
}

function edit(kb) {
  editing.value = kb
  form.title = kb.title
  form.description = kb.description || ''
  form.visibility = kb.visibility || 'public'
}

async function save() {
  formError.value = ''
  try {
    if (editing.value) {
      await api(`/api/admin/knowledge-bases/${editing.value.id}`, {
        method: 'PUT',
        body: JSON.stringify(form)
      })
    } else {
      await api('/api/admin/knowledge-bases', {
        method: 'POST',
        body: JSON.stringify(form)
      })
    }
    close()
    await load()
  } catch (e) {
    formError.value = e.message
  }
}

async function remove(kb) {
  if (!await confirmDialog(`删除知识库「${kb.title}」？需先清空文档。`)) return
  try {
    await api(`/api/admin/knowledge-bases/${kb.id}`, { method: 'DELETE' })
    await load()
  } catch (e) {
    error.value = e.message
  }
}

function listOf(group) {
  return group === 'private' ? privateItems.value : publicItems.value
}

function containerOf(group) {
  return group === 'private' ? privateEl.value : publicEl.value
}

function onPointerDown(kb, group, e) {
  if (e.button !== 0 || dragKb) return
  if (e.target.closest('.kb-card-ops, button, a, input, select, textarea')) return
  const startX = e.clientX
  const startY = e.clientY
  const hold = needsHold(e)
  dragKb = kb
  dragGroup = group
  clearHold()

  if (hold) {
    holdTimer = setTimeout(() => {
      holdTimer = null
      if (!dragKb || dragging) return
      startDrag(kb)
      placeLine(startY)
    }, HOLD_MS)
  }

  moveFn = (ev) => {
    const dist = Math.hypot(ev.clientX - startX, ev.clientY - startY)
    if (!dragging) {
      if (hold) {
        if (holdTimer && dist > CANCEL_PX) {
          clearHold()
          detachPointer()
          dragKb = null
          dragGroup = null
        }
        return
      }
      if (dist < MOUSE_PX) return
      startDrag(kb)
    }
    placeLine(ev.clientY)
  }
  upFn = () => {
    clearHold()
    detachPointer()
    if (!dragging) {
      dragKb = null
      dragGroup = null
      return
    }
    suppressClick = true
    const index = dropIndex
    const moved = dragKb
    const groupName = dragGroup
    endDrag()
    if (moved && groupName && index >= 0) commitReorder(moved, groupName, index)
  }
  window.addEventListener('pointermove', moveFn)
  window.addEventListener('pointerup', upFn)
  window.addEventListener('pointercancel', upFn)
}

function startDrag(kb) {
  dragging = true
  document.body.classList.add('tree-dragging-body')
  ghostEl = document.createElement('div')
  ghostEl.className = 'tree-drag-ghost'
  ghostEl.textContent = kb.title || ''
  document.body.appendChild(ghostEl)
  lineEl = document.createElement('div')
  lineEl.className = 'kb-drop-line'
  document.body.appendChild(lineEl)
}

function placeLine(clientY) {
  const list = listOf(dragGroup)
  const box = containerOf(dragGroup)
  if (!box || !lineEl || !ghostEl) return
  ghostEl.style.left = (box.getBoundingClientRect().left + 12) + 'px'
  ghostEl.style.top = (clientY - 14) + 'px'
  const cards = [...box.querySelectorAll('.kb-card')]
  let index = list.length
  let y = box.getBoundingClientRect().top
  for (let i = 0; i < cards.length; i++) {
    const r = cards[i].getBoundingClientRect()
    const mid = r.top + r.height / 2
    if (clientY < mid) {
      index = i
      y = r.top
      break
    }
    y = r.bottom
  }
  dropIndex = index
  lineEl.style.left = box.getBoundingClientRect().left + 'px'
  lineEl.style.width = box.getBoundingClientRect().width + 'px'
  lineEl.style.top = (y - 1) + 'px'
  lineEl.style.display = 'block'
}

function endDrag() {
  clearHold()
  dragging = false
  dragKb = null
  dragGroup = null
  dropIndex = -1
  document.body.classList.remove('tree-dragging-body')
  lineEl?.remove()
  ghostEl?.remove()
  lineEl = null
  ghostEl = null
}

async function commitReorder(moved, group, index) {
  const list = [...listOf(group)]
  const from = list.findIndex(k => String(k.id) === String(moved.id))
  if (from < 0) return
  let to = index
  if (from < to) to -= 1
  if (to < 0) to = 0
  if (from === to) return
  const [item] = list.splice(from, 1)
  list.splice(to, 0, item)
  const next = items.value.map(k => ({ ...k }))
  list.forEach((k, i) => {
    const row = next.find(x => String(x.id) === String(k.id))
    if (row) row.sortOrder = i
  })
  items.value = next
  try {
    await Promise.all(list.map((k, i) => api(`/api/admin/knowledge-bases/${k.id}`, {
      method: 'PUT',
      body: JSON.stringify({ sortOrder: i })
    })))
  } catch (e) {
    error.value = e.message
    await load()
  }
}

onMounted(load)
onBeforeUnmount(() => {
  clearHold()
  detachPointer()
  endDrag()
})
</script>
