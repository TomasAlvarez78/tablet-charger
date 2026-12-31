// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 engine/stamp.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// Stamps of evidence, by agent scope. Evidence goes stale only when the CONTENT of the files in its agent's scope
// changes (`evidenceScopes`): commits, files outside the scope, version bumps and ticked tasks don't make it stale.
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { withoutMarks } from '../lib/tasks.mjs';

export const sha = (s) => createHash('sha256').update(s).digest('hex').slice(0, 16);

/** git in the project folder: its output, trimmed, or null when it fails. */
export const gitIn = (project) => (...args) => {
  const r = spawnSync('git', args, { cwd: project, encoding: 'utf8', maxBuffer: 64 * 1024 * 1024 });
  return r.status === 0 ? r.stdout.trim() : null;
};

/** A glob as a regular expression: * stays inside a folder, ** crosses folders, and a/**\/b matches a/b too. */
export function globRe(glob) {
  return new RegExp('^' + glob.split('**/').map((part) => part.split('**')
    .map((s) => s.replace(/[.+^${}()|[\]\\]/g, '\\$&').replace(/\*/g, '[^/]*')).join('.*')).join('(?:.*/)?') + '$');
}
export const matchesAny = (globs, file) => globs.some((g) => globRe(g).test(file));

// The engine's own records: never part of a scope, a stamp or a change.
const ownFolders = (ctx) => [`${ctx.wf.stateDir}/runs/`, `${ctx.wf.stateDir}/governance/`];
export const isOwnFile = (ctx, file) => ownFolders(ctx).some((dir) => file.startsWith(dir));
const excludeOwn = (ctx) => ownFolders(ctx).map((dir) => `:(exclude)${dir.slice(0, -1)}`);

/** The files whose version the pack's hook masks: `freeze.versionOnly`, with the path variables filled in. */
export const versionFiles = (ctx) => ctx.wf.freeze.versionOnly.map((f) => ctx.expand(f));

export function scopeFor(ctx, agent, changeId) {
  const own = Object.hasOwn(ctx.wf.evidenceScopes.agents, agent);
  const globs = (own ? ctx.wf.evidenceScopes.agents[agent] : ctx.wf.evidenceScopes.default).map((g) => ctx.expand(g, { changeId }));
  return { name: own ? agent : '*', globs };
}

export function trackedFiles(ctx) {
  const list = (gitIn(ctx.project)('ls-files', '-co', '--exclude-standard') || '').split('\n').filter(Boolean);
  return [...new Set(list)].filter((f) => !isOwnFile(ctx, f) && existsSync(join(ctx.project, f))).sort();
}

export function fileHashes(ctx, files, { ignoreVersion = true, changeId } = {}) {
  const masked = new Set(ignoreVersion ? versionFiles(ctx) : []);
  const tasksFile = `openspec/changes/${changeId}/tasks.md`;
  const out = {};
  for (const f of files) {
    let bytes;
    try { bytes = readFileSync(join(ctx.project, f)); } catch { continue; }
    if (f === tasksFile) out[f] = sha(withoutMarks(bytes.toString('utf8')));
    else out[f] = sha(masked.has(f) ? ctx.normalizeVersion(f, bytes.toString('utf8')) : bytes);
  }
  return out;
}

/** An agent's stamp: a hash of the content of each file in its scope. */
export function scopeStamp(ctx, agent, changeId) {
  const g = gitIn(ctx.project);
  const scope = scopeFor(ctx, agent, changeId);
  const res = scope.globs.map(globRe);
  const files = trackedFiles(ctx).filter((f) => res.some((r) => r.test(f)));
  // An agent that checks the version itself must see it change
  const hashes = fileHashes(ctx, files, { ignoreVersion: !ctx.wf.versionSensitive.includes(agent), changeId });
  const scopeHash = sha(Object.entries(hashes).map(([f, h]) => `${f}\0${h}`).join('\n'));
  const status = g('status', '--porcelain', '--', '.', ...excludeOwn(ctx)) ?? '';
  return { head: g('rev-parse', 'HEAD'), branch: g('rev-parse', '--abbrev-ref', 'HEAD'), dirty: status.length > 0,
    scope: scope.name, scopeGlobs: scope.globs, scopeHash, fileHashes: hashes };
}

/** The stamp evidence had before scopes: HEAD and the whole tree. Kept for evidence written that way. */
export function legacyStamp(ctx) {
  const g = gitIn(ctx.project);
  const outside = `:(exclude)${ctx.wf.stateDir}`;
  const head = g('rev-parse', 'HEAD');
  const status = g('status', '--porcelain', '--', '.', outside) ?? '';
  const diff = (g('diff', 'HEAD', '--', '.', outside) ?? '') + '\n' +
    status.split('\n').filter((l) => l.startsWith('??')).map((l) => l.slice(3)).sort()
      .map((f) => { try { return f + readFileSync(join(ctx.project, f), 'utf8'); } catch { return f; } }).join('\n');
  return { head, branch: g('rev-parse', '--abbrev-ref', 'HEAD'), dirty: status.length > 0, diffHash: sha(diff) };
}

/** Is the evidence stale? { stale, changed: files of its scope that changed, reason }. */
export function freshness(ctx, evidence) {
  const eg = evidence.git;
  if (!eg) return { stale: true, changed: [], reason: ctx.t('stamp.none') };
  if (!eg.scope) {
    const now = legacyStamp(ctx);
    return { stale: eg.head !== now.head || eg.diffHash !== now.diffHash, changed: [], reason: ctx.t('stamp.legacy') };
  }
  const now = scopeStamp(ctx, evidence.agent, evidence.changeId);
  if (now.scopeHash === eg.scopeHash) return { stale: false, changed: [] };
  const before = eg.fileHashes || {};
  const after = now.fileHashes;
  const changed = [...new Set([...Object.keys(before), ...Object.keys(after)])].filter((f) => before[f] !== after[f]).sort();
  return { stale: true, changed, reason: ctx.t('stamp.scopeChanged', { scope: eg.scope }) };
}

/** Does a file differ from the base branch, leaving out the project's version? */
export function differsFromBase(ctx, file) {
  const g = gitIn(ctx.project);
  const mb = g('merge-base', 'HEAD', ctx.wf.baseBranch) || g('rev-parse', 'HEAD');
  const before = mb ? g('show', `${mb}:${file}`) : null;
  let now = null;
  try { now = readFileSync(join(ctx.project, file), 'utf8'); } catch { /* deleted */ }
  if (before == null || now == null) return before !== now;
  // git's output comes trimmed, so both sides are
  return ctx.normalizeVersion(file, before).trim() !== ctx.normalizeVersion(file, now).trim();
}
