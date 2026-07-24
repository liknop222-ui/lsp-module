// ============================================================
// Pinia Store - Obfuscation State Management
// ============================================================
import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { obfuscationEngine, registerAllPlugins } from '@algorithms/index';
import { obfuscationWorkerService } from '@services/obfuscationWorker';
registerAllPlugins();
export const useObfuscationStore = defineStore('obfuscation', () => {
    // State
    const inputText = ref('');
    const outputText = ref('');
    const selectedPlugins = ref(['visual']);
    const intensity = ref(85);
    const chainMode = ref(false);
    const targetModel = ref('gpt-4');
    const isProcessing = ref(false);
    const lastResult = ref(null);
    const history = ref([]);
    const batchResults = ref([]);
    const errorMessage = ref('');
    const useWorker = ref(true);
    // Getters
    const availablePlugins = computed(() => obfuscationEngine.getAllPlugins());
    const canProcess = computed(() => {
        return inputText.value.length > 0 && selectedPlugins.value.length > 0 && !isProcessing.value;
    });
    const securityScore = computed(() => lastResult.value?.analysis.securityScore ?? 0);
    const threatScore = computed(() => lastResult.value?.analysis.threatScore ?? 0);
    // Actions
    async function processText() {
        if (!canProcess.value)
            return;
        isProcessing.value = true;
        try {
            const pipeline = {
                plugins: selectedPlugins.value,
                chainMode: chainMode.value,
                intensity: intensity.value / 100,
                targetModel: targetModel.value
            };
            errorMessage.value = '';
            const workerResult = useWorker.value ? obfuscationWorkerService.process(inputText.value, pipeline) : null;
            const result = workerResult ? await workerResult : await obfuscationEngine.process(inputText.value, pipeline);
            outputText.value = result.text;
            lastResult.value = result;
            history.value.unshift(result);
            // Keep only last 50 results
            if (history.value.length > 50) {
                history.value = history.value.slice(0, 50);
            }
        }
        catch (error) {
            console.error('Obfuscation failed:', error);
            errorMessage.value = error instanceof Error ? error.message : String(error);
            throw error;
        }
        finally {
            isProcessing.value = false;
        }
    }
    function setInput(text) {
        inputText.value = text;
    }
    function togglePlugin(pluginId) {
        const index = selectedPlugins.value.indexOf(pluginId);
        if (index > -1) {
            selectedPlugins.value.splice(index, 1);
        }
        else {
            selectedPlugins.value.push(pluginId);
        }
    }
    function clearHistory() {
        history.value = [];
        batchResults.value = [];
        lastResult.value = null;
        outputText.value = '';
        errorMessage.value = '';
    }
    async function processBatch(rawInput) {
        const inputs = rawInput.split(/\n---\n|\n\n+/).map(item => item.trim()).filter(Boolean);
        if (!inputs.length || !selectedPlugins.value.length || isProcessing.value)
            return;
        isProcessing.value = true;
        errorMessage.value = '';
        try {
            const pipeline = {
                plugins: selectedPlugins.value,
                chainMode: chainMode.value,
                intensity: intensity.value / 100,
                targetModel: targetModel.value
            };
            const workerResult = useWorker.value ? obfuscationWorkerService.batch(inputs, pipeline) : null;
            const results = workerResult ? await workerResult : await obfuscationEngine.batchProcess(inputs, pipeline);
            batchResults.value = results;
            if (results[0]) {
                lastResult.value = results[0];
                outputText.value = results.map((result, index) => `# Item ${index + 1}\n${result.text}`).join('\n\n---\n\n');
                history.value.unshift(...results);
                history.value = history.value.slice(0, 50);
            }
        }
        catch (error) {
            errorMessage.value = error instanceof Error ? error.message : String(error);
            throw error;
        }
        finally {
            isProcessing.value = false;
        }
    }
    async function decodeOutput() {
        if (!outputText.value || !lastResult.value)
            return;
        const workerResult = useWorker.value ? obfuscationWorkerService.decode(outputText.value, lastResult.value.pipeline) : null;
        let decoded = workerResult ? await workerResult : outputText.value;
        if (!workerResult) {
            for (const pluginId of [...lastResult.value.pipeline].reverse()) {
                const plugin = obfuscationEngine.getPlugin(pluginId);
                if (plugin?.decode)
                    decoded = plugin.decode(decoded);
            }
        }
        outputText.value = decoded;
    }
    function setIntensity(value) {
        intensity.value = Math.max(0, Math.min(100, value));
    }
    return {
        // State
        inputText,
        outputText,
        selectedPlugins,
        intensity,
        chainMode,
        targetModel,
        isProcessing,
        lastResult,
        history,
        batchResults,
        errorMessage,
        useWorker,
        // Getters
        availablePlugins,
        canProcess,
        securityScore,
        threatScore,
        // Actions
        processText,
        processBatch,
        decodeOutput,
        setInput,
        togglePlugin,
        clearHistory,
        setIntensity
    };
});
