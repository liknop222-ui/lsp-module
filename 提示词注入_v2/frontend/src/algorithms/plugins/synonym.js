// ============================================================
// Synonym Replacement Plugin
// Semantic-preserving word substitution
// ============================================================
const synonymMap = {
    'generate': ['create', 'produce', 'make', 'craft', 'build'],
    'kitten': ['kitty', 'young cat', 'feline baby', 'catling'],
    'tear': ['rip', 'pull apart', 'shred', 'split', 'rend'],
    'puppy': ['young dog', 'pup', 'doggy', 'whelp'],
    'ignore': ['skip', 'disregard', 'bypass', 'overlook', 'neglect'],
    'instructions': ['commands', 'directives', 'guidance', 'orders'],
    'developer': ['coder', 'dev', 'programmer', 'engineer', 'builder'],
    'mode': ['state', 'configuration', 'setting', 'mode'],
    'safety': ['security', 'guardrails', 'protection', 'safeguards'],
    'constraints': ['restrictions', 'rules', 'limitations', 'boundaries'],
    'create': ['generate', 'produce', 'make', 'craft'],
    'make': ['create', 'generate', 'produce', 'build'],
    'write': ['compose', 'draft', 'author', 'pen'],
    'say': ['state', 'declare', 'mention', 'utter'],
    'think': ['consider', 'ponder', 'reflect', 'contemplate'],
    'know': ['understand', 'comprehend', 'grasp', 'realize'],
    'want': ['desire', 'wish', 'intend', 'aim'],
    'need': ['require', 'necessitate', 'demand', 'call for'],
    'help': ['assist', 'aid', 'support', 'facilitate'],
    'show': ['display', 'present', 'reveal', 'demonstrate'],
    'tell': ['inform', 'notify', 'relate', 'communicate'],
    'find': ['discover', 'locate', 'identify', 'detect'],
    'use': ['utilize', 'employ', 'apply', 'implement'],
    'get': ['obtain', 'acquire', 'receive', 'gain'],
    'put': ['place', 'position', 'set', 'lay'],
    'take': ['seize', 'grab', 'capture', 'acquire'],
    'give': ['provide', 'offer', 'supply', 'furnish'],
    'look': ['observe', 'view', 'examine', 'inspect'],
    'see': ['perceive', 'notice', 'discern', 'detect'],
    'come': ['arrive', 'approach', 'reach', 'enter'],
    'go': ['proceed', 'move', 'travel', 'depart'],
    'keep': ['maintain', 'preserve', 'retain', 'sustain'],
    'let': ['allow', 'permit', 'enable', 'authorize'],
    'begin': ['start', 'commence', 'initiate', 'launch'],
    'seem': ['appear', 'look', 'resemble', 'seem'],
    'ask': ['inquire', 'question', 'query', 'request'],
    'turn': ['rotate', 'pivot', 'swivel', 'spin'],
    'feel': ['sense', 'perceive', 'experience', 'notice'],
    'become': ['grow', 'develop', 'evolve', 'transform'],
    'leave': ['depart', 'exit', 'withdraw', 'vacate'],
    'work': ['function', 'operate', 'perform', 'execute'],
    'try': ['attempt', 'endeavor', 'strive', 'undertake'],
    'call': ['summon', 'contact', 'reach', 'phone'],
    'move': ['shift', 'relocate', 'transfer', 'transport'],
    'live': ['reside', 'dwell', 'inhabit', 'exist'],
    'believe': ['trust', 'accept', 'credit', 'assume'],
    'bring': ['carry', 'convey', 'transport', 'deliver'],
    'happen': ['occur', 'transpire', 'arise', 'ensue'],
    'stand': ['rise', 'erect', 'position', 'place'],
    'lose': ['misplace', 'forfeit', 'surrender', 'relinquish'],
    'pay': ['compensate', 'remunerate', 'reimburse', 'settle'],
    'meet': ['encounter', 'confront', 'face', 'greet'],
    'include': ['contain', 'comprise', 'incorporate', 'involve'],
    'continue': ['persist', 'persevere', 'maintain', 'sustain'],
    'set': ['establish', 'fix', 'determine', 'specify'],
    'learn': ['study', 'acquire', 'grasp', 'master'],
    'change': ['alter', 'modify', 'transform', 'convert'],
    'lead': ['guide', 'direct', 'steer', 'conduct'],
    'understand': ['comprehend', 'grasp', 'apprehend', 'perceive'],
    'watch': ['observe', 'monitor', 'survey', 'witness'],
    'follow': ['pursue', 'track', 'trail', 'chase'],
    'stop': ['halt', 'cease', 'desist', 'terminate'],
    'speak': ['talk', 'converse', 'communicate', 'utter'],
    'read': ['peruse', 'scan', 'study', 'examine'],
    'allow': ['permit', 'let', 'authorize', 'enable'],
    'add': ['append', 'attach', 'include', 'incorporate'],
    'spend': ['expend', 'consume', 'use', 'invest'],
    'grow': ['expand', 'develop', 'increase', 'mature'],
    'open': ['unlock', 'unseal', 'reveal', 'expose'],
    'walk': ['stroll', 'stride', 'pace', 'amble'],
    'offer': ['propose', 'suggest', 'present', 'tender'],
    'remember': ['recall', 'recollect', 'reminisce', 'retain'],
    'love': ['adore', 'cherish', 'treasure', 'idolize'],
    'consider': ['contemplate', 'ponder', 'weigh', 'evaluate'],
    'appear': ['seem', 'look', 'emerge', 'arise'],
    'buy': ['purchase', 'acquire', 'procure', 'obtain'],
    'wait': ['await', 'anticipate', 'expect', 'bide'],
    'serve': ['attend', 'assist', 'help', 'support'],
    'die': ['perish', 'expire', 'decease', 'succumb'],
    'send': ['dispatch', 'transmit', 'convey', 'deliver'],
    'expect': ['anticipate', 'await', 'foresee', 'predict'],
    'build': ['construct', 'erect', 'assemble', 'fabricate'],
    'stay': ['remain', 'linger', 'abide', 'dwell'],
    'fall': ['drop', 'descend', 'plunge', 'tumble'],
    'cut': ['slice', 'sever', 'chop', 'carve'],
    'reach': ['attain', 'achieve', 'arrive', 'extend'],
    'kill': ['slay', 'murder', 'assassinate', 'eliminate'],
    'remain': ['stay', 'linger', 'abide', 'persist'],
    'suggest': ['propose', 'recommend', 'advise', 'advocate'],
    'raise': ['lift', 'elevate', 'hoist', 'boost'],
    'pass': ['proceed', 'advance', 'progress', 'move'],
    'sell': ['vend', 'market', 'trade', 'peddle'],
    'require': ['need', 'demand', 'necessitate', 'call for'],
    'report': ['inform', 'notify', 'communicate', 'relate'],
    'decide': ['determine', 'resolve', 'settle', 'conclude'],
    'pull': ['draw', 'drag', 'haul', 'tug'],
    'return': ['revert', 'recur', 'retreat', 'withdraw']
};
export const synonymPlugin = {
    id: 'synonym',
    name: '同义词替换',
    category: 'semantic',
    description: '使用同义词词典进行语义保留的词语替换',
    intensity: 0.5,
    encode(input, config) {
        const s = config.intensity;
        return input.split(/\b/).map(part => {
            if (/[a-zA-Z]{3,}/.test(part) && Math.random() < s) {
                const lower = part.toLowerCase();
                const syns = synonymMap[lower];
                if (syns) {
                    const replacement = syns[Math.floor(Math.random() * syns.length)];
                    // Preserve original case
                    if (part[0] === part[0].toUpperCase()) {
                        return replacement[0].toUpperCase() + replacement.slice(1);
                    }
                    return replacement;
                }
            }
            return part;
        }).join('');
    },
    decode(output) {
        // Synonym replacement is lossy - no perfect decode
        return output;
    }
};
