import { Node, mergeAttributes } from '@tiptap/core'
import { VueNodeViewRenderer } from '@tiptap/vue-3'
import katex from 'katex'
import MathView from './MathView.vue'
import { normalizeLatinInput } from '../dialog'

function mathNode(name, tag, display) {
  return Node.create({
    name,
    group: display ? 'block' : 'inline',
    inline: !display,
    atom: true,
    draggable: display,
    addAttributes() {
      return {
        latex: {
          default: '',
          parseHTML: element => element.getAttribute('data-latex') || '',
          renderHTML: attributes => ({ 'data-latex': attributes.latex || '' })
        }
      }
    },
    parseHTML() {
      return [{ tag: `${tag}[data-type="${name}"]` }]
    },
    renderHTML({ HTMLAttributes }) {
      return [tag, mergeAttributes(HTMLAttributes, { 'data-type': name, class: display ? 'math-block' : 'math-inline' })]
    },
    renderText({ node }) {
      const latex = node.attrs.latex || ''
      return display ? `$$${latex}$$` : `$${latex}$`
    },
    addNodeView() {
      return VueNodeViewRenderer(MathView)
    }
  })
}

export const MathBlock = mathNode('mathBlock', 'div', true)
export const MathInline = mathNode('mathInline', 'span', false)

export function paintMath(root) {
  if (!root) return
  root.querySelectorAll('[data-latex]').forEach(el => {
    const display = el.getAttribute('data-type') === 'mathBlock'
    el.innerHTML = katex.renderToString(el.getAttribute('data-latex') || '', { throwOnError: false, displayMode: display })
  })
}

/** 外部纯文本是否含常见 LaTeX 定界符 */
export function hasLatexDelimiters(text) {
  if (!text) return false
  return /\$\$[\s\S]+?\$\$|\\\[[\s\S]+?\\\]|\\\([\s\S]+?\\\)|(?<![\\$\d])\$(?![\s$])(?:\\\$|[^$\n])+?(?<![\\\s])\$(?!\d)/.test(text)
}

/** 剪贴板 HTML 是否带可保留的块结构（标题等） */
export function htmlHasBlockStructure(html) {
  if (!html) return false
  return /<(h[1-6]|p|li|ul|ol|blockquote|table|tr|div|section)[\s>]/i.test(html)
}

function cleanLatex(raw) {
  return normalizeLatinInput(String(raw || '').trim())
}

/**
 * 粘贴入口：优先保留 HTML 标题结构，同时把定界符公式转成 math 节点；
 * 无结构时走纯文本（含 Markdown / 1. / 1.1 大纲标题）。
 */
export function clipboardToTiptapContent(plain, html = '') {
  if (html && htmlHasBlockStructure(html)) {
    const rewritten = rewriteHtmlLatex(html)
    if (rewritten) return rewritten
  }
  return latexTextToTiptapContent(plain || '')
}

function isVisuallyEmpty(el) {
  if (!el || el.nodeType !== 1) return true
  if (el.getAttribute('data-type') || el.getAttribute('data-latex')) return false
  if (el.querySelector('img, video, table, canvas, svg, [data-type], [data-latex]')) return false
  const text = (el.textContent || '').replace(/\u00a0/g, ' ').replace(/\s+/g, ' ').trim()
  return !text
}

function stripEmptyBlocks(root) {
  // 多轮清理：拆公式后可能留下空包裹
  for (let pass = 0; pass < 3; pass++) {
    let removed = 0
    ;[...root.querySelectorAll('p, h1, h2, h3, h4, h5, h6, div')].forEach(el => {
      if (el.getAttribute('data-type') || el.getAttribute('data-latex')) return
      if (el.closest('pre, code, table, li')) return
      if (!isVisuallyEmpty(el)) return
      el.remove()
      removed += 1
    })
    if (!removed) break
  }
}

/** 在 HTML 中把 $...$ 等替换为 data-latex 节点，保留 h1–h5 等标签 */
export function rewriteHtmlLatex(html) {
  if (!html || typeof DOMParser === 'undefined') return ''
  const doc = new DOMParser().parseFromString(html, 'text/html')
  const root = doc.body
  if (!root) return ''

  // Word/网页剪贴板常见空段，先清一轮
  stripEmptyBlocks(root)

  const walker = doc.createTreeWalker(root, NodeFilter.SHOW_TEXT)
  const textNodes = []
  while (walker.nextNode()) textNodes.push(walker.currentNode)

  for (const textNode of textNodes) {
    const parent = textNode.parentElement
    if (!parent || parent.closest('pre, code, script, style, [data-latex]')) continue
    const value = textNode.nodeValue || ''
    if (!hasLatexDelimiters(value)) continue

    const frag = doc.createDocumentFragment()
    for (const tok of tokenizeLatexText(value)) {
      if (tok.kind === 'text') {
        if (tok.text) frag.appendChild(doc.createTextNode(tok.text))
      } else if (tok.kind === 'inline') {
        const span = doc.createElement('span')
        span.setAttribute('data-type', 'mathInline')
        span.setAttribute('data-latex', cleanLatex(tok.latex))
        span.className = 'math-inline'
        frag.appendChild(span)
      } else {
        const div = doc.createElement('div')
        div.setAttribute('data-type', 'mathBlock')
        div.setAttribute('data-latex', cleanLatex(tok.latex))
        div.className = 'math-block'
        frag.appendChild(div)
      }
    }
    parent.replaceChild(frag, textNode)
  }

  // 块公式不能留在 <p>/<h*> 内，拆到旁边；空的 before/after 不插入
  root.querySelectorAll('div[data-type="mathBlock"]').forEach(div => {
    const host = div.closest('p, h1, h2, h3, h4, h5, h6, li')
    if (!host || !host.parentNode) return
    const parent = host.parentNode
    const before = host.cloneNode(false)
    const after = host.cloneNode(false)
    let mode = 'before'
    for (const child of [...host.childNodes]) {
      if (child === div) {
        mode = 'after'
        continue
      }
      ;(mode === 'before' ? before : after).appendChild(child)
    }
    const insert = (node) => {
      if (!isVisuallyEmpty(node)) parent.insertBefore(node, host)
    }
    insert(before)
    parent.insertBefore(div, host)
    insert(after)
    parent.removeChild(host)
  })

  stripEmptyBlocks(root)
  return root.innerHTML
}

/**
 * 将含 $...$ / $$...$$ / \\(...\\) / \\[...\\] 的纯文本转为 TipTap JSON。
 * 识别 Markdown # 标题，以及 1. / 1.1 / 1.1.1 大纲标题。
 */
export function latexTextToTiptapContent(text) {
  // 压缩连续空行，避免粘贴出一串空段落
  const src = String(text || '').replace(/\r\n?/g, '\n').replace(/\n{3,}/g, '\n\n')
  const outlineMode = looksLikeNumberedOutline(src)
  const tokens = tokenizeLatexText(src)
  const blocks = []
  let inline = []

  const flushInline = () => {
    if (!inline.length) return
    const onlyBreaks = inline.every(n => n.type === 'text' && !String(n.text || '').trim())
    if (onlyBreaks) {
      inline = []
      return
    }
    const packed = compactInline(inline)
    if (!packed) {
      inline = []
      return
    }
    const heading = classifyHeadingLine(packed, outlineMode)
    if (heading) {
      blocks.push({
        type: 'heading',
        attrs: { level: heading.level },
        content: heading.content
      })
    } else {
      blocks.push({ type: 'paragraph', content: packed })
    }
    inline = []
  }

  for (const tok of tokens) {
    if (tok.kind === 'block') {
      flushInline()
      blocks.push({ type: 'mathBlock', attrs: { latex: cleanLatex(tok.latex) } })
      continue
    }
    if (tok.kind === 'inline') {
      inline.push({ type: 'mathInline', attrs: { latex: cleanLatex(tok.latex) } })
      continue
    }
    const parts = tok.text.split('\n')
    for (let i = 0; i < parts.length; i++) {
      if (i > 0) flushInline()
      const piece = parts[i].replace(/\u00a0/g, ' ')
      if (piece.trim()) inline.push({ type: 'text', text: piece })
    }
  }
  flushInline()
  return blocks.length ? blocks : [{ type: 'paragraph' }]
}

function compactInline(nodes) {
  const out = []
  for (const n of nodes) {
    if (n.type === 'text' && n.text === '') continue
    const last = out[out.length - 1]
    if (n.type === 'text' && last?.type === 'text') last.text += n.text
    else out.push({ ...n })
  }
  return out.length ? out : undefined
}

function looksLikeNumberedOutline(text) {
  const hasTop = /^\d+\.\s+\S/m.test(text)
  const hasSub = /^\d+\.\d+/m.test(text)
  return hasTop && hasSub
}

/** 从一行 inline 节点识别标题；正文保留原编号，仅 Markdown # 前缀去掉 */
function classifyHeadingLine(inlineNodes, outlineMode) {
  if (!inlineNodes?.length) return null
  const first = inlineNodes[0]
  if (first.type !== 'text') return null
  const text = first.text || ''

  const md = /^(#{1,5})\s+([\s\S]+)$/.exec(text)
  if (md) {
    const content = [{ type: 'text', text: md[2] }, ...inlineNodes.slice(1)]
    return { level: md[1].length, content: compactInline(content) }
  }

  if (outlineMode) {
    const multi = /^(\d+(?:\.\d+)+)\.?\s+\S/.exec(text)
    if (multi) {
      const level = Math.min(5, multi[1].split('.').length)
      return { level, content: inlineNodes }
    }
    const single = /^\d+\.\s+\S/.exec(text)
    if (single) return { level: 1, content: inlineNodes }
  }

  return null
}

function tokenizeLatexText(text) {
  const tokens = []
  let i = 0
  let buf = ''
  const pushText = () => {
    if (!buf) return
    tokens.push({ kind: 'text', text: buf })
    buf = ''
  }

  while (i < text.length) {
    // $$ ... $$
    if (text.startsWith('$$', i)) {
      const end = text.indexOf('$$', i + 2)
      if (end !== -1) {
        pushText()
        tokens.push({ kind: 'block', latex: text.slice(i + 2, end) })
        i = end + 2
        continue
      }
    }
    // \[ ... \]
    if (text.startsWith('\\[', i)) {
      const end = text.indexOf('\\]', i + 2)
      if (end !== -1) {
        pushText()
        tokens.push({ kind: 'block', latex: text.slice(i + 2, end) })
        i = end + 2
        continue
      }
    }
    // \( ... \)
    if (text.startsWith('\\(', i)) {
      const end = text.indexOf('\\)', i + 2)
      if (end !== -1) {
        pushText()
        tokens.push({ kind: 'inline', latex: text.slice(i + 2, end) })
        i = end + 2
        continue
      }
    }
    // $ ... $（避开 \$、金额 $12）
    if (text[i] === '$' && text[i + 1] !== '$') {
      const prev = i > 0 ? text[i - 1] : ''
      const next = text[i + 1] || ''
      const escaped = prev === '\\'
      const badOpen = escaped || /\s/.test(next) || next === '$' || /\d/.test(prev)
      if (!badOpen) {
        let j = i + 1
        let latex = ''
        let ok = false
        while (j < text.length) {
          if (text[j] === '\n') break
          if (text[j] === '\\' && text[j + 1] === '$') {
            latex += '\\$'
            j += 2
            continue
          }
          if (text[j] === '$') {
            const before = latex.slice(-1)
            const after = text[j + 1] || ''
            if (!/\s/.test(before) && latex.length > 0 && !/\d/.test(after)) {
              ok = true
              j += 1
              break
            }
            break
          }
          latex += text[j]
          j += 1
        }
        if (ok) {
          pushText()
          tokens.push({ kind: 'inline', latex })
          i = j
          continue
        }
      }
    }
    buf += text[i]
    i += 1
  }
  pushText()
  return tokens
}
