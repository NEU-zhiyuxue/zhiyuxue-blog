<template>
  <div class="focus-panel">
    <div class="focus-periods" :style="{ '--tab': periodIndex }">
      <button
        v-for="item in periods"
        :key="item.id"
        type="button"
        class="focus-period"
        :class="{ on: period === item.id }"
        @click="period = item.id"
      >{{ item.label }}</button>
      <span class="focus-period-ink" aria-hidden="true"></span>
    </div>

    <div class="focus-window">
      <div v-if="period === 'custom'" class="focus-custom">
        <button type="button" class="focus-date" @click="openPicker('from')">
          <span>起</span>
          <strong>{{ customFrom }}</strong>
        </button>
        <span class="focus-date-sep">至</span>
        <button type="button" class="focus-date" @click="openPicker('to')">
          <span>止</span>
          <strong>{{ customTo }}</strong>
        </button>
      </div>
      <div v-else class="focus-range">
        <span class="focus-range-label">{{ rangeLabel }}</span>
        <div class="focus-shift">
          <button type="button" aria-label="上一段" @click="shift(-1)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z"/></svg>
          </button>
          <button type="button" aria-label="下一段" @click="shift(1)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/></svg>
          </button>
        </div>
      </div>
    </div>

    <p class="focus-totals">总计: {{ formatDuration(totalSec) }}　日均: {{ formatDuration(avgSec) }}</p>

    <div class="focus-pie-wrap">
      <svg class="focus-pie" viewBox="0 0 120 120" aria-hidden="true">
        <circle v-if="!slices.length" cx="60" cy="60" r="46" fill="#e6ebf0" />
        <path v-for="slice in piePaths" :key="slice.label" :d="slice.d" :fill="slice.color" />
      </svg>
    </div>

    <div v-if="slices.length" class="focus-legend">
      <div v-for="slice in slices" :key="slice.label" class="focus-legend-item">
        <span class="focus-dot" :style="{ background: slice.color }"></span>
        <div>
          <div>{{ slice.label }}</div>
          <div class="muted">{{ formatDuration(slice.seconds) }}　{{ slice.percent.toFixed(1) }}%</div>
        </div>
      </div>
    </div>
    <p v-else class="muted">该时段暂无专注记录</p>

    <svg v-if="chart.points.length" class="focus-chart" viewBox="0 0 640 196" aria-hidden="true">
      <defs>
        <linearGradient id="focusFill" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#1a73a8" stop-opacity="0.35" />
          <stop offset="100%" stop-color="#1a73a8" stop-opacity="0.02" />
        </linearGradient>
      </defs>
      <g v-for="grid in chart.grids" :key="grid.y">
        <line :x1="chart.padL" :y1="grid.y" :x2="chart.padL + chart.chartW" :y2="grid.y" stroke="#e3ebf1" stroke-width="1" />
        <text x="4" :y="grid.y + 3" fill="#5c6b7a" font-size="10">{{ grid.label }}</text>
      </g>
      <path :d="chart.area" fill="url(#focusFill)" />
      <path :d="chart.line" fill="none" stroke="#1a73a8" stroke-width="2.5" stroke-linecap="round" />
      <g v-for="dot in chart.dots" :key="dot.key">
        <circle :cx="dot.x" :cy="dot.y" :r="dot.r + 1" fill="#fff" />
        <circle :cx="dot.x" :cy="dot.y" :r="dot.r" fill="#1a73a8" />
        <text v-if="dot.value" :x="dot.tx" :y="dot.y - 6" fill="#1a73a8" font-size="9" font-weight="600" text-anchor="middle">{{ dot.value }}</text>
      </g>
      <text
        v-for="tick in chart.ticks"
        :key="tick.key"
        :x="tick.x"
        y="174"
        fill="#5c6b7a"
        font-size="9"
        text-anchor="middle"
      >{{ tick.label }}</text>
      <text
        v-for="tick in chart.ticks"
        v-show="tick.sub"
        :key="tick.key + '-sub'"
        :x="tick.x"
        y="188"
        fill="#5c6b7a"
        font-size="9"
        text-anchor="middle"
      >{{ tick.sub }}</text>
    </svg>

    <div v-if="pickerOpen" class="modal-mask" @click.self="pickerOpen = false">
      <div class="modal" role="dialog" aria-label="选择日期">
        <div class="modal-hd">选择日期</div>
        <div class="modal-bd">
          <div class="focus-cal-nav">
            <button type="button" aria-label="上月" @click="shiftPickerMonth(-1)">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z"/></svg>
            </button>
            <span>{{ pickerYear }}年{{ pickerMonth + 1 }}月</span>
            <button type="button" aria-label="下月" @click="shiftPickerMonth(1)">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/></svg>
            </button>
          </div>
          <div class="focus-cal-week">
            <span v-for="label in weekLabels" :key="label">{{ label }}</span>
          </div>
          <div class="focus-cal-grid">
            <button
              v-for="(cell, index) in pickerCells"
              :key="index"
              type="button"
              :disabled="cell == null"
              :class="{ on: cell === pickerDay }"
              @click="cell && (pickerDay = cell)"
            >{{ cell || '' }}</button>
          </div>
        </div>
        <div class="modal-ft">
          <button class="btn ghost" type="button" @click="pickerOpen = false">取消</button>
          <button class="btn" type="button" @click="confirmPicker">确定</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  sessions: { type: Array, default: () => [] }
})

const periods = [
  { id: 'day', label: '日' },
  { id: 'week', label: '周' },
  { id: 'month', label: '月' },
  { id: 'custom', label: '自定义' }
]
const colors = ['#5B8FF9', '#61DDAA', '#F6BD16', '#7262FD', '#78D3F8', '#FF9D4D', '#9661BC', '#90A4AE']

const period = ref('month')
const anchor = ref(shanghaiToday())
const customFrom = ref(monthStart(shanghaiToday()))
const customTo = ref(shanghaiToday())
const weekLabels = ['一', '二', '三', '四', '五', '六', '日']
const pickerOpen = ref(false)
const pickerTarget = ref('from')
const pickerYear = ref(2026)
const pickerMonth = ref(0)
const pickerDay = ref(1)
const periodIndex = computed(() => Math.max(0, periods.findIndex((item) => item.id === period.value)))

function shanghaiToday() {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Shanghai',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).format(new Date())
}

function parseYmd(text) {
  const [y, m, d] = text.split('-').map(Number)
  return { y, m, d }
}

function ymdOf(y, m, d) {
  const dt = new Date(Date.UTC(y, m - 1, d))
  const yy = dt.getUTCFullYear()
  const mm = String(dt.getUTCMonth() + 1).padStart(2, '0')
  const dd = String(dt.getUTCDate()).padStart(2, '0')
  return `${yy}-${mm}-${dd}`
}

function addDays(text, delta) {
  const { y, m, d } = parseYmd(text)
  return ymdOf(y, m, d + delta)
}

function monthStart(text) {
  return text.slice(0, 8) + '01'
}

function monthEnd(text) {
  const { y, m } = parseYmd(text)
  return ymdOf(y, m + 1, 0)
}

function weekdayMon0(text) {
  const { y, m, d } = parseYmd(text)
  const wd = new Date(Date.UTC(y, m - 1, d)).getUTCDay()
  return wd === 0 ? 6 : wd - 1
}

function weekdayName(text) {
  return '周' + weekLabels[weekdayMon0(text)]
}

function dayNumber(text) {
  const { y, m, d } = parseYmd(text)
  return Math.floor(Date.UTC(y, m - 1, d) / 86400000)
}

function windowOf() {
  if (period.value === 'day') return [anchor.value, anchor.value]
  if (period.value === 'week') {
    const start = addDays(anchor.value, -weekdayMon0(anchor.value))
    return [start, addDays(start, 6)]
  }
  if (period.value === 'month') return [monthStart(anchor.value), monthEnd(anchor.value)]
  const a = customFrom.value <= customTo.value ? customFrom.value : customTo.value
  const b = customFrom.value <= customTo.value ? customTo.value : customFrom.value
  return [a || anchor.value, b || anchor.value]
}

function shanghaiDay(iso) {
  const ms = Date.parse(iso)
  if (Number.isNaN(ms)) return ''
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Shanghai',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).format(new Date(ms))
}

const range = computed(() => windowOf())
const rangeLabel = computed(() => {
  const [from, to] = range.value
  return from === to ? from : `${from} ~ ${to}`
})

const filtered = computed(() => {
  const [from, to] = range.value
  return (props.sessions || []).filter((item) => {
    const day = shanghaiDay(item.endedAt)
    return day && day >= from && day <= to
  })
})

const totalSec = computed(() => filtered.value.reduce((sum, item) => sum + (Number(item.durationSec) || 0), 0))
const daySpan = computed(() => Math.max(1, dayNumber(range.value[1]) - dayNumber(range.value[0]) + 1))
const avgSec = computed(() => Math.floor(totalSec.value / daySpan.value))

const slices = computed(() => {
  const grouped = new Map()
  for (const item of filtered.value) {
    const label = (item.label || '').trim() || '专注'
    grouped.set(label, (grouped.get(label) || 0) + (Number(item.durationSec) || 0))
  }
  const rows = [...grouped.entries()]
    .map(([label, seconds]) => ({ label, seconds }))
    .sort((a, b) => b.seconds - a.seconds)
  const total = rows.reduce((sum, row) => sum + row.seconds, 0) || 1
  let shown = rows
  if (rows.length > 7) {
    const rest = rows.slice(7).reduce((sum, row) => sum + row.seconds, 0)
    shown = rows.slice(0, 7).concat(rest > 0 ? [{ label: '其他', seconds: rest }] : [])
  }
  return shown.map((row, index) => ({
    ...row,
    color: row.label === '其他' ? '#90A4AE' : colors[index % colors.length],
    percent: row.seconds * 100 / total
  }))
})

const piePaths = computed(() => {
  const list = slices.value
  if (!list.length) return []
  let angle = -Math.PI / 2
  return list.map((slice) => {
    const sweep = (slice.percent / 100) * Math.PI * 2
    const start = angle
    const end = angle + sweep
    angle = end
    const x1 = 60 + 46 * Math.cos(start)
    const y1 = 60 + 46 * Math.sin(start)
    const x2 = 60 + 46 * Math.cos(end)
    const y2 = 60 + 46 * Math.sin(end)
    const large = sweep > Math.PI ? 1 : 0
    const d = list.length === 1
      ? 'M 60 14 A 46 46 0 1 1 59.9 14 Z'
      : `M 60 60 L ${x1} ${y1} A 46 46 0 ${large} 1 ${x2} ${y2} Z`
    return { label: slice.label, color: slice.color, d }
  })
})

function sessionBounds(item) {
  const duration = Number(item.durationSec) || 0
  const end = Date.parse(item.endedAt)
  if (!Number.isFinite(end) || duration <= 0) return null
  let start = item.startedAt ? Date.parse(item.startedAt) : NaN
  if (!Number.isFinite(start) || start > end) start = end - duration * 1000
  return { start, end, duration }
}

function addHourly(totals, item, startMs) {
  const bounds = sessionBounds(item)
  if (!bounds) return
  const wall = Math.max(1000, bounds.end - bounds.start)
  for (let i = 0; i < totals.length; i++) {
    const slotStart = startMs + i * 3600000
    const slotEnd = slotStart + 3600000
    const overlap = Math.min(bounds.end, slotEnd) - Math.max(bounds.start, slotStart)
    if (overlap > 0) totals[i] += bounds.duration * overlap / wall
  }
}

function curvePath(coords) {
  let d = `M ${coords[0].x} ${coords[0].y}`
  for (let i = 1; i < coords.length; i++) {
    const prev = coords[i - 1]
    const cur = coords[i]
    const midX = (prev.x + cur.x) / 2
    d += ` C ${midX} ${prev.y}, ${midX} ${cur.y}, ${cur.x} ${cur.y}`
  }
  return d
}

const chart = computed(() => {
  const span = daySpan.value
  const empty = { points: [], grids: [], dots: [], ticks: [], area: '', line: '', padL: 36, chartW: 0 }
  if (span > 62) return empty
  const [from] = range.value
  const hourly = period.value === 'day' || span === 1
  const points = []
  if (hourly) {
    const hourCount = span * 24
    const totals = Array(hourCount).fill(0)
    const startMs = Date.parse(`${from}T00:00:00+08:00`)
    for (const item of filtered.value) addHourly(totals, item, startMs)
    for (let i = 0; i < hourCount; i++) {
      const day = addDays(from, Math.floor(i / 24))
      const hour = i % 24
      const dayOnly = period.value === 'day' || span === 1
      points.push({
        key: `${day}-${hour}`,
        label: dayOnly || hour !== 0 ? `${hour}时` : day.slice(5),
        seconds: Math.round(totals[i])
      })
    }
  } else {
    const totals = new Map()
    for (const item of filtered.value) {
      const day = shanghaiDay(item.endedAt)
      totals.set(day, (totals.get(day) || 0) + (Number(item.durationSec) || 0))
    }
    for (let i = 0; i < span; i++) {
      const day = addDays(from, i)
      points.push({
        key: day,
        label: day.slice(5),
        sub: period.value === 'week' ? weekdayName(day) : '',
        seconds: totals.get(day) || 0
      })
    }
  }
  const padL = 36
  const padR = 8
  const padT = 28
  const padB = 40
  const width = 640
  const height = 196
  const chartW = width - padL - padR
  const chartH = height - padT - padB
  const maxSec = Math.max(60, ...points.map((p) => p.seconds))
  const n = points.length
  const xAt = (i) => (n === 1 ? padL + chartW / 2 : padL + (chartW * i) / (n - 1))
  const yAt = (sec) => padT + chartH * (1 - sec / maxSec)
  const coords = points.map((p, i) => ({ x: xAt(i), y: yAt(p.seconds), seconds: p.seconds, key: p.key }))
  const grids = []
  for (let g = 0; g <= 3; g++) {
    const y = padT + (chartH * g) / 3
    grids.push({ y, label: formatMinutesAxis(Math.floor((maxSec * (3 - g)) / 3)) })
  }
  let line = ''
  let area = ''
  if (coords.length) {
    line = curvePath(coords)
    area = `M ${coords[0].x} ${padT + chartH} L ${coords[0].x} ${coords[0].y}`
      + curvePath(coords).slice(1)
      + ` L ${coords[coords.length - 1].x} ${padT + chartH} Z`
  }
  const monthMode = !hourly && span > 12
  const dots = coords.flatMap((c, i) => {
    const show = hourly ? c.seconds > 0 : (monthMode ? c.seconds > 0 || i === 0 || i === n - 1 : true)
    if (!show) return []
    return [{
      key: c.key,
      x: c.x,
      y: c.y,
      r: c.seconds > 0 ? 3.5 : 2,
      value: c.seconds > 0 ? formatDurationShort(c.seconds) : '',
      tx: Math.min(width - 16, Math.max(16, c.x))
    }]
  })
  let labelIndexes
  if (hourly && (period.value === 'day' || span === 1)) {
    labelIndexes = points.map((_, i) => i).filter((i) => i % 2 === 0)
  } else if (monthMode) {
    labelIndexes = [...new Set([0, Math.floor((n - 1) / 4), Math.floor((n - 1) / 2), Math.floor(((n - 1) * 3) / 4), n - 1])]
  } else {
    labelIndexes = points.map((_, i) => i)
  }
  const ticks = labelIndexes.map((i) => ({
    key: points[i].key,
    x: Math.min(width - 16, Math.max(16, coords[i].x)),
    label: points[i].label,
    sub: points[i].sub || ''
  }))
  return { points, grids, dots, ticks, area, line, padL, chartW }
})

function daysInMonth(year, month0) {
  return new Date(Date.UTC(year, month0 + 1, 0)).getUTCDate()
}

function monthCells(year, month0) {
  const firstDow = new Date(Date.UTC(year, month0, 1)).getUTCDay()
  const offset = (firstDow + 6) % 7
  const days = daysInMonth(year, month0)
  const cells = Array(offset).fill(null)
  for (let day = 1; day <= days; day++) cells.push(day)
  while (cells.length < 42) cells.push(null)
  return cells.slice(0, 42)
}

const pickerCells = computed(() => monthCells(pickerYear.value, pickerMonth.value))

function openPicker(target) {
  pickerTarget.value = target
  const { y, m, d } = parseYmd(target === 'from' ? customFrom.value : customTo.value)
  pickerYear.value = y
  pickerMonth.value = m - 1
  pickerDay.value = d
  pickerOpen.value = true
}

function shiftPickerMonth(delta) {
  let month = pickerMonth.value + delta
  let year = pickerYear.value
  if (month < 0) {
    month = 11
    year -= 1
  } else if (month > 11) {
    month = 0
    year += 1
  }
  pickerYear.value = year
  pickerMonth.value = month
  pickerDay.value = Math.min(pickerDay.value, daysInMonth(year, month))
}

function confirmPicker() {
  const text = ymdOf(pickerYear.value, pickerMonth.value + 1, pickerDay.value)
  if (pickerTarget.value === 'from') customFrom.value = text
  else customTo.value = text
  pickerOpen.value = false
}

function shift(delta) {
  if (period.value === 'day') anchor.value = addDays(anchor.value, delta)
  else if (period.value === 'week') anchor.value = addDays(anchor.value, delta * 7)
  else if (period.value === 'month') {
    const { y, m } = parseYmd(anchor.value)
    anchor.value = ymdOf(y, m + delta, 1)
  }
}

function formatDurationShort(sec) {
  const s = Math.max(0, Math.floor(sec || 0))
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  if (h > 0) return `${h}小时${m}分`
  if (m > 0) return `${m}分钟`
  return `${s}秒`
}

function formatMinutesAxis(sec) {
  const m = Math.floor(sec / 60)
  return m >= 60 ? `${Math.floor(m / 60)}时` : `${m}分`
}

function formatDuration(sec) {
  const s = Math.max(0, Math.floor(sec || 0))
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  if (h > 0 && m > 0) return `${h}小时${m}分`
  if (h > 0) return `${h}小时`
  if (m > 0) return `${m}分钟`
  if (s > 0) return `${s}秒`
  return '0分'
}
</script>

<style scoped>
.focus-panel { display: flex; flex-direction: column; gap: 12px; }
.focus-periods {
  position: relative;
  display: flex;
  border-bottom: 1px solid var(--line);
}
.focus-period {
  flex: 1;
  border: none;
  background: transparent;
  color: var(--muted);
  font-size: 13px;
  font-weight: 500;
  padding: 10px 0 12px;
  cursor: pointer;
}
.focus-period.on { color: var(--accent); }
.focus-period-ink {
  position: absolute;
  left: calc((100% / 4) * var(--tab) + (100% / 4) * 0.275);
  bottom: 0;
  width: calc(100% / 4 * 0.45);
  height: 2px;
  background: var(--accent);
  transition: left .18s ease;
}
.focus-window { min-height: 44px; }
.focus-range, .focus-custom { display: flex; align-items: center; gap: 8px; min-height: 44px; }
.focus-range { justify-content: space-between; }
.focus-range-label { font-size: 13px; font-weight: 600; }
.focus-shift { display: flex; align-items: center; }
.focus-shift button,
.focus-cal-nav button {
  width: 32px;
  height: 32px;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--muted);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.focus-cal-nav button { color: var(--ink); }
.focus-shift svg,
.focus-cal-nav svg { width: 22px; height: 22px; fill: currentColor; }
.focus-date {
  flex: 1;
  border: none;
  background: transparent;
  padding: 4px 0;
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.focus-date span { font-size: 11px; color: var(--muted); }
.focus-date strong { font-size: 13px; font-weight: 600; color: var(--accent); }
.focus-date-sep { font-size: 12px; color: var(--muted); }
.focus-cal-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.focus-cal-nav span { font-size: 14px; font-weight: 600; }
.focus-cal-week,
.focus-cal-grid { display: grid; grid-template-columns: repeat(7, 1fr); }
.focus-cal-week span {
  text-align: center;
  font-size: 11px;
  color: var(--muted);
}
.focus-cal-grid button {
  height: 36px;
  border: none;
  background: transparent;
  border-radius: 4px;
  color: var(--ink);
  cursor: pointer;
}
.focus-cal-grid button.on { background: var(--accent); color: #fff; }
.focus-cal-grid button:disabled { cursor: default; }
.focus-totals { margin: 0; font-size: 13px; font-weight: 600; }
.focus-pie-wrap { display: flex; justify-content: center; }
.focus-pie { width: 220px; height: 220px; }
.focus-legend { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px 16px; }
.focus-legend-item { display: flex; gap: 8px; align-items: flex-start; font-size: 12px; }
.focus-dot { width: 8px; height: 8px; border-radius: 50%; margin-top: 5px; flex-shrink: 0; }
.focus-chart { width: 100%; height: 196px; display: block; }
</style>
