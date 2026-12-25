<template>
  <div class="ip-watermark" aria-hidden="true">
    <div>当前 {{ formatRegion(publicIp, publicRegion) }}</div>
    <div>实际 {{ formatRegion(webrtcIp, webrtcRegion) }}</div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

const publicIp = ref('')
const publicRegion = ref('')
const webrtcIp = ref('')
const webrtcRegion = ref('')
const regionCache = Object.create(null)
let pc = null

function formatRegion(ip, region) {
  if (!ip) return '…'
  if (region) return region
  if (ip === '不可用') return '不可用'
  return '…'
}

function isPrivateIp(ip) {
  if (!ip) return true
  if (ip.includes(':')) {
    const low = ip.toLowerCase()
    return low === '::1' || low.startsWith('fc') || low.startsWith('fd') || low.startsWith('fe80')
  }
  const m = ip.match(/^(\d+)\.(\d+)\.(\d+)\.(\d+)$/)
  if (!m) return false
  const a = Number(m[1])
  const b = Number(m[2])
  if (a === 10 || a === 127) return true
  if (a === 192 && b === 168) return true
  if (a === 172 && b >= 16 && b <= 31) return true
  if (a === 169 && b === 254) return true
  return false
}

async function lookupRegion(ip) {
  if (!ip || ip === '不可用') return ''
  if (isPrivateIp(ip)) return '内网'
  if (regionCache[ip]) return regionCache[ip]
  try {
    const res = await fetch(`/api/public/geo?ip=${encodeURIComponent(ip)}`, { cache: 'no-store' })
    if (!res.ok) return ''
    const data = await res.json()
    const label = data.label || [data.region, data.city, data.isp].filter(Boolean).join(' ') || ''
    if (label) regionCache[ip] = label
    return label
  } catch {
    return ''
  }
}

async function loadPublicIp() {
  const endpoints = [
    'https://api64.ipify.org?format=json',
    'https://api.ipify.org?format=json',
    'https://ipapi.co/json/'
  ]
  for (const url of endpoints) {
    try {
      const res = await fetch(url, { cache: 'no-store' })
      if (!res.ok) continue
      const data = await res.json()
      const ip = data.ip || data.query || ''
      if (!ip) continue
      publicIp.value = ip
      publicRegion.value = await lookupRegion(ip)
      return
    } catch {
    }
  }
  if (!publicIp.value) publicIp.value = '不可用'
}

function loadWebRtcIp() {
  return new Promise((resolve) => {
    const host = []
    const srflx = []
    try {
      pc = new RTCPeerConnection({ iceServers: [{ urls: 'stun:stun.l.google.com:19302' }] })
    } catch {
      webrtcIp.value = '不可用'
      resolve()
      return
    }
    let done = false
    const finish = async () => {
      if (done) return
      done = true
      const pick = srflx[0] || host[0] || ''
      webrtcIp.value = pick || '不可用'
      if (pick && pick === publicIp.value && publicRegion.value) {
        webrtcRegion.value = publicRegion.value
      } else {
        webrtcRegion.value = pick ? await lookupRegion(pick) : ''
      }
      try { pc.close() } catch {}
      pc = null
      resolve()
    }
    const timer = setTimeout(finish, 3200)
    pc.onicecandidate = (ev) => {
      const cand = ev.candidate && ev.candidate.candidate
      if (!cand) {
        clearTimeout(timer)
        finish()
        return
      }
      const m = cand.match(/candidate:\S+ \d+ \w+ \d+ ([^\s]+) \d+ typ (\w+)/i)
      if (!m) return
      const ip = m[1]
      const typ = m[2]
      if (!ip || ip === '0.0.0.0') return
      if (typ === 'srflx' || typ === 'prflx' || typ === 'relay') {
        if (!srflx.includes(ip)) srflx.push(ip)
      } else if (!host.includes(ip)) {
        host.push(ip)
      }
    }
    pc.createDataChannel('w')
    pc.createOffer().then((offer) => pc.setLocalDescription(offer)).catch(() => {
      clearTimeout(timer)
      finish()
    })
  })
}

onMounted(async () => {
  await loadPublicIp()
  await loadWebRtcIp()
  if (webrtcIp.value && !webrtcRegion.value) {
    webrtcRegion.value = await lookupRegion(webrtcIp.value)
  }
  if (publicIp.value && !publicRegion.value) {
    publicRegion.value = await lookupRegion(publicIp.value)
  }
})

onBeforeUnmount(() => {
  try { pc && pc.close() } catch {}
  pc = null
})
</script>
