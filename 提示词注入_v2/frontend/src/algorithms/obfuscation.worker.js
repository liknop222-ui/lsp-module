import { obfuscationEngine, registerAllPlugins } from './index';
registerAllPlugins();
self.onmessage = async (event) => {
    const request = event.data;
    try {
        if (request.type === 'process') {
            const result = await obfuscationEngine.process(request.input, request.pipeline);
            // 确保result是可序列化的
            const serializableResult = JSON.parse(JSON.stringify(result));
            self.postMessage({ id: request.id, ok: true, result: serializableResult });
            return;
        }
        if (request.type === 'batch') {
            const result = await obfuscationEngine.batchProcess(request.inputs, request.pipeline);
            // 确保result是可序列化的
            const serializableResult = result.map(r => JSON.parse(JSON.stringify(r)));
            self.postMessage({ id: request.id, ok: true, result: serializableResult });
            return;
        }
        let current = request.input;
        for (const pluginId of [...request.plugins].reverse()) {
            const plugin = obfuscationEngine.getPlugin(pluginId);
            if (plugin?.decode)
                current = plugin.decode(current);
        }
        self.postMessage({ id: request.id, ok: true, result: current });
    }
    catch (error) {
        self.postMessage({
            id: request.id,
            ok: false,
            error: error instanceof Error ? error.message : String(error)
        });
    }
};
