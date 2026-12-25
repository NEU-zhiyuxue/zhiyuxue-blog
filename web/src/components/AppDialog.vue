<template>
  <div v-if="dialogState.open" class="modal-mask" @keydown.esc="cancel">
    <div class="modal" role="dialog">
      <div class="modal-hd">{{ dialogState.title }}</div>
      <div v-if="dialogState.mode === 'prompt'" class="modal-bd">
        <input
          ref="inputEl"
          class="input"
          :class="{ 'input-latin': dialogState.latin }"
          v-model="dialogState.value"
          :lang="dialogState.latin ? 'en' : undefined"
          :spellcheck="!dialogState.latin"
          :inputmode="dialogState.latin ? 'text' : undefined"
          autocomplete="off"
          @compositionstart="composing = true"
          @compositionend="onCompositionEnd"
          @input="onLatinInput"
          @keydown.enter="ok"
        />
      </div>
      <div class="modal-ft">
        <button class="btn ghost" type="button" @click="cancel">取消</button>
        <button class="btn" type="button" @click="ok">确定</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import { closeDialog, dialogState, normalizeLatinInput } from '../dialog'

const inputEl = ref(null)
const composing = ref(false)

watch(() => dialogState.open, async (open) => {
  if (!open || dialogState.mode !== 'prompt') return
  composing.value = false
  await nextTick()
  const el = inputEl.value
  if (!el) return
  if (dialogState.latin) {
    el.setAttribute('lang', 'en')
    el.style.imeMode = 'disabled'
    dialogState.value = normalizeLatinInput(dialogState.value)
  } else {
    el.removeAttribute('lang')
    el.style.imeMode = ''
  }
  el.focus()
  el.select()
})

function applyLatinNormalize(preserveCaret = false) {
  if (!dialogState.latin) return
  const el = inputEl.value
  const before = dialogState.value || ''
  const after = normalizeLatinInput(before)
  if (after === before) return
  if (preserveCaret && el) {
    const start = el.selectionStart ?? before.length
    const end = el.selectionEnd ?? before.length
    const left = normalizeLatinInput(before.slice(0, start)).length
    const right = normalizeLatinInput(before.slice(0, end)).length
    dialogState.value = after
    nextTick(() => {
      el.setSelectionRange(left, right)
    })
  } else {
    dialogState.value = after
  }
}

function onCompositionEnd() {
  composing.value = false
  applyLatinNormalize(true)
}

function onLatinInput() {
  if (composing.value) return
  applyLatinNormalize(true)
}

function cancel() {
  closeDialog(dialogState.mode === 'confirm' ? false : null)
}

function ok() {
  if (dialogState.mode === 'confirm') {
    closeDialog(true)
    return
  }
  const value = dialogState.latin
    ? normalizeLatinInput(dialogState.value || '')
    : dialogState.value
  closeDialog(value)
}
</script>
