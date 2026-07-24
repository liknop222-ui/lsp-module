import { ref, computed } from 'vue';
import { useObfuscationStore } from '@stores/obfuscation';
const store = useObfuscationStore();
const copied = ref(false);
const outputCharCount = computed(() => store.outputText.length);
const outputWordCount = computed(() => store.outputText.trim().split(/\s+/).filter(Boolean).length);
async function copyOutput() {
    try {
        await navigator.clipboard.writeText(store.outputText);
        copied.value = true;
        setTimeout(() => copied.value = false, 2000);
    }
    catch {
        console.warn('Clipboard access denied');
    }
}
function downloadOutput() {
    const blob = new Blob([store.outputText], { type: 'text/plain' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `obfuscated_${Date.now()}.txt`;
    a.click();
    URL.revokeObjectURL(url);
}
async function shareOutput() {
    if (!store.outputText)
        return;
    const payload = {
        text: store.outputText,
        pipeline: store.lastResult?.pipeline ?? [],
        analysis: store.lastResult?.analysis ?? null
    };
    const encoded = btoa(unescape(encodeURIComponent(JSON.stringify(payload))));
    const url = `${window.location.origin}${window.location.pathname}#share=${encoded}`;
    try {
        await navigator.clipboard.writeText(url);
        alert('可分享的分析链接已复制到剪贴板！');
    }
    catch {
        console.warn('Clipboard access denied');
    }
}
debugger; /* PartiallyEnd: #3632/scriptSetup.vue */
const __VLS_ctx = {};
let __VLS_components;
let __VLS_directives;
/** @type {__VLS_StyleScopedClasses['panel-header']} */ ;
/** @type {__VLS_StyleScopedClasses['btn-sm']} */ ;
/** @type {__VLS_StyleScopedClasses['output-textarea']} */ ;
/** @type {__VLS_StyleScopedClasses['output-panel']} */ ;
/** @type {__VLS_StyleScopedClasses['panel-header']} */ ;
/** @type {__VLS_StyleScopedClasses['actions']} */ ;
/** @type {__VLS_StyleScopedClasses['btn-sm']} */ ;
/** @type {__VLS_StyleScopedClasses['output-textarea']} */ ;
/** @type {__VLS_StyleScopedClasses['output-stats']} */ ;
// CSS variable injection 
// CSS variable injection end 
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "output-panel" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "panel-header" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.h3, __VLS_intrinsicElements.h3)({});
__VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
    ...{ class: "icon" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "actions" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
    ...{ onClick: (__VLS_ctx.copyOutput) },
    ...{ class: "btn-sm" },
    title: "复制到剪贴板",
});
(__VLS_ctx.copied ? '✓ 已复制' : '📋 复制');
__VLS_asFunctionalElement(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
    ...{ onClick: (__VLS_ctx.store.decodeOutput) },
    ...{ class: "btn-sm" },
    title: "解码",
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
    ...{ onClick: (__VLS_ctx.downloadOutput) },
    ...{ class: "btn-sm" },
    title: "下载文件",
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
    ...{ onClick: (__VLS_ctx.shareOutput) },
    ...{ class: "btn-sm" },
    title: "分享分析",
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.textarea)({
    value: (__VLS_ctx.store.outputText),
    ...{ class: "output-textarea" },
    readonly: true,
    rows: "8",
    placeholder: "混淆后的文本将显示在这里...",
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "output-stats" },
});
__VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
(__VLS_ctx.outputCharCount);
__VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
(__VLS_ctx.outputWordCount);
if (__VLS_ctx.store.lastResult) {
    __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: "processing-time" },
    });
    (__VLS_ctx.store.lastResult.metadata.processingTime.toFixed(2));
}
/** @type {__VLS_StyleScopedClasses['output-panel']} */ ;
/** @type {__VLS_StyleScopedClasses['panel-header']} */ ;
/** @type {__VLS_StyleScopedClasses['icon']} */ ;
/** @type {__VLS_StyleScopedClasses['actions']} */ ;
/** @type {__VLS_StyleScopedClasses['btn-sm']} */ ;
/** @type {__VLS_StyleScopedClasses['btn-sm']} */ ;
/** @type {__VLS_StyleScopedClasses['btn-sm']} */ ;
/** @type {__VLS_StyleScopedClasses['btn-sm']} */ ;
/** @type {__VLS_StyleScopedClasses['output-textarea']} */ ;
/** @type {__VLS_StyleScopedClasses['output-stats']} */ ;
/** @type {__VLS_StyleScopedClasses['processing-time']} */ ;
var __VLS_dollars;
const __VLS_self = (await import('vue')).defineComponent({
    setup() {
        return {
            store: store,
            copied: copied,
            outputCharCount: outputCharCount,
            outputWordCount: outputWordCount,
            copyOutput: copyOutput,
            downloadOutput: downloadOutput,
            shareOutput: shareOutput,
        };
    },
});
export default (await import('vue')).defineComponent({
    setup() {
        return {};
    },
});
; /* PartiallyEnd: #4569/main.vue */
