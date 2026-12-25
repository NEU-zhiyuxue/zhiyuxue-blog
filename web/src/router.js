import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from './api'

import HomeView from './views/HomeView.vue'
import VisitorFrame from './views/VisitorFrame.vue'
import KbView from './views/KbView.vue'
import DocView from './views/DocView.vue'
import SearchView from './views/SearchView.vue'
import FocusView from './views/FocusView.vue'
import AdminLogin from './views/admin/Login.vue'
import AdminLayout from './views/admin/Layout.vue'
import AdminKbList from './views/admin/KbList.vue'
import AdminKbFrame from './views/admin/KbFrame.vue'
import AdminDocList from './views/admin/DocList.vue'
import AdminPreview from './views/admin/Preview.vue'
import AdminEditor from './views/admin/Editor.vue'
import AdminRecycle from './views/admin/Recycle.vue'
import AdminComments from './views/admin/Comments.vue'
import AdminMail from './views/admin/Mail.vue'
import AdminFocus from './views/admin/Focus.vue'
import ShareFrame from './views/ShareFrame.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/search', name: 'search', component: SearchView },
    { path: '/focus', name: 'focus', component: FocusView },
    { path: '/admin/login', name: 'admin-login', component: AdminLogin },
    {
      path: '/admin',
      component: AdminLayout,
      meta: { auth: true },
      children: [
        { path: '', redirect: '/admin/knowledge-bases' },
        { path: 'knowledge-bases', name: 'admin-kbs', component: AdminKbList },
        { path: 'knowledge-bases/:kbId', component: AdminKbFrame, children: [
          { path: 'docs', name: 'admin-docs', component: AdminDocList },
          { path: 'documents/:id/edit', name: 'admin-edit', component: AdminEditor },
          { path: 'documents/:id', name: 'admin-read', component: AdminPreview }
        ] },
        { path: 'recycle', name: 'admin-recycle', component: AdminRecycle },
        { path: 'comments', name: 'admin-comments', component: AdminComments },
        { path: 'mail', name: 'admin-mail', component: AdminMail },
        { path: 'focus', name: 'admin-focus', component: AdminFocus }
      ]
    },
    {
      path: '/s/:token',
      component: ShareFrame,
      children: [
        { path: '', name: 'share-kb', component: KbView },
        { path: ':doc', name: 'share-doc', component: DocView }
      ]
    },
    { path: '/:legacy/:kb/:doc', redirect: to => String(to.params.legacy).startsWith('author-') ? `/${to.params.kb}/${to.params.doc}` : `/${to.params.legacy}/${to.params.kb}` },
    {
      path: '/:kb',
      component: VisitorFrame,
      children: [
        { path: '', name: 'kb', component: KbView },
        { path: ':doc', name: 'doc', component: DocView, beforeEnter: (to) => String(to.params.kb).startsWith('author-') ? `/${to.params.doc}` : true }
      ]
    }
  ],
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  if (to.meta.auth && !getToken()) {
    return { name: 'admin-login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
