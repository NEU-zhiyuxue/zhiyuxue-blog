<template>
  <node-view-wrapper class="math-node" :class="display ? 'math-block' : 'math-inline'" :as="display ? 'div' : 'span'" @dblclick="edit">
    <span v-if="!latex" class="math-empty">{{ display ? '公式' : '行内公式' }}</span>
    <span v-else class="math-render" v-html="html"></span>
  </node-view-wrapper>
</template>

<script setup>
import { computed } from 'vue'
import { NodeViewWrapper, nodeViewProps } from '@tiptap/vue-3'
import katex from 'katex'
import { promptDialog } from '../dialog'

const props = defineProps(nodeViewProps)
const display = computed(() => props.node.type.name === 'mathBlock')
const latex = computed(() => props.node.attrs.latex || '')
const html = computed(() => katex.renderToString(latex.value, { throwOnError: false, displayMode: display.value }))

async function edit() {
  const next = await promptDialog(display.value ? '公式' : '行内公式', latex.value, { latin: true })
  if (next == null) return
  props.updateAttributes({ latex: next })
}
</script>
