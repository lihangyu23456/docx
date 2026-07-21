import { createRouter, createWebHistory } from 'vue-router'
import ExtractView from '../views/intelligence/ExtractView.vue'
import SearchView from '../views/intelligence/SearchView.vue'
import GraphView from '../views/intelligence/GraphView.vue'
import FusionView from '../views/intelligence/FusionView.vue'
import DetailView from '../views/intelligence/DetailView.vue'
import EntityDetailView from '../views/intelligence/EntityDetailView.vue'
import IntelligenceDashboard from '../views/intelligence/IntelligenceDashboard.vue'
import IntelligenceItemDetailView from '../views/intelligence/IntelligenceItemDetailView.vue'
import DataManagementView from '../views/intelligence/DataManagementView.vue'

const routes = [
  {
    path: '/',
    redirect: '/dashboard'
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: IntelligenceDashboard
  },
  {
    path: '/extract',
    name: 'Extract',
    component: ExtractView
  },
  {
    path: '/search',
    name: 'Search',
    component: SearchView
  },
  {
    path: '/graph',
    name: 'Graph',
    component: GraphView
  },
  {
    path: '/fusion',
    name: 'Fusion',
    component: FusionView
  },
  {
    path: '/detail/:id',
    name: 'Detail',
    component: DetailView
  },
  {
    path: '/item/:id',
    name: 'IntelligenceItemDetail',
    component: IntelligenceItemDetailView
  },
  {
    path: '/entity/:id',
    name: 'EntityDetail',
    component: EntityDetailView
  },
  {
    path: '/data',
    name: 'DataManagement',
    component: DataManagementView
  }
]

const router = createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes
})

export default router
