// ============================================================
// Composables
// ============================================================
import { ref, onMounted, onUnmounted, watch } from 'vue';
/**
 * useClipboard - Clipboard composition API
 */
export function useClipboard() {
    const copied = ref(false);
    async function copy(text) {
        try {
            await navigator.clipboard.writeText(text);
            copied.value = true;
            setTimeout(() => copied.value = false, 2000);
            return true;
        }
        catch {
            return false;
        }
    }
    return { copied, copy };
}
/**
 * useLocalStorage - Reactive localStorage
 */
export function useLocalStorage(key, defaultValue) {
    let parsedValue = defaultValue;
    try {
        const stored = localStorage.getItem(key);
        parsedValue = stored ? JSON.parse(stored) : defaultValue;
    }
    catch {
        localStorage.removeItem(key);
    }
    const value = ref(parsedValue);
    const setItem = (newValue) => {
        value.value = newValue;
        localStorage.setItem(key, JSON.stringify(newValue));
    };
    const removeItem = () => {
        localStorage.removeItem(key);
        value.value = defaultValue;
    };
    return { value, setItem, removeItem };
}
/**
 * useTheme - Theme management
 */
export function useTheme() {
    const isDark = ref(false);
    function toggle() {
        isDark.value = !isDark.value;
        document.documentElement.setAttribute('data-theme', isDark.value ? 'dark' : 'light');
        localStorage.setItem('theme', isDark.value ? 'dark' : 'light');
    }
    function init() {
        const saved = localStorage.getItem('theme');
        const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
        isDark.value = saved === 'dark' || (!saved && prefersDark);
        document.documentElement.setAttribute('data-theme', isDark.value ? 'dark' : 'light');
    }
    return { isDark, toggle, init };
}
/**
 * useDebounce - Debounced ref
 */
export function useDebounce(value, delay = 300) {
    const debouncedValue = ref(value.value);
    let timeoutId;
    watch(value, () => {
        clearTimeout(timeoutId);
        timeoutId = setTimeout(() => {
            debouncedValue.value = value.value;
        }, delay);
    });
    return debouncedValue;
}
/**
 * useOnlineStatus - Network status
 */
export function useOnlineStatus() {
    const isOnline = ref(navigator.onLine);
    const updateStatus = () => {
        isOnline.value = navigator.onLine;
    };
    onMounted(() => {
        window.addEventListener('online', updateStatus);
        window.addEventListener('offline', updateStatus);
    });
    onUnmounted(() => {
        window.removeEventListener('online', updateStatus);
        window.removeEventListener('offline', updateStatus);
    });
    return { isOnline };
}
/**
 * useCountdown - Countdown timer
 */
export function useCountdown(seconds) {
    const remaining = ref(seconds);
    let intervalId;
    const start = () => {
        remaining.value = seconds;
        intervalId = setInterval(() => {
            remaining.value--;
            if (remaining.value <= 0) {
                clearInterval(intervalId);
            }
        }, 1000);
    };
    const stop = () => {
        clearInterval(intervalId);
    };
    onUnmounted(stop);
    return { remaining, start, stop };
}
