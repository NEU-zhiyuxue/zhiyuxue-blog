<template>
  <router-view />
  <AppDialog />
  <IpWatermark />
</template>

<script setup>
import AppDialog from './components/AppDialog.vue'
import IpWatermark from './components/IpWatermark.vue'
</script>
