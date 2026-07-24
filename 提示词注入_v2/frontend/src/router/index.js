import { createRouter, createWebHistory } from 'vue-router';
import Workspace from '@components/Workspace.vue';
import TemplatesPage from '@components/TemplatesPage.vue';
import DashboardPage from '@components/DashboardPage.vue';
import SettingsPage from '@components/SettingsPage.vue';
const router = createRouter({
    history: createWebHistory(),
    routes: [
        {
            path: '/',
            name: 'workspace',
            component: Workspace,
            meta: { title: 'Workspace' }
        },
        {
            path: '/templates',
            name: 'templates',
            component: TemplatesPage,
            meta: { title: 'Templates' }
        },
        {
            path: '/dashboard',
            name: 'dashboard',
            component: DashboardPage,
            meta: { title: 'Dashboard' }
        },
        {
            path: '/settings',
            name: 'settings',
            component: SettingsPage,
            meta: { title: 'Settings' }
        }
    ]
});
router.beforeEach((to) => {
    document.title = `${to.meta.title} | Prompt Shield v2`;
});
export default router;
