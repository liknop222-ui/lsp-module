// ============================================================
// Plugin Registry - Central registration for all plugins
// ============================================================

import { obfuscationEngine } from './engine';
import { visualPlugin } from './plugins/visual';
import { homoglyphPlugin } from './plugins/homoglyph';
import { zeroWidthPlugin } from './plugins/zerowidth';
import { tokenSmugglingPlugin } from './plugins/token';
import { separatorPlugin } from './plugins/separator';
import { casePlugin } from './plugins/case';
import { synonymPlugin } from './plugins/synonym';
import { insertionPlugin } from './plugins/insertion';
import {
  base64NestedPlugin,
  urlEscapePlugin,
  htmlEntityPlugin,
  jsEscapePlugin,
  jsonEnvelopePlugin
} from './plugins/encoding';
import {
  markdownCommentPlugin,
  latexTextPlugin,
  cdataPlugin,
  asciiFramePlugin
} from './plugins/structural';

const allPlugins = [
  visualPlugin,
  homoglyphPlugin,
  zeroWidthPlugin,
  tokenSmugglingPlugin,
  separatorPlugin,
  casePlugin,
  synonymPlugin,
  insertionPlugin,
  base64NestedPlugin,
  urlEscapePlugin,
  htmlEntityPlugin,
  jsEscapePlugin,
  jsonEnvelopePlugin,
  markdownCommentPlugin,
  latexTextPlugin,
  cdataPlugin,
  asciiFramePlugin
];

export function registerAllPlugins(): void {
  for (const plugin of allPlugins) {
    if (!obfuscationEngine.getPlugin(plugin.id)) {
      obfuscationEngine.register(plugin);
    }
  }
}

export { allPlugins };

export { obfuscationEngine } from './engine';
export type { ObfuscationPlugin, PluginConfig } from '@types/obfuscation';