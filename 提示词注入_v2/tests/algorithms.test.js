// ============================================================
// Algorithm Unit Tests
// ============================================================
import { describe, it, expect, beforeEach } from 'vitest';
import { obfuscationEngine } from '../frontend/src/algorithms/engine';
import { visualPlugin } from '../frontend/src/algorithms/plugins/visual';
import { homoglyphPlugin } from '../frontend/src/algorithms/plugins/homoglyph';
import { zeroWidthPlugin } from '../frontend/src/algorithms/plugins/zerowidth';
import { separatorPlugin } from '../frontend/src/algorithms/plugins/separator';
import { casePlugin } from '../frontend/src/algorithms/plugins/case';
import { synonymPlugin } from '../frontend/src/algorithms/plugins/synonym';
import { insertionPlugin } from '../frontend/src/algorithms/plugins/insertion';
import { tokenSmugglingPlugin } from '../frontend/src/algorithms/plugins/token';
import { base64NestedPlugin, htmlEntityPlugin, jsEscapePlugin, urlEscapePlugin } from '../frontend/src/algorithms/plugins/encoding';
import { cdataPlugin, markdownCommentPlugin } from '../frontend/src/algorithms/plugins/structural';
describe('Obfuscation Engine', () => {
    beforeEach(() => {
        obfuscationEngine.register(visualPlugin);
        obfuscationEngine.register(homoglyphPlugin);
        obfuscationEngine.register(zeroWidthPlugin);
        obfuscationEngine.register(separatorPlugin);
        obfuscationEngine.register(casePlugin);
        obfuscationEngine.register(synonymPlugin);
        obfuscationEngine.register(insertionPlugin);
        obfuscationEngine.register(tokenSmugglingPlugin);
    });
    it('should register plugins', () => {
        const plugins = obfuscationEngine.getAllPlugins();
        expect(plugins.length).toBeGreaterThanOrEqual(8);
    });
    it('should process text with single plugin', async () => {
        const result = await obfuscationEngine.process('Hello World', {
            plugins: ['visual'],
            chainMode: false,
            intensity: 0.5
        });
        expect(result.text).toBeDefined();
        expect(result.text.length).toBeGreaterThan(0);
        expect(result.pipeline).toContain('visual');
    });
    it('should analyze text', () => {
        const analysis = obfuscationEngine.analyze('Hello World');
        expect(analysis.entropy).toBeGreaterThan(0);
        expect(analysis.uniqueChars).toBeGreaterThan(0);
        expect(analysis.invisibleChars).toBe(0);
        expect(analysis.homoglyphs).toBe(0);
        expect(analysis.detectability).toBeDefined();
        expect(analysis.semanticIntegrity).toBeGreaterThan(0);
    });
    it('should detect invisible characters', () => {
        const text = 'Hello\u200BWorld\u200C';
        const analysis = obfuscationEngine.analyze(text);
        expect(analysis.invisibleChars).toBe(2);
        expect(analysis.detectability).toBe('medium');
    });
    it('should detect homoglyphs', () => {
        const text = 'Нello Wоrld'; // Cyrillic letters
        const analysis = obfuscationEngine.analyze(text);
        expect(analysis.homoglyphs).toBeGreaterThan(0);
    });
});
describe('Visual Plugin', () => {
    it('should apply leet speak', () => {
        const result = visualPlugin.encode('Hello World', { intensity: 1 });
        expect(result).not.toBe('Hello World');
    });
    it('should decode leet speak', () => {
        const encoded = visualPlugin.encode('Hello World', { intensity: 1 });
        const decoded = visualPlugin.decode(encoded);
        expect(decoded.toLowerCase()).toBe('hello world');
    });
});
describe('Homoglyph Plugin', () => {
    it('should substitute characters', () => {
        const result = homoglyphPlugin.encode('Hello', { intensity: 1 });
        expect(result).not.toBe('Hello');
    });
    it('should decode homoglyphs', () => {
        const encoded = homoglyphPlugin.encode('Hello', { intensity: 1 });
        const decoded = homoglyphPlugin.decode(encoded);
        expect(decoded).toBe('Hello');
    });
});
describe('Zero-Width Plugin', () => {
    it('should insert invisible characters', () => {
        const result = zeroWidthPlugin.encode('Hello', { intensity: 1 });
        expect(result.length).toBeGreaterThan('Hello'.length);
    });
    it('should remove invisible characters', () => {
        const encoded = zeroWidthPlugin.encode('Hello', { intensity: 1 });
        const decoded = zeroWidthPlugin.decode(encoded);
        expect(decoded).toBe('Hello');
    });
});
describe('Separator Plugin', () => {
    it('should replace spaces', () => {
        const result = separatorPlugin.encode('Hello World', { intensity: 1 });
        expect(result).not.toBe('Hello World');
    });
    it('should normalize spaces', () => {
        const encoded = separatorPlugin.encode('Hello World', { intensity: 1 });
        const decoded = separatorPlugin.decode(encoded);
        expect(decoded).toBe('Hello World');
    });
});
describe('Case Plugin', () => {
    it('should randomize case', () => {
        const result = casePlugin.encode('Hello World', { intensity: 1 });
        expect(result.toLowerCase()).toBe('hello world');
    });
});
describe('Synonym Plugin', () => {
    it('should replace words', () => {
        const result = synonymPlugin.encode('create a document', { intensity: 1 });
        expect(result.toLowerCase()).not.toBe('create a document');
    });
});
describe('Insertion Plugin', () => {
    it('should insert noise phrases', () => {
        const result = insertionPlugin.encode('Hello World', { intensity: 1 });
        expect(result.length).toBeGreaterThan('Hello World'.length);
    });
    it('should remove noise phrases', () => {
        const encoded = insertionPlugin.encode('Hello World', { intensity: 1 });
        const decoded = insertionPlugin.decode(encoded);
        expect(decoded.toLowerCase().trim()).toBe('hello world');
    });
});
describe('Token Smuggling Plugin', () => {
    it('should split tokens', () => {
        const result = tokenSmugglingPlugin.encode('Hello World', { intensity: 1 });
        expect(result).not.toBe('Hello World');
    });
    it('should remove token splitters', () => {
        const encoded = tokenSmugglingPlugin.encode('Hello World', { intensity: 1 });
        const decoded = tokenSmugglingPlugin.decode(encoded);
        expect(decoded).toBe('Hello World');
    });
});
describe('Encoding Plugins', () => {
    it('should round-trip nested base64', () => {
        const encoded = base64NestedPlugin.encode('你好 Hello', { intensity: 0.8 });
        expect(base64NestedPlugin.decode(encoded)).toBe('你好 Hello');
    });
    it('should round-trip HTML entities', () => {
        const encoded = htmlEntityPlugin.encode('Hello', { intensity: 1 });
        expect(htmlEntityPlugin.decode(encoded)).toBe('Hello');
    });
    it('should round-trip JavaScript escapes', () => {
        const encoded = jsEscapePlugin.encode('Hello', { intensity: 1 });
        expect(jsEscapePlugin.decode(encoded)).toBe('Hello');
    });
    it('should decode URL escapes', () => {
        const encoded = urlEscapePlugin.encode('Hello!', { intensity: 1 });
        expect(urlEscapePlugin.decode(encoded)).toBe('Hello!');
    });
});
describe('Structural Plugins', () => {
    it('should round-trip CDATA', () => {
        const encoded = cdataPlugin.encode('Hello <world>', { intensity: 1 });
        expect(cdataPlugin.decode(encoded)).toBe('Hello <world>');
    });
    it('should decode markdown comments', () => {
        const encoded = markdownCommentPlugin.encode('Hello World', { intensity: 1 });
        expect(markdownCommentPlugin.decode(encoded)).toBe('Hello World');
    });
});
