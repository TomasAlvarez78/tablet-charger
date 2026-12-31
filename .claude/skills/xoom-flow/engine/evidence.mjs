// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 engine/evidence.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// Stamps, writes and verifies the evidence agents leave.
//   evidence.mjs stamp  --project <repo> --agent <agent> [--change <name>]   the stamp of the agent's scope
//   evidence.mjs write  --project <repo> --change <name> --agent <agent> --file <report.json> [--task <id>] [--overwrite-md]
//   evidence.mjs verify --project <repo> --change <name>
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, renameSync, statSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { WorkflowError } from '../lib/workflow.mjs';
import { loadContext } from './context.mjs';
import { freshness, scopeStamp } from './stamp.mjs';

const REQUIRED = ['agent', 'changeId', 'generatedAt', 'git', 'status', 'summary'];
const STATUS = ['pass', 'warn', 'fail', 'blocked'];

export function validate(t, r) {
  const errs = REQUIRED.filter((k) => r[k] === undefined).map((field) => t('ev.missingField', { field }));
  if (r.status && !STATUS.includes(r.status)) errs.push(t('ev.badStatus', { status: r.status }));
  if (r.agent && !/^[a-z0-9-]+$/.test(r.agent)) errs.push(t('ev.agentKebab'));
  for (const f of r.findings || []) if (!f.severity || !f.description) errs.push(t('ev.findingFields'));
  return errs;
}

function toMd(t, r) {
  const L = [`# ${r.agent} — ${r.changeId}`, '', `- ${t('md.date')}: ${r.generatedAt}`,
    `- ${t('md.commit')}: \`${r.git.head ?? t('md.noCommits')}\` (${r.git.branch ?? '-'})${r.git.dirty ? t('md.dirty') : ''}`,
    `- ${t('md.status')}: **${r.status}**`, '', `## ${t('md.summary')}`, r.summary, ''];
  if (r.findings?.length) {
    L.push(`## ${t('md.findings')}`, '', t('md.table'), '|---|---|---|---|');
    r.findings.forEach((f) => L.push(`| ${f.severity} | ${f.file ?? '-'}${f.line ? ':' + f.line : ''} | ${f.description} | ${f.recommendation ?? ''} |`));
    L.push('');
  }
  if (r.commands?.length) {
    L.push(`## ${t('md.commands')}`, '');
    r.commands.forEach((c) => L.push(`- \`${c.cmd}\` → exit ${c.exitCode}${c.durationMs ? ` (${c.durationMs} ms)` : ''}`));
    L.push('');
  }
  for (const k of ['openQuestions', 'nextSteps', 'artifacts']) if (r[k]?.length) L.push(`## ${t(`md.${k}`)}`, '', ...r[k].map((x) => `- ${x}`), '');
  return L.join('\n');
}

/** Where a change's evidence goes: runs/<change>/, or runs/<change>/task-<id>/ for a per-task phase. */
export const runDir = (ctx, change, task) => join(ctx.stateDir, 'runs', change, ...(task ? [`task-${task}`] : []));

// Evidence is never deleted: the one being replaced goes to history/, under a name that is unique and valid on every
// system. Its .md is copied, not moved, because an agent may have written the new .md before calling write.
function keepPrevious(dir, agent) {
  const json = join(dir, `${agent}.json`);
  if (!existsSync(json)) return;
  let at;
  try { at = JSON.parse(readFileSync(json, 'utf8')).generatedAt; } catch { /* unreadable: use the file's time */ }
  if (typeof at !== 'string') at = statSync(json).mtime.toISOString();
  const history = join(dir, 'history');
  mkdirSync(history, { recursive: true });
  const base = `${agent}.${at.replace(/[:.]/g, '-')}`;
  let name = base;
  for (let n = 2; existsSync(join(history, `${name}.json`)); n++) name = `${base}.${n}`;
  renameSync(json, join(history, `${name}.json`));
  if (existsSync(join(dir, `${agent}.md`))) copyFileSync(join(dir, `${agent}.md`), join(history, `${name}.md`));
}

/**
 * Stamps a report and writes it as an agent's evidence, keeping the one it replaces. Returns the problems that make
 * it invalid, and writes nothing then.
 */
export function writeEvidence(ctx, { change, agent, report, task, overwriteMd = false }) {
  const r = { ...report, agent, changeId: change, generatedAt: new Date().toISOString(), git: scopeStamp(ctx, agent, change), ...(task ? { task } : {}) };
  const errors = validate(ctx.t, r);
  if (errors.length) return { errors };
  const dir = runDir(ctx, change, task);
  mkdirSync(dir, { recursive: true });
  keepPrevious(dir, agent);
  writeFileSync(join(dir, `${agent}.json`), JSON.stringify(r, null, 2));
  if (!existsSync(join(dir, `${agent}.md`)) || overwriteMd) writeFileSync(join(dir, `${agent}.md`), toMd(ctx.t, r) + '\n');
  return { errors, path: join(dir, agent) };
}

function readRows(ctx, dir, task) {
  const rows = [];
  for (const f of readdirSync(dir).filter((x) => x.endsWith('.json'))) {
    let r;
    try { r = JSON.parse(readFileSync(join(dir, f), 'utf8')); } catch { rows.push({ file: f, ...(task ? { task } : {}), valid: false, errors: [ctx.t('ev.badJson')] }); continue; }
    // a helper file (a tool's output): no agent, or marked auxiliary
    if (!r.agent || r.auxiliary === true) { rows.push({ file: f, auxiliary: true }); continue; }
    const errors = validate(ctx.t, r);
    rows.push({ file: f, ...(task ? { task } : {}), agent: r.agent, status: r.status, generatedAt: r.generatedAt, valid: errors.length === 0, errors, evidence: r });
  }
  return rows;
}

/** Every evidence of a change, with `superseded` on task folders other than the latest one. */
export function verifyChange(ctx, change) {
  const dir = runDir(ctx, change);
  const rows = readRows(ctx, dir);
  const tasks = readdirSync(dir, { withFileTypes: true }).filter((d) => d.isDirectory() && d.name.startsWith('task-'))
    .sort((a, b) => a.name.localeCompare(b.name))
    .map((d) => ({ task: d.name.slice(5), rows: readRows(ctx, join(dir, d.name), d.name.slice(5)) }));
  // The latest task is the one whose evidence was written last; earlier tasks' files are expected to change since
  const newest = (x) => x.rows.reduce((m, r) => (r.generatedAt > m ? r.generatedAt : m), '');
  const latest = tasks.reduce((best, x) => (!best || newest(x) > newest(best) ? x : best), null);
  for (const x of tasks) for (const r of x.rows) { if (x !== latest && !r.auxiliary) r.superseded = true; rows.push(r); }
  for (const r of rows) {
    if (r.auxiliary || !r.evidence) continue;
    if (!r.superseded) {
      const fr = freshness(ctx, r.evidence);
      r.stale = fr.stale;
      if (fr.stale) Object.assign(r, { staleReason: fr.reason, changedInScope: fr.changed });
    }
    delete r.evidence;
  }
  return rows;
}

export async function run(argv, { workflow }) {
  const [cmd, ...rest] = argv;
  const opt = (n) => { const i = rest.indexOf(n); return i >= 0 ? rest[i + 1] : undefined; };
  let ctx;
  try {
    ctx = await loadContext({ workflow, project: opt('--project') || process.cwd() });
  } catch (e) {
    if (!(e instanceof WorkflowError)) throw e;
    console.error(e.message);
    process.exit(2);
  }
  const { t } = ctx;

  if (cmd === 'stamp') {
    const { fileHashes, ...st } = scopeStamp(ctx, opt('--agent') || '', opt('--change'));
    console.log(JSON.stringify({ ...st, files: Object.keys(fileHashes).length }, null, 2));
    process.exit(0);
  }

  if (cmd === 'write') {
    const change = opt('--change'), agent = opt('--agent'), file = opt('--file'), task = opt('--task');
    if (!change || !agent || !file) { console.error(t('ev.writeUsage')); process.exit(2); }
    const report = JSON.parse(readFileSync(file, 'utf8'));
    const { errors, path } = writeEvidence(ctx, { change, agent, report, task, overwriteMd: rest.includes('--overwrite-md') });
    if (errors.length) { console.error(t('ev.invalid', { errors: errors.join('; ') })); process.exit(1); }
    console.log(t('ev.written', { path }));
    process.exit(0);
  }

  if (cmd === 'verify') {
    const change = opt('--change');
    const dir = runDir(ctx, change || '');
    if (!change || !existsSync(dir)) { console.error(t('ev.noDir', { dir })); process.exit(2); }
    const rows = verifyChange(ctx, change);
    const bad = rows.filter((x) => !x.auxiliary && (!x.valid || x.stale));
    console.log(JSON.stringify({ change, evidences: rows, ok: bad.length === 0 }, null, 2));
    process.exit(bad.length ? 1 : 0);
  }

  console.error(t('ev.usage'));
  process.exit(2);
}
