class ObfuscationWorkerService {
    constructor() {
        this.worker = null;
        this.pending = new Map();
    }
    ensureWorker() {
        if (typeof Worker === 'undefined')
            return null;
        if (!this.worker) {
            this.worker = new Worker(new URL('../algorithms/obfuscation.worker.ts', import.meta.url), { type: 'module' });
            this.worker.onmessage = (event) => this.handleMessage(event.data);
            this.worker.onerror = (event) => {
                for (const pending of this.pending.values()) {
                    clearTimeout(pending.timeoutId);
                    pending.reject(event.message || 'Worker execution failed');
                }
                this.pending.clear();
                this.worker?.terminate();
                this.worker = null;
            };
        }
        return this.worker;
    }
    request(payload, timeoutMs = 30000) {
        const worker = this.ensureWorker();
        if (!worker)
            return null;
        const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
        return new Promise((resolve, reject) => {
            const timeoutId = setTimeout(() => {
                this.pending.delete(id);
                reject(new Error('Worker request timed out'));
            }, timeoutMs);
            this.pending.set(id, { resolve: resolve, reject, timeoutId });
            worker.postMessage({ id, ...payload });
        });
    }
    handleMessage(response) {
        const pending = this.pending.get(response.id);
        if (!pending)
            return;
        clearTimeout(pending.timeoutId);
        this.pending.delete(response.id);
        if (response.ok)
            pending.resolve(response.result);
        else
            pending.reject(new Error(response.error || 'Worker request failed'));
    }
    process(input, pipeline) {
        return this.request({ type: 'process', input, pipeline });
    }
    batch(inputs, pipeline) {
        return this.request({ type: 'batch', inputs, pipeline }, 60000);
    }
    decode(input, plugins) {
        return this.request({ type: 'decode', input, plugins });
    }
}
export const obfuscationWorkerService = new ObfuscationWorkerService();
