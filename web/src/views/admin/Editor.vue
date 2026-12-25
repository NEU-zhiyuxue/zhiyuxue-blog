<template>
  <div class="editor-page">
    <div class="editor-tools" v-if="editor">
      <div class="insert-wrap" @click.stop>
        <button type="button" class="tool-plus" title="插入" @click="insertOpen = !insertOpen"><svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg></button>
        <div v-if="insertOpen" class="insert-pop">
          <button type="button" @click="runInsert(pickImage)">图片</button>
          <button type="button" @click="runInsert(pickVideo)">视频</button>
          <button type="button" @click="runInsert(insertTable)">表格</button>
          <button type="button" @click="runInsert(() => editor.chain().focus().setCodeBlock({ language: 'plaintext', title: '' }).run())">代码块</button>
          <button type="button" @click="runInsert(() => editor.chain().focus().toggleCode().run())">行内代码</button>
          <button type="button" @click="runInsert(pickFile)">本地文件</button>
          <button type="button" @click="runInsert(() => editor.chain().focus().toggleBulletList().run())">无序列表</button>
          <button type="button" @click="runInsert(() => editor.chain().focus().toggleOrderedList().run())">有序列表</button>
          <button type="button" @click="runInsert(() => insertMath(true))">公式</button>
          <button type="button" @click="runInsert(() => insertMath(false))">行内公式</button>
          <button type="button" @click="runInsert(() => editor.chain().focus().toggleBlockquote().run())">引用</button>
          <button type="button" @click="runInsert(() => editor.chain().focus().setHorizontalRule().run())">分割线</button>
          <button type="button" @click="runInsert(addLink)">链接</button>
        </div>
      </div>
      <button type="button" class="tool-btn" title="撤销" @click="editor.chain().focus().undo().run()"><svg viewBox="0 0 24 24"><path d="M9 14 4 9l5-5"/><path d="M4 9h10a6 6 0 1 1 0 12H9"/></svg></button>
      <button type="button" class="tool-btn" title="重做" @click="editor.chain().focus().redo().run()"><svg viewBox="0 0 24 24"><path d="m15 14 5-5-5-5"/><path d="M20 9H10a6 6 0 1 0 0 12h5"/></svg></button>
      <button type="button" class="tool-btn" title="清除格式" @click="editor.chain().focus().unsetAllMarks().clearNodes().run()"><svg viewBox="0 0 24 24"><path d="m4 7 8 8"/><path d="M14 7 6 15"/><path d="M16 19h5"/><path d="m15 5 5 5"/></svg></button>
      <span class="tool-sep"></span>
      <select class="tool-select" :value="blockValue" @change="setBlock($event.target.value)">
        <option value="p">正文</option>
        <option value="h1">标题1</option>
        <option value="h2">标题2</option>
        <option value="h3">标题3</option>
        <option value="h4">标题4</option>
        <option value="h5">标题5</option>
      </select>
      <span class="tool-sep"></span>
      <button type="button" class="tool-btn" title="加粗" :class="{ 'is-active': editor.isActive('bold') }" @click="editor.chain().focus().toggleBold().run()"><svg viewBox="0 0 24 24"><path d="M7 5h7a4 4 0 0 1 0 8H7z"/><path d="M7 13h8a4 4 0 0 1 0 8H7z"/></svg></button>
      <button type="button" class="tool-btn" title="斜体" :class="{ 'is-active': editor.isActive('italic') }" @click="editor.chain().focus().toggleItalic().run()"><svg viewBox="0 0 24 24"><path d="M15 5H9"/><path d="M19 19H9"/><path d="m14 5-4 14"/></svg></button>
      <button type="button" class="tool-btn" title="删除线" :class="{ 'is-active': editor.isActive('strike') }" @click="editor.chain().focus().toggleStrike().run()"><svg viewBox="0 0 24 24"><path d="M4 12h16"/><path d="M7 7.5A4 4 0 0 1 16.5 8"/><path d="M16.8 16.5A4 4 0 0 1 8 16"/></svg></button>
      <button type="button" class="tool-btn" title="下划线" :class="{ 'is-active': editor.isActive('underline') }" @click="editor.chain().focus().toggleUnderline().run()"><svg viewBox="0 0 24 24"><path d="M7 5v6a5 5 0 0 0 10 0V5"/><path d="M5 19h14"/></svg></button>
      <label class="tool-btn tool-color" title="文字颜色">
        <svg viewBox="0 0 24 24"><path d="M6 18 12 4l6 14"/><path d="M8.5 13h7"/><path d="M6 20h12" stroke="var(--accent)"/></svg>
        <input type="color" :value="textColor" @input="editor.chain().focus().setColor($event.target.value).run()" />
      </label>
      <label class="tool-btn tool-color" title="背景色">
        <svg viewBox="0 0 24 24"><path d="M4 16.5 14 6.5a2 2 0 0 1 3 3L7 19.5H4z"/><path d="M13 8.5 16 11.5"/><path d="M6 20h12" stroke="#f5c542"/></svg>
        <input type="color" value="#fff3bf" @input="editor.chain().focus().toggleHighlight({ color: $event.target.value }).run()" />
      </label>
      <span class="tool-sep"></span>
      <button type="button" class="tool-btn" title="左对齐" :class="{ 'is-active': editor.isActive({ textAlign: 'left' }) }" @click="editor.chain().focus().setTextAlign('left').run()"><svg viewBox="0 0 24 24"><path d="M4 6h16M4 12h10M4 18h14"/></svg></button>
      <button type="button" class="tool-btn" title="居中" :class="{ 'is-active': editor.isActive({ textAlign: 'center' }) }" @click="editor.chain().focus().setTextAlign('center').run()"><svg viewBox="0 0 24 24"><path d="M4 6h16M7 12h10M5 18h14"/></svg></button>
      <button type="button" class="tool-btn" title="右对齐" :class="{ 'is-active': editor.isActive({ textAlign: 'right' }) }" @click="editor.chain().focus().setTextAlign('right').run()"><svg viewBox="0 0 24 24"><path d="M4 6h16M10 12h10M6 18h14"/></svg></button>
      <button type="button" class="tool-btn" title="两端对齐" :class="{ 'is-active': editor.isActive({ textAlign: 'justify' }) }" @click="editor.chain().focus().setTextAlign('justify').run()"><svg viewBox="0 0 24 24"><path d="M4 6h16M4 12h16M4 18h16"/></svg></button>
      <span class="tool-sep"></span>
      <button type="button" class="tool-btn" title="无序列表" :class="{ 'is-active': editor.isActive('bulletList') }" @click="editor.chain().focus().toggleBulletList().run()"><svg viewBox="0 0 24 24"><path d="M9 6h11M9 12h11M9 18h11"/><circle cx="4.5" cy="6" r="1" fill="currentColor" stroke="none"/><circle cx="4.5" cy="12" r="1" fill="currentColor" stroke="none"/><circle cx="4.5" cy="18" r="1" fill="currentColor" stroke="none"/></svg></button>
      <button type="button" class="tool-btn" title="有序列表" :class="{ 'is-active': editor.isActive('orderedList') }" @click="editor.chain().focus().toggleOrderedList().run()"><svg viewBox="0 0 24 24"><path d="M10 6h10M10 12h10M10 18h10"/><path d="M4 5h2v3H4zM4 11h2.2L4 14.2V15h3M4 17.5c.6-.8 2.2-.6 2.2.5 0 1.2-2.2.8-2.2 2h2.4"/></svg></button>
      <button type="button" class="tool-btn" title="公式" @click="insertMath(true)"><svg viewBox="0 0 24 24"><path d="M7 5h11M7 5c2 4 3 6 5 7-2 1-3 3-5 7h11"/></svg></button>
      <button type="button" class="tool-btn" title="行内公式" @click="insertMath(false)"><svg viewBox="0 0 24 24"><path d="M4 12h3M17 12h3M9 7l2.2 10L14 7"/></svg></button>
      <button type="button" class="tool-btn" title="行内代码" :class="{ 'is-active': editor.isActive('code') }" @click="editor.chain().focus().toggleCode().run()"><svg viewBox="0 0 24 24"><path d="m8 8-4 4 4 4M16 8l4 4-4 4"/></svg></button>
      <button type="button" class="tool-btn" title="待办" :class="{ 'is-active': editor.isActive('taskList') }" @click="editor.chain().focus().toggleTaskList().run()"><svg viewBox="0 0 24 24"><path d="M9 6h11M9 12h11M9 18h11"/><path d="m3 6 1.2 1.2L6.5 5"/><rect x="3" y="11" width="3.2" height="3.2" rx=".4"/><rect x="3" y="16.4" width="3.2" height="3.2" rx=".4"/></svg></button>
      <button type="button" class="tool-btn" title="减少缩进" @click="editor.chain().focus().liftListItem('listItem').run()"><svg viewBox="0 0 24 24"><path d="M4 6h16M10 12h10M10 18h10"/><path d="m7 11-3 3 3 3"/></svg></button>
      <button type="button" class="tool-btn" title="增加缩进" @click="editor.chain().focus().sinkListItem('listItem').run()"><svg viewBox="0 0 24 24"><path d="M4 6h16M10 12h10M10 18h10"/><path d="m4 11 3 3-3 3"/></svg></button>
      <span class="tool-sep"></span>
      <button type="button" class="tool-btn" title="链接" @click="addLink"><svg viewBox="0 0 24 24"><path d="M10 13a5 5 0 0 0 7.5.5l2-2a5 5 0 0 0-7-7l-1.2 1.2"/><path d="M14 11a5 5 0 0 0-7.5-.5l-2 2a5 5 0 0 0 7 7l1.2-1.2"/></svg></button>
      <button type="button" class="tool-btn" title="引用" :class="{ 'is-active': editor.isActive('blockquote') }" @click="editor.chain().focus().toggleBlockquote().run()"><svg viewBox="0 0 24 24"><path d="M8 8H5.5A2.5 2.5 0 0 0 3 10.5V13h5V8zM18 8h-2.5A2.5 2.5 0 0 0 13 10.5V13h5V8z"/><path d="M8 13v2a3 3 0 0 1-3 3M18 13v2a3 3 0 0 1-3 3"/></svg></button>
      <button type="button" class="tool-btn" title="分割线" @click="editor.chain().focus().setHorizontalRule().run()"><svg viewBox="0 0 24 24"><path d="M4 12h16"/></svg></button>
      <input ref="fileInput" type="file" accept="image/*" hidden @change="onImage" />
      <input ref="videoInput" type="file" accept="video/*" hidden @change="onVideo" />
      <input ref="localFileInput" type="file" hidden @change="onLocalFile" />
    </div>
    <div class="editor-canvas doc-sheet">
      <input class="title-input" v-model="title" />
      <editor-content v-if="editor" :editor="editor" class="prose tiptap" />
      <p v-if="error" class="error">{{ error }}</p>
    </div>
    <div v-if="linkPop" class="link-pop" :style="{ top: linkPop.top + 'px', left: linkPop.left + 'px' }" @mousedown.prevent>
      <a class="link-pop-url" :href="linkPop.href" target="_blank" rel="noopener">{{ linkPop.href }}</a>
      <button type="button" :class="{ on: linkPop.mode === 'link' }" @click="setLinkMode('link')">链接</button>
      <button type="button" :class="{ on: linkPop.mode === 'title' }" @click="setLinkMode('title')">标题</button>
      <button type="button" :class="{ on: linkPop.mode === 'card' }" @click="setLinkMode('card')">卡片</button>
      <button type="button" :class="{ on: linkPop.mode === 'embed' }" @click="setLinkMode('embed')">嵌入</button>
    </div>
  </div>
</template>

<script setup>
import { computed, inject, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Editor, EditorContent } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import Underline from '@tiptap/extension-underline'
import Link from '@tiptap/extension-link'
import { DocImage } from '../../editor/image'
import { AfterBlock } from '../../editor/afterBlock'
import TextAlign from '@tiptap/extension-text-align'
import { TextStyle } from '@tiptap/extension-text-style'
import { Color } from '@tiptap/extension-color'
import Highlight from '@tiptap/extension-highlight'
import TaskList from '@tiptap/extension-task-list'
import TaskItem from '@tiptap/extension-task-item'
import Table from '@tiptap/extension-table'
import TableRow from '@tiptap/extension-table-row'
import TableHeader from '@tiptap/extension-table-header'
import TableCell from '@tiptap/extension-table-cell'
import Subscript from '@tiptap/extension-subscript'
import Superscript from '@tiptap/extension-superscript'
import { api, getToken } from '../../api'
import { buildOutline } from '../../util'
import { YuqueCodeBlock } from '../../editor/codeBlock'
import { MathBlock, MathInline, hasLatexDelimiters, clipboardToTiptapContent } from '../../editor/math'
import { FileBlock } from '../../editor/fileBlock'
import { DocVideo } from '../../editor/video'
import { RichLink } from '../../editor/richLink'
import { promptDialog } from '../../dialog'

const docChrome = inject('docChrome', null)

const DocLink = Link.extend({
  parseHTML() {
    return [{ tag: 'a[href]:not([data-file-block])' }]
  },
  addAttributes() {
    return {
      ...this.parent?.(),
      mode: {
        default: 'link',
        parseHTML: element => element.getAttribute('data-mode') || 'link',
        renderHTML: attributes => (!attributes.mode || attributes.mode === 'link') ? {} : { 'data-mode': attributes.mode }
      }
    }
  }
})

const route = useRoute()
const router = useRouter()
const adminDocTitle = inject('adminDocTitle', null)
const adminOutline = inject('adminOutline', null)
const reloadKbTree = inject('reloadKbTree', null)
const adminToast = inject('adminToast', null)
const doc = ref({})
const title = ref('')
const editor = ref(null)
const saving = ref(false)
const error = ref('')
const fileInput = ref(null)
const videoInput = ref(null)
const localFileInput = ref(null)
const insertOpen = ref(false)
const tick = ref(0)
let timer = null
let publishTimer = null

const blockValue = computed(() => {
  tick.value
  const ed = editor.value
  if (!ed) return 'p'
  if (ed.isActive('heading', { level: 1 })) return 'h1'
  if (ed.isActive('heading', { level: 2 })) return 'h2'
  if (ed.isActive('heading', { level: 3 })) return 'h3'
  if (ed.isActive('heading', { level: 4 })) return 'h4'
  if (ed.isActive('heading', { level: 5 })) return 'h5'
  return 'p'
})

const linkPop = computed(() => {
  tick.value
  const ed = editor.value
  if (!ed) return null
  let mode = 'link'
  let href = ''
  if (ed.isActive('richLink')) {
    const a = ed.getAttributes('richLink')
    mode = a.mode || 'title'
    href = a.href || ''
  } else if (ed.isActive('link')) {
    const a = ed.getAttributes('link')
    mode = a.mode || 'link'
    href = a.href || ''
  } else {
    return null
  }
  const coords = ed.view.coordsAtPos(ed.state.selection.from)
  return { mode, href, top: coords.bottom + 6, left: coords.left }
})

const textColor = computed(() => {
  tick.value
  return editor.value?.getAttributes('textStyle')?.color || '#1a2332'
})

function scrollKey() {
  return `tech_blog_doc_scroll_${route.params.id}`
}

function saveScroll() {
  const main = document.querySelector('.kb-work-main')
  if (!main) return
  sessionStorage.setItem(scrollKey(), String(main.scrollTop))
}

function restoreScroll() {
  const main = document.querySelector('.kb-work-main')
  if (!main) return
  const raw = sessionStorage.getItem(scrollKey())
  if (raw == null) {
    main.scrollTop = 0
    return
  }
  const y = Number(raw)
  if (!Number.isFinite(y)) {
    main.scrollTop = 0
    return
  }
  requestAnimationFrame(() => { main.scrollTop = y })
}

async function load() {
  const res = await api(`/api/admin/documents/${route.params.id}`)
  doc.value = res
  title.value = res.title || ''
  editor.value = new Editor({
    extensions: [
      StarterKit.configure({ codeBlock: false, heading: { levels: [1, 2, 3, 4, 5] } }),
      YuqueCodeBlock,
      MathBlock,
      MathInline,
      FileBlock,
      DocVideo,
      RichLink,
      Underline,
      Subscript,
      Superscript,
      DocLink.configure({ openOnClick: false }),
      DocImage,
      AfterBlock,
      TextAlign.configure({ types: ['heading', 'paragraph'] }),
      TextStyle,
      Color,
      Highlight.configure({ multicolor: true }),
      TaskList,
      TaskItem.configure({ nested: true }),
      Table.configure({ resizable: false }),
      TableRow,
      TableHeader,
      TableCell
    ],
    content: res.contentHtml || '',
    editorProps: {
      handleKeyDown(_view, event) {
        if (!(event.ctrlKey || event.metaKey) || event.altKey) return false
        if (event.code !== 'KeyM') return false
        event.preventDefault()
        insertMath(!!event.shiftKey)
        return true
      },
      handlePaste(_view, event) {
        const files = [...(event.clipboardData?.files || [])]
        if (files.length) {
          event.preventDefault()
          for (const file of files) pasteUpload(file)
          return true
        }
        const plain = event.clipboardData?.getData('text/plain') || ''
        if (plain && hasLatexDelimiters(plain)) {
          event.preventDefault()
          const html = event.clipboardData?.getData('text/html') || ''
          const from = editor.value.state.selection.from
          editor.value.chain().focus().insertContent(clipboardToTiptapContent(plain, html)).run()
          pruneEmptyParagraphsInRange(from, editor.value.state.selection.from)
          return true
        }
        return false
      }
    },
    onUpdate() {
      scheduleAutosave()
      syncOutline()
    },
    onSelectionUpdate() { tick.value++ }
  })
  syncOutline()
  clearInterval(publishTimer)
  publishTimer = setInterval(() => save('published', true), 60000)
  restoreScroll()
}

function syncOutline() {
  if (!adminOutline || !editor.value) return
  adminOutline.value = buildOutline(editor.value.getHTML())
}

function setBlock(value) {
  const chain = editor.value.chain().focus()
  if (value === 'p') chain.setParagraph().run()
  else chain.toggleHeading({ level: Number(value.slice(1)) }).run()
}

function scheduleAutosave() {
  clearTimeout(timer)
  timer = setTimeout(() => save(null), 2500)
}

async function save(status, stay) {
  if (!editor.value) return
  saving.value = true
  if (docChrome) docChrome.saving = true
  error.value = ''
  try {
    const body = {
      title: title.value,
      contentHtml: editor.value.getHTML()
    }
    if (status) body.status = status
    const res = await api(`/api/admin/documents/${route.params.id}`, {
      method: 'PUT',
      body: JSON.stringify(body)
    })
    doc.value = res.item
    syncOutline()
    if (reloadKbTree) reloadKbTree()
    if (status === 'published') {
      showToast('已发布')
      if (!stay) {
        saveScroll()
        router.push(`/admin/knowledge-bases/${route.params.kbId}/documents/${route.params.id}`)
      }
    }
  } catch (e) {
    error.value = e.message
  } finally {
    saving.value = false
    if (docChrome) docChrome.saving = false
  }
}

function bindChrome() {
  if (!docChrome) return
  docChrome.saving = saving.value
  docChrome.saveDraft = () => save('draft')
  docChrome.publish = () => save('published')
}

async function insertMath(display) {
  const latex = await promptDialog(display ? '公式' : '行内公式', '', { latin: true })
  if (latex == null) return
  const type = display ? 'mathBlock' : 'mathInline'
  editor.value.chain().focus().insertContent({ type, attrs: { latex } }).run()
}

/** 删掉粘贴范围内的空段落（含仅有硬换行），避免上下多出空行 */
function pruneEmptyParagraphsInRange(from, to) {
  const ed = editor.value
  if (!ed) return
  const start = Math.min(from, to)
  const end = Math.max(from, to)
  const removals = []
  ed.state.doc.nodesBetween(start, end, (node, pos) => {
    if (node.type.name !== 'paragraph') return
    let empty = true
    node.forEach(child => {
      if (child.type.name === 'hardBreak') return
      if (child.isText && !String(child.text || '').replace(/\u00a0/g, ' ').trim()) return
      empty = false
    })
    if (empty) removals.push({ pos, size: node.nodeSize })
  })
  if (!removals.length) return
  let { tr } = ed.state
  for (let i = removals.length - 1; i >= 0; i--) {
    const { pos, size } = removals[i]
    tr = tr.delete(pos, pos + size)
  }
  ed.view.dispatch(tr)
}

function insertTable() {
  editor.value.chain().focus().insertTable({ rows: 3, cols: 3, withHeaderRow: true }).run()
}

function runInsert(fn) {
  insertOpen.value = false
  fn()
}

async function addLink() {
  const url = await promptDialog('链接')
  if (!url || !url.trim()) return
  editor.value.chain().focus().extendMarkRange('link').setLink({ href: url }).run()
}

function pickImage() {
  fileInput.value?.click()
}

function pickVideo() {
  videoInput.value?.click()
}

function pickFile() {
  localFileInput.value?.click()
}

function setLinkMode(mode) {
  const ed = editor.value
  if (ed.isActive('richLink')) {
    if (mode === 'link') {
      ed.chain().focus().command(({ tr, state }) => {
        const sel = state.selection
        if (!sel.node || sel.node.type.name !== 'richLink') return false
        const { href, label } = sel.node.attrs
        const link = state.schema.text(label || href, [state.schema.marks.link.create({ href, mode: 'link' })])
        tr.replaceSelectionWith(link, false)
        return true
      }).run()
    } else {
      ed.chain().focus().updateAttributes('richLink', { mode }).run()
    }
    tick.value++
    return
  }
  if (!ed.isActive('link')) return
  if (mode === 'link') {
    ed.chain().focus().extendMarkRange('link').updateAttributes('link', { mode: 'link' }).run()
    tick.value++
    return
  }
  const href = ed.getAttributes('link').href
  ed.chain().focus().extendMarkRange('link').command(({ tr, state }) => {
    const { from, to } = state.selection
    const text = state.doc.textBetween(from, to, '')
    tr.replaceWith(from, to, state.schema.nodes.richLink.create({ href, label: text || href, mode }))
    return true
  }).run()
  tick.value++
}

function showToast(text) {
  if (adminToast) adminToast(text)
}

function insertUploaded(item, file) {
  const type = item.contentType || file?.type || ''
  if (type.startsWith('image/')) {
    editor.value.chain().focus().setImage({ src: item.url }).run()
    return
  }
  if (type.startsWith('video/')) {
    editor.value.chain().focus().insertContent({ type: 'video', attrs: { src: item.url, align: 'center' } }).run()
    return
  }
  editor.value.chain().focus().insertContent({
    type: 'fileBlock',
    attrs: { href: item.url, filename: item.filename || file?.name || '文件', size: item.sizeBytes || file?.size || 0, mode: 'title' }
  }).run()
}

async function onLocalFile(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  const item = await upload(file)
  if (item) insertUploaded(item, file)
}

async function pasteUpload(file) {
  const item = await upload(file)
  if (item) insertUploaded(item, file)
}

async function upload(file) {
  const fd = new FormData()
  fd.append('file', file)
  const res = await fetch('/api/admin/upload', {
    method: 'POST',
    headers: { Authorization: `Bearer ${getToken()}` },
    body: fd
  })
  const data = await res.json()
  if (!res.ok) {
    error.value = data.message || '上传失败'
    return null
  }
  return data.item
}

async function onVideo(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  const item = await upload(file)
  if (!item) return
  editor.value.chain().focus().insertContent({ type: 'video', attrs: { src: item.url, align: 'center' } }).run()
}

async function onImage(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  const item = await upload(file)
  if (!item) return
  editor.value.chain().focus().setImage({ src: item.url }).run()
}

watch(title, (v) => {
  if (adminDocTitle && adminDocTitle.value !== v) adminDocTitle.value = v || '编辑'
}, { immediate: true })
watch(() => adminDocTitle && adminDocTitle.value, (v) => {
  if (v && v !== '编辑' && v !== title.value) title.value = v
})

function closeInsert() {
  insertOpen.value = false
}

onMounted(() => {
  bindChrome()
  load()
  window.addEventListener('click', closeInsert)
})
watch(() => route.params.id, () => {
  clearTimeout(timer)
  clearInterval(publishTimer)
  editor.value?.destroy()
  editor.value = null
  load()
})
onBeforeUnmount(() => {
  saveScroll()
  clearTimeout(timer)
  clearInterval(publishTimer)
  editor.value?.destroy()
  if (adminDocTitle) adminDocTitle.value = ''
  if (adminOutline) adminOutline.value = []
  if (docChrome) {
    docChrome.saving = false
    docChrome.saveDraft = () => {}
    docChrome.publish = () => {}
  }
  window.removeEventListener('click', closeInsert)
})
</script>
