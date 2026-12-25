<template>
  <div class="doc-read">
    <div class="doc-main">
      <div class="doc-body">
        <p v-if="error" class="error">{{ error }}</p>
        <template v-else-if="doc">
          <h1 class="doc-title">{{ doc.title }}</h1>
          <div class="doc-meta-line">
            <span>发布于 {{ formatTime(doc.publishedAt || doc.updatedAt) }}</span>
            <span class="doc-meta-sep">·</span>
            <span>更新于 {{ formatTime(doc.updatedAt) }}</span>
          </div>
          <div class="prose" ref="proseEl"></div>
          <div class="comment-box">
            <h3 style="margin:0 0 12px;font-size:15px;font-weight:600">评论</h3>
            <div class="comment-item" v-for="c in comments" :key="c.id">
              <div style="font-weight:600;font-size:13px">{{ c.authorName }}</div>
              <div style="margin-top:4px;font-size:13px">{{ c.content }}</div>
              <div class="muted" style="font-size:12px;margin-top:4px">{{ formatTime(c.createdAt) }}</div>
            </div>
            <p v-if="!comments.length" class="muted">暂无评论</p>
            <form style="margin-top:16px;display:flex;flex-direction:column;gap:8px" @submit.prevent="submitComment">
              <input class="input" v-model="form.authorName" placeholder="昵称" required />
              <textarea class="input" v-model="form.content" placeholder="写下你的想法…" required />
              <div>
                <button class="btn" type="submit" :disabled="sending">提交评论</button>
                <span v-if="commentMsg" class="muted" style="margin-left:8px">{{ commentMsg }}</span>
              </div>
            </form>
          </div>
        </template>
        <p v-else class="muted">加载中…</p>
      </div>
    </div>
    <aside class="outline">
      <div class="outline-title">大纲</div>
      <a
        v-for="h in outline"
        :key="h.id"
        :class="['l' + h.level, { current: h.id === activeId }]"
        :title="h.text"
        :href="'#' + h.id"
        @click.prevent="jump(h.id)"
        v-html="h.html != null ? h.html : escapeHtml(h.text || '')"
      ></a>
      <div v-if="!outline.length" class="muted">无标题</div>
    </aside>
  </div>
</template>

<script setup>
import { inject, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import { buildOutline, escapeHtml, formatTime } from '../util'
import { paintCodeBlocks } from '../editor/highlight'
import { paintMath } from '../editor/math'

const route = useRoute()
const visitorDocTitle = inject('visitorDocTitle', null)
const visitorShareToken = inject('visitorShareToken', null)
const doc = ref(null)
const comments = ref([])
const outline = ref([])
const activeId = ref('')
const error = ref('')
const proseEl = ref(null)
const sending = ref(false)
const commentMsg = ref('')
const form = reactive({ authorName: '', content: '' })
let spy = null

function jump(id) {
  const el = document.getElementById(id)
  if (!el) return
  el.scrollIntoView({ block: 'start' })
  activeId.value = id
}

function bindSpy() {
  spy?.disconnect()
  const heads = proseEl.value?.querySelectorAll('h1, h2, h3, h4, h5')
  if (!heads?.length) return
  spy = new IntersectionObserver((entries) => {
    const hit = entries
      .filter(e => e.isIntersecting)
      .sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top)[0]
    if (hit) activeId.value = hit.target.id
  }, { rootMargin: '-12% 0px -70% 0px', threshold: [0, 1] })
  heads.forEach(h => spy.observe(h))
  activeId.value = heads[0].id
}

function applyHtml(html) {
  const d = document.createElement('div')
  d.innerHTML = html || ''
  ;[...d.querySelectorAll('h1,h2,h3,h4,h5')].forEach((el, i) => {
    if (!el.id) el.id = `h-${i}`
  })
  d.querySelectorAll('p').forEach(p => {
    if (!p.textContent && !p.querySelector('img,video,br,canvas,svg,[data-type],[data-latex]')) {
      p.innerHTML = '<br>'
    }
  })
  return d.innerHTML
}

function resetScroll() {
  const main = document.querySelector('.main')
  if (main) main.scrollTop = 0
  window.scrollTo(0, 0)
}

async function load() {
  error.value = ''
  doc.value = null
  outline.value = []
  comments.value = []
  resetScroll()
  try {
    const token = visitorShareToken?.value || route.params.token
    const res = token
      ? await api(`/api/public/share/${token}/${route.params.doc}`)
      : await api(`/api/public/kb/${route.params.kb}/${route.params.doc}`)
    doc.value = res.document
    if (visitorDocTitle) visitorDocTitle.value = doc.value?.title || ''
    await nextTick()
    if (proseEl.value && doc.value) {
      proseEl.value.innerHTML = applyHtml(doc.value.contentHtml)
      paintCodeBlocks(proseEl.value)
      paintMath(proseEl.value)
      outline.value = buildOutline(proseEl.value.innerHTML)
      bindSpy()
    }
    resetScroll()
    if (doc.value?.id) {
      const c = await api(`/api/public/documents/${doc.value.id}/comments`)
      comments.value = c.items || []
    }
  } catch (e) {
    error.value = e.message
  }
}

async function submitComment() {
  if (!doc.value?.id) return
  sending.value = true
  commentMsg.value = ''
  try {
    await api(`/api/public/documents/${doc.value.id}/comments`, {
      method: 'POST',
      body: JSON.stringify(form)
    })
    form.content = ''
    commentMsg.value = '已提交，待审核后显示'
  } catch (e) {
    commentMsg.value = e.message
  } finally {
    sending.value = false
  }
}

onMounted(load)
onBeforeUnmount(() => {
  spy?.disconnect()
  if (visitorDocTitle) visitorDocTitle.value = ''
})
watch(() => [route.params.kb, route.params.token, route.params.doc], load)
</script>
