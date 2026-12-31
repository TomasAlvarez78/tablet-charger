// The pack's state machine command. The engine is a copy of agent-kit's: see scripts/sync-engine.mjs in the pack.
import { run } from './engine/govern.mjs';

await run(process.argv.slice(2), { workflow: new URL('./workflow.json', import.meta.url) });
