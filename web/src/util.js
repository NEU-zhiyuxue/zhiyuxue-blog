import katex from 'katex'

export function formatTime(v) {
  if (!v) return ''
  const d = new Date(v)
  if (Number.isNaN(d.getTime())) return String(v)
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function treeOrder(list) {
  const items = list || []
  const byParent = new Map()
  for (const d of items) {
    const key = d.parentId || 0
    if (!byParent.has(key)) byParent.set(key, [])
    byParent.get(key).push(d)
  }
  const out = []
  const seen = new Set()
  function walk(parentId, depth) {
    const kids = byParent.get(parentId || 0) || []
    for (const d of kids) {
      if (seen.has(d.id)) continue
      seen.add(d.id)
      out.push({ ...d, depth })
      walk(d.id, depth + 1)
    }
  }
  walk(0, 0)
  for (const d of items) {
    if (!seen.has(d.id)) out.push({ ...d, depth: 0 })
  }
  return out
}

export function parentIdSet(list) {
  const s = new Set()
  for (const d of list || []) {
    if (d.parentId != null && d.parentId !== 0) s.add(String(d.parentId))
  }
  return s
}

export function filterCollapsed(ordered, collapsed) {
  if (!collapsed || !collapsed.size) return ordered
  const hidden = new Set()
  const out = []
  for (const d of ordered) {
    const pid = d.parentId
    if (pid != null && pid !== 0 && (collapsed.has(String(pid)) || hidden.has(String(pid)))) {
      hidden.add(String(d.id))
      continue
    }
    out.push(d)
  }
  return out
}

/** 大纲用：从标题节点抽出可读文本（避开 KaTeX MathML 重复注解） */
function headingOutlineText(el) {
  let out = ''
  const walk = (node) => {
    if (node.nodeType === Node.TEXT_NODE) {
      out += node.nodeValue || ''
      return
    }
    if (node.nodeType !== Node.ELEMENT_NODE) return
    if (isMathEl(node)) {
      const latex = node.getAttribute('data-latex') || ''
      const visual = node.querySelector('.katex-html')
      out += visual?.textContent || latexOutlineFallback(latex)
      return
    }
    if (node.classList.contains('katex-mathml')) return
    if (node.classList.contains('katex')) {
      out += node.querySelector('.katex-html')?.textContent || ''
      return
    }
    for (const child of node.childNodes) walk(child)
  }
  walk(el)
  return out.replace(/\s+/g, ' ').trim()
}

function isMathEl(node) {
  const type = node.getAttribute('data-type')
  return type === 'mathInline' || type === 'mathBlock'
    || node.classList.contains('math-inline')
    || node.classList.contains('math-block')
    || node.hasAttribute('data-latex')
}

function latexOutlineFallback(latex) {
  try {
    const html = katex.renderToString(latex, { throwOnError: false, displayMode: false })
    const box = document.createElement('span')
    box.innerHTML = html
    return (box.querySelector('.katex-html')?.textContent || latex).replace(/\s+/g, '')
  } catch {
    return latex
  }
}

/** 大纲用 HTML：标题内公式用 KaTeX 渲染，其它文本转义 */
function headingOutlineHtml(el) {
  let html = ''
  const walk = (node) => {
    if (node.nodeType === Node.TEXT_NODE) {
      html += escapeHtml(node.nodeValue || '')
      return
    }
    if (node.nodeType !== Node.ELEMENT_NODE) return
    if (isMathEl(node)) {
      const latex = node.getAttribute('data-latex') || ''
      try {
        html += katex.renderToString(latex, { throwOnError: false, displayMode: false })
      } catch {
        html += escapeHtml(latex)
      }
      return
    }
    if (node.classList.contains('katex-mathml')) return
    if (node.classList.contains('katex')) {
      const latex2 = node.closest('[data-latex]')?.getAttribute('data-latex')
      if (latex2) {
        try {
          html += katex.renderToString(latex2, { throwOnError: false, displayMode: false })
        } catch {
          html += escapeHtml(node.querySelector('.katex-html')?.textContent || latex2)
        }
      } else {
        html += escapeHtml(node.querySelector('.katex-html')?.textContent || '')
      }
      return
    }
    for (const child of node.childNodes) walk(child)
  }
  walk(el)
  return html.replace(/^(?:\s|&nbsp;)+|(?:\s|&nbsp;)+$/g, '')
}

export function escapeHtml(s) {
  return String(s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

export function buildOutline(html) {
  if (!html) return []
  const div = document.createElement('div')
  div.innerHTML = html
  const nodes = [...div.querySelectorAll('h1,h2,h3,h4,h5')]
  return nodes.map((el, i) => {
    const id = el.id || `h-${i}`
    el.id = id
    return {
      id,
      text: headingOutlineText(el),
      html: headingOutlineHtml(el),
      level: Number(el.tagName.substring(1))
    }
  })
}
