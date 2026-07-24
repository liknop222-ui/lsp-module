import type { ObfuscationResult, PipelineConfig } from '@types/obfuscation';

type PendingRequest<T> = {
  resolve: (value: T) => void;
  reject: (reason?: unknown) => void;
  timeoutId: ReturnType<typeof setTimeout>;
};

type WorkerResponse<T> = {
  id: string;
  ok: boolean;
  result?: T;
  error?: string;
};

class ObfuscationWorkerService {
  private worker: Worker | null = null;
  private pending = new Map<string, PendingRequest<unknown>>();

  private ensureWorker(): Worker | null {
    if (typeof Worker === 'undefined') return null;
    if (!this.worker) {
      this.worker = new Worker(new URL('../algorithms/obfuscation.worker.ts', import.meta.url), { type: 'module' });
      this.worker.onmessage = (event: MessageEvent<WorkerResponse<unknown>>) => this.handleMessage(event.data);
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

  private request<T>(payload: object, timeoutMs = 30000): Promise<T> | null {
    const worker = this.ensureWorker();
    if (!worker) return null;

    const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
    return new Promise<T>((resolve, reject) => {
      const timeoutId = setTimeout(() => {
        this.pending.delete(id);
        reject(new Error('Worker request timed out'));
      }, timeoutMs);
      this.pending.set(id, { resolve: resolve as (value: unknown) => void, reject, timeoutId });
      
      // 确保payload是可序列化的
      const serializablePayload = JSON.parse(JSON.stringify(payload));
      worker.postMessage({ id, ...serializablePayload });
    });
  }

  private handleMessage<T>(response: WorkerResponse<T>) {
    const pending = this.pending.get(response.id);
    if (!pending) return;
    clearTimeout(pending.timeoutId);
    this.pending.delete(response.id);
    if (response.ok) pending.resolve(response.result);
    else pending.reject(new Error(response.error || 'Worker request failed'));
  }

  process(input: string, pipeline: PipelineConfig): Promise<ObfuscationResult> | null {
    return this.request<ObfuscationResult>({ type: 'process', input, pipeline });
  }

  batch(inputs: string[], pipeline: PipelineConfig): Promise<ObfuscationResult[]> | null {
    return this.request<ObfuscationResult[]>({ type: 'batch', inputs, pipeline }, 60000);
  }

  decode(input: string, plugins: string[]): Promise<string> | null {
    return this.request<string>({ type: 'decode', input, plugins });
  }
}

export const obfuscationWorkerService = new ObfuscationWorkerService();