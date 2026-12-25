import { reactive } from 'vue'

export const dialogState = reactive({
  open: false,
  mode: 'confirm',
  title: '',
  value: '',
  latin: false,
  resolve: null
})

/** 中文/全角标点 → ASCII，供 LaTeX 等拉丁输入场景使用（网页无法强制切换微信输入法） */
const LATIN_PUNCT_MAP = {
  '，': ',', '。': '.', '：': ':', '；': ';', '？': '?', '！': '!',
  '（': '(', '）': ')', '【': '[', '】': ']', '［': '[', '］': ']',
  '「': '"', '」': '"', '『': '"', '』': '"',
  '\u201c': '"', '\u201d': '"', '\u2018': "'", '\u2019': "'",
  '、': ',', '～': '~', '＝': '=', '＋': '+', '－': '-', '—': '-', '–': '-',
  '＊': '*', '／': '/', '％': '%', '＾': '^', '＿': '_', '＄': '$',
  '＃': '#', '＠': '@', '＆': '&', '｜': '|', '＜': '<', '＞': '>',
  '《': '<', '》': '>', '·': '.', '…': '...',
  '｛': '{', '｝': '}', '＼': '\\', '｀': '`'
}

export function normalizeLatinInput(text) {
  if (!text) return text
  let out = ''
  for (const ch of text) {
    if (LATIN_PUNCT_MAP[ch]) {
      out += LATIN_PUNCT_MAP[ch]
      continue
    }
    const code = ch.codePointAt(0)
    // 全角数字 ０-９、全角字母 Ａ-Ｚ／ａ-ｚ
    if (code >= 0xff10 && code <= 0xff19) {
      out += String.fromCharCode(code - 0xff10 + 0x30)
    } else if (code >= 0xff21 && code <= 0xff3a) {
      out += String.fromCharCode(code - 0xff21 + 0x41)
    } else if (code >= 0xff41 && code <= 0xff5a) {
      out += String.fromCharCode(code - 0xff41 + 0x61)
    } else {
      out += ch
    }
  }
  return out
}

function open(state) {
  if (dialogState.resolve) dialogState.resolve(dialogState.mode === 'confirm' ? false : null)
  dialogState.mode = state.mode
  dialogState.title = state.title
  dialogState.value = state.value || ''
  dialogState.latin = !!state.latin
  dialogState.open = true
  return new Promise(resolve => {
    dialogState.resolve = resolve
  })
}

export function confirmDialog(title) {
  return open({ mode: 'confirm', title })
}

export function promptDialog(title, value = '', options = {}) {
  return open({ mode: 'prompt', title, value, latin: !!options.latin })
}

export function closeDialog(result) {
  const resolve = dialogState.resolve
  dialogState.open = false
  dialogState.latin = false
  dialogState.resolve = null
  if (resolve) resolve(result)
}
