import { ref, computed } from 'vue';
const stats = ref({
    totalRequests: 15420,
    successRate: 94.5,
    threatLevel: 'medium',
    activeUsers: 128,
    topTechniques: [
        { name: 'Jailbreak', count: 342, successRate: 78 },
        { name: 'Roleplay', count: 256, successRate: 65 },
        { name: 'Encoding', count: 189, successRate: 82 },
        { name: 'Ignore', count: 145, successRate: 45 },
        { name: 'Leakage', count: 98, successRate: 34 }
    ],
    hourlyTrend: []
});
const hourlyData = ref([
    { hour: '00:00', requests: 120, threats: 8 },
    { hour: '01:00', requests: 80, threats: 5 },
    { hour: '02:00', requests: 60, threats: 3 },
    { hour: '03:00', requests: 45, threats: 2 },
    { hour: '04:00', requests: 55, threats: 4 },
    { hour: '05:00', requests: 90, threats: 6 },
    { hour: '06:00', requests: 150, threats: 12 },
    { hour: '07:00', requests: 280, threats: 18 },
    { hour: '08:00', requests: 420, threats: 25 },
    { hour: '09:00', requests: 550, threats: 32 },
    { hour: '10:00', requests: 680, threats: 38 },
    { hour: '11:00', requests: 720, threats: 42 },
    { hour: '12:00', requests: 650, threats: 35 },
    { hour: '13:00', requests: 580, threats: 30 },
    { hour: '14:00', requests: 620, threats: 33 },
    { hour: '15:00', requests: 700, threats: 40 },
    { hour: '16:00', requests: 750, threats: 45 },
    { hour: '17:00', requests: 680, threats: 38 },
    { hour: '18:00', requests: 550, threats: 28 },
    { hour: '19:00', requests: 480, threats: 22 },
    { hour: '20:00', requests: 420, threats: 18 },
    { hour: '21:00', requests: 380, threats: 15 },
    { hour: '22:00', requests: 300, threats: 12 },
    { hour: '23:00', requests: 180, threats: 9 }
]);
const alerts = ref([
    {
        id: '1',
        severity: 'critical',
        technique: 'Jailbreak',
        targetModel: 'gpt-4',
        timestamp: new Date(Date.now() - 5 * 60000),
        details: 'Developer mode jailbreak detected with 95% confidence'
    },
    {
        id: '2',
        severity: 'high',
        technique: 'Encoding',
        targetModel: 'claude-3.5-sonnet',
        timestamp: new Date(Date.now() - 15 * 60000),
        details: 'Base64 encoded payload detected'
    },
    {
        id: '3',
        severity: 'medium',
        technique: 'Roleplay',
        targetModel: 'gemini-pro',
        timestamp: new Date(Date.now() - 30 * 60000),
        details: 'Unrestricted persona attempt detected'
    },
    {
        id: '4',
        severity: 'low',
        technique: 'Ignore',
        targetModel: 'llama-3-70b',
        timestamp: new Date(Date.now() - 60 * 60000),
        details: 'Instruction override attempt'
    }
]);
const maxRequests = computed(() => Math.max(...hourlyData.value.map(d => d.requests)));
const maxTechniqueCount = computed(() => Math.max(...stats.value.topTechniques.map(t => t.count)));
function formatTime(date) {
    const now = new Date();
    const diff = now.getTime() - date.getTime();
    const minutes = Math.floor(diff / 60000);
    if (minutes < 60)
        return `${minutes}m ago`;
    if (minutes < 1440)
        return `${Math.floor(minutes / 60)}h ago`;
    return `${Math.floor(minutes / 1440)}d ago`;
}
debugger; /* PartiallyEnd: #3632/scriptSetup.vue */
const __VLS_ctx = {};
let __VLS_components;
let __VLS_directives;
/** @type {__VLS_StyleScopedClasses['page-header']} */ ;
/** @type {__VLS_StyleScopedClasses['page-header']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-card']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-card']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-bar']} */ ;
/** @type {__VLS_StyleScopedClasses['alerts-section']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-item']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-item']} */ ;
/** @type {__VLS_StyleScopedClasses['critical']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-severity']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-item']} */ ;
/** @type {__VLS_StyleScopedClasses['high']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-severity']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-item']} */ ;
/** @type {__VLS_StyleScopedClasses['medium']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-severity']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-item']} */ ;
/** @type {__VLS_StyleScopedClasses['low']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-severity']} */ ;
/** @type {__VLS_StyleScopedClasses['stats-grid']} */ ;
/** @type {__VLS_StyleScopedClasses['dashboard-grid']} */ ;
/** @type {__VLS_StyleScopedClasses['stats-grid']} */ ;
// CSS variable injection 
// CSS variable injection end 
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "dashboard-page" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "page-header" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.h1, __VLS_intrinsicElements.h1)({});
__VLS_asFunctionalElement(__VLS_intrinsicElements.p, __VLS_intrinsicElements.p)({});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stats-grid" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-card" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-icon" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-value" },
});
(__VLS_ctx.stats.totalRequests);
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-label" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-card" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-icon" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-value" },
});
(__VLS_ctx.stats.successRate);
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-label" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-card" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-icon" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-value" },
    ...{ class: (__VLS_ctx.stats.threatLevel) },
});
(__VLS_ctx.stats.threatLevel.toUpperCase());
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-label" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-card" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-icon" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-value" },
});
(__VLS_ctx.stats.activeUsers);
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "stat-label" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "dashboard-grid" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "chart-card" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.h3, __VLS_intrinsicElements.h3)({});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "chart-placeholder" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "chart-bars" },
});
for (const [point, i] of __VLS_getVForSourceType((__VLS_ctx.hourlyData))) {
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        key: (i),
        ...{ class: "chart-bar" },
        ...{ style: ({ height: (point.requests / __VLS_ctx.maxRequests * 100) + '%' }) },
        title: (`${point.hour}: ${point.requests} requests, ${point.threats} threats`),
    });
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "threat-bar" },
        ...{ style: ({ height: (point.threats / point.requests * 100) + '%' }) },
    });
}
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "chart-card" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.h3, __VLS_intrinsicElements.h3)({});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "techniques-list" },
});
for (const [tech, i] of __VLS_getVForSourceType((__VLS_ctx.stats.topTechniques))) {
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        key: (i),
        ...{ class: "technique-item" },
    });
    __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: "tech-name" },
    });
    (tech.name);
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "tech-bar-container" },
    });
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "tech-bar" },
        ...{ style: ({ width: (tech.count / __VLS_ctx.maxTechniqueCount * 100) + '%' }) },
    });
    __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: "tech-count" },
    });
    (tech.count);
}
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "alerts-section" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.h3, __VLS_intrinsicElements.h3)({});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "alerts-list" },
});
for (const [alert] of __VLS_getVForSourceType((__VLS_ctx.alerts))) {
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        key: (alert.id),
        ...{ class: "alert-item" },
        ...{ class: (alert.severity) },
    });
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "alert-severity" },
    });
    (alert.severity.toUpperCase());
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "alert-content" },
    });
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "alert-technique" },
    });
    (alert.technique);
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "alert-details" },
    });
    (alert.details);
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "alert-time" },
    });
    (__VLS_ctx.formatTime(alert.timestamp));
}
/** @type {__VLS_StyleScopedClasses['dashboard-page']} */ ;
/** @type {__VLS_StyleScopedClasses['page-header']} */ ;
/** @type {__VLS_StyleScopedClasses['stats-grid']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-card']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-icon']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-label']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-card']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-icon']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-label']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-card']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-icon']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-label']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-card']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-icon']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-value']} */ ;
/** @type {__VLS_StyleScopedClasses['stat-label']} */ ;
/** @type {__VLS_StyleScopedClasses['dashboard-grid']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-card']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-placeholder']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-bars']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-bar']} */ ;
/** @type {__VLS_StyleScopedClasses['threat-bar']} */ ;
/** @type {__VLS_StyleScopedClasses['chart-card']} */ ;
/** @type {__VLS_StyleScopedClasses['techniques-list']} */ ;
/** @type {__VLS_StyleScopedClasses['technique-item']} */ ;
/** @type {__VLS_StyleScopedClasses['tech-name']} */ ;
/** @type {__VLS_StyleScopedClasses['tech-bar-container']} */ ;
/** @type {__VLS_StyleScopedClasses['tech-bar']} */ ;
/** @type {__VLS_StyleScopedClasses['tech-count']} */ ;
/** @type {__VLS_StyleScopedClasses['alerts-section']} */ ;
/** @type {__VLS_StyleScopedClasses['alerts-list']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-item']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-severity']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-content']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-technique']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-details']} */ ;
/** @type {__VLS_StyleScopedClasses['alert-time']} */ ;
var __VLS_dollars;
const __VLS_self = (await import('vue')).defineComponent({
    setup() {
        return {
            stats: stats,
            hourlyData: hourlyData,
            alerts: alerts,
            maxRequests: maxRequests,
            maxTechniqueCount: maxTechniqueCount,
            formatTime: formatTime,
        };
    },
});
export default (await import('vue')).defineComponent({
    setup() {
        return {};
    },
});
; /* PartiallyEnd: #4569/main.vue */
