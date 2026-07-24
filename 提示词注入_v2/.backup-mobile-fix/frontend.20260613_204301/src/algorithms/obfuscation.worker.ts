import { obfuscationEngine, registerAllPlugins } from './index';
import type { PipelineConfig } from '@types/obfuscation';

registerAllPlugins();

type WorkerRequest =
  | { id: string; type: 'process'; input: string; pipeline: PipelineConfig }
  | { id: string; type: 'batch'; inputs: string[]; pipeline: PipelineConfig }
  | { id: string; type: 'decode'; input: string; plugins: string[] };

self.onmessage = async (event: MessageEvent<WorkerRequest>) => {
  const request = event.data;
  try {
    if (request.type === 'process') {
      const result = await obfuscationEngine.process(request.input, request.pipeline);
      self.postMessage({ id: request.id, ok: true, result });
      return;
    }

    if (request.type === 'batch') {
      const result = await obfuscationEngine.batchProcess(request.inputs, request.pipeline);
      self.postMessage({ id: request.id, ok: true, result });
      return;
    }

    let current = request.input;
    for (const pluginId of [...request.plugins].reverse()) {
      const plugin = obfuscationEngine.getPlugin(pluginId);
      if (plugin?.decode) current = plugin.decode(current);
    }
    self.postMessage({ id: request.id, ok: true, result: current });
  } catch (error) {
    self.postMessage({
      id: request.id,
      ok: false,
      error: error instanceof Error ? error.message : String(error)
    });
  }
};
