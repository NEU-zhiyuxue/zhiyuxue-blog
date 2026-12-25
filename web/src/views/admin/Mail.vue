<template>
  <div class="kb-work no-outline mail-frame" :class="{ 'side-open': sideOpen }">
    <div class="side-backdrop" @click="sideOpen = false"></div>
    <div class="kb-side-fill">
      <router-link class="brand" to="/admin/knowledge-bases" @click="sideOpen = false">
        <img class="brand-logo" :src="logo" alt="" />
        <div class="brand-title">志于学</div>
      </router-link>
      <div class="side-search-row">
        <div class="side-search mail-side-title">邮件</div>
        <button type="button" class="side-plus" title="写邮件" @click="startCompose()">
          <svg viewBox="0 0 24 24" width="16" height="16"><path d="M12 5v14M5 12h14"/></svg>
        </button>
      </div>
      <nav class="nav" @click="sideOpen = false">
        <router-link to="/admin/knowledge-bases" custom v-slot="{ href, navigate }">
          <a :href="href" @click="navigate">
            <svg class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-5v-6H10v6H5a1 1 0 0 1-1-1v-9.5z"/></svg>
            <span class="nav-label">首页</span>
          </a>
        </router-link>
        <div class="mail-nav-sep" aria-hidden="true"></div>
        <button
          v-for="f in orderedFolders"
          :key="f.name"
          type="button"
          class="nav-item"
          :class="{ active: folder === f.name && !reading && !composing }"
          @click="openFolder(f.name)"
        >
          <svg v-if="folderKind(f) === 'inbox'" class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M22 12h-6l-2 3h-4l-2-3H2"/><path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"/></svg>
          <svg v-else-if="folderKind(f) === 'sent'" class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M14.54 21.69a.5.5 0 0 0 .94-.03l6.5-19a.5.5 0 0 0-.63-.63l-19 6.5a.5.5 0 0 0-.03.94l7.93 3.18a2 2 0 0 1 1.11 1.11z"/><path d="m21.85 2.15-10.94 10.94"/></svg>
          <svg v-else-if="folderKind(f) === 'draft'" class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12.5 22H18a2 2 0 0 0 2-2V7l-5-5H6a2 2 0 0 0-2 2v10"/><path d="M14 2v4a2 2 0 0 0 2 2h4"/><path d="M10.4 12.6a2 2 0 1 1 3 3L8 21l-4 1 1-4Z"/></svg>
          <svg v-else-if="folderKind(f) === 'trash'" class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/><path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><path d="M10 11v6"/><path d="M14 11v6"/></svg>
          <svg v-else-if="folderKind(f) === 'junk'" class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M22 13V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v12c0 1.1.9 2 2 2h8"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/><path d="m17 17 5 5"/><path d="m22 17-5 5"/></svg>
          <svg v-else class="nav-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect width="20" height="16" x="2" y="4" rx="2"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/></svg>
          <span class="nav-label">{{ f.label || f.name }}</span>
        </button>
      </nav>
    </div>
    <div class="kb-work-main mail-main-pad">
      <button type="button" class="menu-btn kb-menu-btn" title="菜单" @click="sideOpen = !sideOpen">
        <svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/></svg>
      </button>
      <p v-if="error" class="error">{{ error }}</p>
      <form v-if="composing" class="main-card mail-compose" @submit.prevent="send">
        <input class="input" v-model="draft.to" placeholder="收件人" required />
        <input class="input" v-model="draft.cc" placeholder="抄送（可选）" />
        <input class="input" v-model="draft.subject" placeholder="主题" required />
        <textarea class="input" v-model="draft.body" placeholder="正文" rows="12" />
        <div class="mail-compose-ops">
          <button class="btn" type="submit" :disabled="sending">发送</button>
          <button class="btn ghost" type="button" @click="composing = false">取消</button>
        </div>
      </form>
      <div v-else-if="reading && current" class="main-card mail-read">
        <h2 class="mail-subject">{{ current.subject }}</h2>
        <div class="mail-read-meta">
          <div>
            <div class="mail-read-from">{{ displayName(current.from) }}</div>
            <div class="muted">发给 {{ current.to || '我' }}</div>
          </div>
          <div class="muted">{{ formatMailTime(current.sentAt, true) }}</div>
        </div>
        <div class="mail-compose-ops">
          <button class="btn ghost" type="button" @click="reply">回复</button>
        </div>
        <pre v-if="current.text" class="mail-body">{{ current.text }}</pre>
        <iframe v-else-if="current.html" class="mail-html" sandbox="" :srcdoc="current.html"></iframe>
        <p v-else class="muted">（无正文）</p>
        <ul v-if="current.attachments && current.attachments.length" class="mail-attach">
          <li v-for="(a, i) in current.attachments" :key="i">{{ a.name }}</li>
        </ul>
      </div>
      <div v-else class="main-card" style="padding:8px 0">
        <button
          v-for="m in messages"
          :key="folder + '-' + m.uid"
          type="button"
          class="doc-row mail-doc-row"
          :class="{ unread: !m.seen }"
          @click="openMessage(m.uid)"
        >
          <svg class="doc-row-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M4 6.5h16v11H4z"/><path d="M4 7l8 6 8-6"/></svg>
          <div class="doc-row-title">
            {{ m.subject || '(无主题)' }}
            <div class="doc-row-path">{{ displayName(listPeer(m)) }}</div>
          </div>
          <div class="doc-row-end">
            <div class="doc-row-time">{{ formatMailTime(m.sentAt) }}</div>
          </div>
        </button>
        <p v-if="!messages.length" class="muted" style="padding:8px 16px">暂无邮件</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, reactive, ref, watch } from 'vue'
import { api } from '../../api'
import logo from '../../assets/zhiyuxue.jpg'

const DEFAULT_FOLDERS = [
  { name: 'INBOX', label: '收件箱' },
  { name: 'Sent', label: '已发送' },
  { name: 'Drafts', label: '草稿箱' },
  { name: 'Trash', label: '已删除' },
  { name: 'Junk', label: '垃圾邮件' }
]

const mailChrome = inject('mailChrome', null)
const error = ref('')
const folders = ref(DEFAULT_FOLDERS.slice())
const folder = ref('INBOX')
const messages = ref([])
const current = ref(null)
const reading = ref(false)
const composing = ref(false)
const sending = ref(false)
const sideOpen = ref(false)
const draft = reactive({ to: '', cc: '', subject: '', body: '', inReplyTo: '' })
const cache = Object.create(null)
let loadSeq = 0

const currentFolderLabel = computed(() => {
  const hit = folders.value.find(f => f.name === folder.value)
  return hit ? (hit.label || hit.name) : folder.value
})

const orderedFolders = computed(() => {
  const rank = (f) => {
    const kind = folderKind(f)
    if (kind === 'inbox') return 0
    if (kind === 'sent') return 1
    if (kind === 'draft') return 2
    if (kind === 'trash') return 3
    if (kind === 'junk') return 4
    return 5
  }
  return [...folders.value].sort((a, b) => rank(a) - rank(b) || String(a.label || a.name).localeCompare(String(b.label || b.name), 'zh'))
})

function folderKind(f) {
  const n = String(f?.name || '').toLowerCase()
  const label = String(f?.label || '')
  if (n === 'inbox' || label === '收件箱') return 'inbox'
  if (n.includes('sent') || label.includes('已发送')) return 'sent'
  if (n.includes('draft') || label.includes('草稿')) return 'draft'
  if (n.includes('trash') || n.includes('deleted') || label.includes('已删除') || label.includes('回收')) return 'trash'
  if (n.includes('junk') || n.includes('spam') || label.includes('垃圾')) return 'junk'
  return 'other'
}

function syncChrome() {
  if (!mailChrome) return
  mailChrome.folderLabel = composing.value ? '写邮件' : (reading.value && current.value ? (current.value.subject || '邮件') : currentFolderLabel.value)
  mailChrome.composing = composing.value
  mailChrome.reading = reading.value
  mailChrome.refresh = refresh
  mailChrome.compose = () => startCompose()
  mailChrome.back = backToList
}

watch([folder, reading, composing, current, currentFolderLabel], syncChrome, { immediate: true })

function displayName(raw) {
  const s = String(raw || '').trim()
  if (!s) return '未知'
  const named = s.match(/^"?([^"<]+)"?\s*</)
  if (named && named[1].trim()) return named[1].trim()
  const email = (s.match(/<([^>]+)>/) || [])[1] || s
  return email.split('@')[0] || email
}

function listPeer(m) {
  const label = currentFolderLabel.value
  if (label.includes('已发送') || label.includes('草稿')) return m.to || m.from
  return m.from
}

function formatMailTime(v, full) {
  if (!v) return ''
  const d = new Date(v)
  if (Number.isNaN(d.getTime())) return String(v)
  const pad = (n) => String(n).padStart(2, '0')
  if (full) return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  const now = new Date()
  if (d.toDateString() === now.toDateString()) return `${pad(d.getHours())}:${pad(d.getMinutes())}`
  if (d.getFullYear() === now.getFullYear()) return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  return `${d.getFullYear()}/${d.getMonth() + 1}/${d.getDate()}`
}

async function loadFolders() {
  const res = await api('/api/admin/mail/folders')
  if (res.items && res.items.length) folders.value = res.items
  if (!folders.value.find(f => f.name === folder.value) && folders.value.length) {
    const inbox = folders.value.find(f => String(f.name).toLowerCase() === 'inbox' || f.label === '收件箱')
    folder.value = (inbox || folders.value[0]).name
  }
}

function applyCache(name) {
  messages.value = cache[name] ? cache[name].slice() : []
}

async function loadMessages(name = folder.value, quiet = false) {
  const seq = ++loadSeq
  if (!quiet) error.value = ''
  try {
    const res = await api(`/api/admin/mail/messages?folder=${encodeURIComponent(name)}&limit=40`)
    cache[name] = res.items || []
    if (folder.value === name && (seq === loadSeq || !reading.value)) {
      messages.value = cache[name].slice()
    }
  } catch (e) {
    if (folder.value === name) error.value = e.message
  }
}

async function prefetchFolders() {
  const names = orderedFolders.value.map(f => f.name).filter(n => n !== folder.value && !cache[n])
  for (const name of names) {
    try {
      const res = await api(`/api/admin/mail/messages?folder=${encodeURIComponent(name)}&limit=40`)
      cache[name] = res.items || []
      if (folder.value === name) messages.value = cache[name].slice()
    } catch {
    }
  }
}

async function refresh() {
  reading.value = false
  composing.value = false
  current.value = null
  await loadMessages(folder.value)
}

async function openFolder(name) {
  folder.value = name
  current.value = null
  reading.value = false
  composing.value = false
  applyCache(name)
  await loadMessages(name, true)
}

async function openMessage(uid) {
  composing.value = false
  reading.value = true
  error.value = ''
  try {
    current.value = await api(`/api/admin/mail/messages/${uid}?folder=${encodeURIComponent(folder.value)}`)
    const row = messages.value.find(m => m.uid === uid)
    if (row) row.seen = true
    if (cache[folder.value]) {
      const cached = cache[folder.value].find(m => m.uid === uid)
      if (cached) cached.seen = true
    }
  } catch (e) {
    reading.value = false
    error.value = e.message
  }
}

function backToList() {
  reading.value = false
  composing.value = false
  current.value = null
  applyCache(folder.value)
}

function startCompose(prefill) {
  composing.value = true
  reading.value = false
  current.value = null
  draft.to = prefill?.to || ''
  draft.cc = prefill?.cc || ''
  draft.subject = prefill?.subject || ''
  draft.body = prefill?.body || ''
  draft.inReplyTo = prefill?.inReplyTo || ''
}

function reply() {
  if (!current.value) return
  const from = current.value.from || ''
  const email = (from.match(/<([^>]+)>/) || [])[1] || from
  startCompose({
    to: email,
    subject: current.value.subject?.startsWith('Re:') ? current.value.subject : `Re: ${current.value.subject || ''}`,
    body: `\n\n---- 原文 ----\n${current.value.text || ''}`,
    inReplyTo: current.value.messageId || ''
  })
}

async function send() {
  sending.value = true
  error.value = ''
  try {
    await api('/api/admin/mail/send', {
      method: 'POST',
      body: JSON.stringify(draft)
    })
    composing.value = false
    delete cache[folder.value]
    const sent = folders.value.find(f => String(f.label || '').includes('已发送') || String(f.name).toLowerCase().includes('sent'))
    if (sent) delete cache[sent.name]
    await loadMessages(folder.value, true)
  } catch (e) {
    error.value = e.message
  } finally {
    sending.value = false
  }
}

async function boot() {
  error.value = ''
  try {
    await loadFolders()
    applyCache(folder.value)
    await loadMessages(folder.value)
    prefetchFolders()
  } catch (e) {
    error.value = e.message
  }
}

onMounted(boot)
</script>
