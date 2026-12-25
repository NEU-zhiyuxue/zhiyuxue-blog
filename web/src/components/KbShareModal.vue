<template>
  <div v-if="open" class="modal-mask" @keydown.esc="close">
    <div class="modal share-modal" role="dialog">
      <div class="modal-hd">分享知识库</div>
      <div class="modal-bd">
        <p class="muted" style="margin:0;font-size:13px">创建私密链接后，访客可通过该链接访问本知识库（含私密库）。链接失效或删除后专享访问立即失效。</p>
        <label class="share-field">
          <span>有效时长</span>
          <select class="tool-select share-select" v-model="duration">
            <option value="1d">1 天</option>
            <option value="7d">7 天</option>
            <option value="30d">30 天</option>
            <option value="forever">永久</option>
          </select>
        </label>
        <div class="share-create-row">
          <button class="btn" type="button" :disabled="creating" @click="create">创建链接</button>
          <span v-if="createdUrl" class="share-created">
            <input class="input" :value="createdUrl" readonly @focus="$event.target.select()" />
            <button class="btn ghost" type="button" @click="copy(createdUrl)">复制</button>
          </span>
        </div>
        <p v-if="error" class="error" style="margin:0">{{ error }}</p>
        <div class="share-list-hd">已创建的链接</div>
        <div v-if="loading" class="muted">加载中…</div>
        <div v-else-if="!items.length" class="muted">暂无分享链接</div>
        <div v-else class="share-list">
          <div v-for="item in items" :key="item.id" class="share-item">
            <div class="share-item-main">
              <div class="share-item-url">{{ absoluteUrl(item.path) }}</div>
              <div class="muted" style="font-size:12px">
                <span v-if="item.permanent">永久有效</span>
                <span v-else>到期 {{ formatTime(item.expiresAt) }}</span>
                <span v-if="item.expired" class="share-expired"> · 已失效</span>
                <span> · 创建于 {{ formatTime(item.createdAt) }}</span>
              </div>
            </div>
            <div class="share-item-ops">
              <button class="btn ghost" type="button" @click="copy(absoluteUrl(item.path))" :disabled="item.expired">复制</button>
              <button class="btn ghost danger-text" type="button" :disabled="deletingId === item.id" @click="remove(item)">删除</button>
            </div>
          </div>
        </div>
      </div>
      <div class="modal-ft">
        <button class="btn ghost" type="button" @click="close">关闭</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { api } from '../api'
import { confirmDialog } from '../dialog'
import { formatTime } from '../util'

const props = defineProps({
  open: { type: Boolean, default: false },
  kbId: { type: [String, Number], required: true }
})
const emit = defineEmits(['close'])

const duration = ref('7d')
const items = ref([])
const loading = ref(false)
const creating = ref(false)
const deletingId = ref(null)
const error = ref('')
const createdUrl = ref('')

function absoluteUrl(path) {
  if (!path) return ''
  if (/^https?:\/\//i.test(path)) return path
  return `${window.location.origin}${path}`
}

function close() {
  emit('close')
}

async function load() {
  if (!props.kbId) return
  loading.value = true
  error.value = ''
  try {
    const res = await api(`/api/admin/knowledge-bases/${props.kbId}/shares`)
    items.value = res.items || []
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function create() {
  creating.value = true
  error.value = ''
  try {
    const res = await api(`/api/admin/knowledge-bases/${props.kbId}/shares`, {
      method: 'POST',
      body: JSON.stringify({ duration: duration.value })
    })
    createdUrl.value = absoluteUrl(res.item?.path)
    await load()
  } catch (e) {
    error.value = e.message
  } finally {
    creating.value = false
  }
}

async function remove(item) {
  const ok = await confirmDialog('删除后该专享链接将立即失效，确定删除？')
  if (!ok) return
  deletingId.value = item.id
  error.value = ''
  try {
    await api(`/api/admin/knowledge-bases/${props.kbId}/shares/${item.id}`, { method: 'DELETE' })
    if (createdUrl.value && createdUrl.value.includes(item.token)) createdUrl.value = ''
    await load()
  } catch (e) {
    error.value = e.message
  } finally {
    deletingId.value = null
  }
}

async function copy(text) {
  try {
    await navigator.clipboard.writeText(text)
  } catch {
    const ta = document.createElement('textarea')
    ta.value = text
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    ta.remove()
  }
}

watch(() => props.open, (v) => {
  if (!v) return
  createdUrl.value = ''
  error.value = ''
  duration.value = '7d'
  load()
})
</script>
