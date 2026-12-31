// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 engine/context.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// What every command needs before it runs: the pack's flow (or the project's own), the project's profile with its
// values filled in, the pack's hooks and the path variables.
import { existsSync, readFileSync } from 'node:fs';
import { dirname, join, resolve as resolvePath } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { loadWorkflow, WorkflowError } from '../lib/workflow.mjs';
import { messages } from './messages.mjs';

const readJson = (file) => {
  try {
    return JSON.parse(readFileSync(file, 'utf8'));
  } catch (e) {
    throw new WorkflowError([`${file}: can't be read as JSON (${e.message})`]);
  }
};
const toPath = (f) => (f instanceof URL || String(f).startsWith('file:') ? fileURLToPath(f) : resolvePath(String(f)));
const isObject = (v) => v !== null && typeof v === 'object' && !Array.isArray(v);
const profileGet = (profile, dotted) => dotted.split('.').reduce((o, k) => (isObject(o) && Object.hasOwn(o, k) ? o[k] : undefined), profile);

// The fields that may come from the profile (see the workflow-format spec), each with the profile's value or its
// default. The file was checked already, so only those fields can hold { profile, default }.
function fill(file, profile) {
  const value = (v) => {
    if (!(isObject(v) && typeof v.profile === 'string')) return v;
    const found = profileGet(profile, v.profile);
    // No field takes an object, and one shaped like { profile, default } would pass the check unresolved
    if (isObject(found)) throw new WorkflowError([`\`${v.profile}\` in the profile must be a plain value, not an object`]);
    return found ?? v.default;
  };
  const out = { ...file };
  for (const key of ['baseBranch', 'protectedBranches']) if (Object.hasOwn(file, key)) out[key] = value(file[key]);
  if (isObject(file.paths)) out.paths = Object.fromEntries(Object.entries(file.paths).map(([k, v]) => [k, value(v)]));
  const phase = (p) => {
    const q = { ...p };
    if (Object.hasOwn(p, 'maxMinutes')) q.maxMinutes = value(p.maxMinutes);
    if (isObject(p.evidenceIf?.profile)) {
      q.evidenceIf = { ...p.evidenceIf, profile: Object.fromEntries(Object.entries(p.evidenceIf.profile).map(([k, v]) => [k, value(v)])) };
    }
    if (Array.isArray(p.phases)) q.phases = p.phases.map(phase);
    return q;
  };
  out.phases = file.phases.map(phase);
  return out;
}

/**
 * Loads the flow for a project. `workflow` is the pack's workflow.json (path or URL), `project` the repository.
 * Throws a WorkflowError when the flow, the project's override or a value of its profile can't be used.
 */
export async function loadContext({ workflow, project = process.cwd() }) {
  const flowFile = toPath(workflow);
  const packDir = dirname(flowFile);
  project = resolvePath(project);
  let file = readJson(flowFile);
  const pack = loadWorkflow(file);
  let checked = pack;

  const overrideFile = join(project, pack.stateDir, 'workflow.json');
  const overridden = existsSync(overrideFile);
  if (overridden) {
    const own = readJson(overrideFile);
    if (!isObject(own)) throw new WorkflowError([`${overrideFile}: must hold an object`]);
    if (Object.hasOwn(own, 'hooks')) {
      throw new WorkflowError([`${overrideFile}: \`hooks\` comes from the pack; a project's workflow.json can't set it`]);
    }
    file = pack.hooks ? { ...own, hooks: pack.hooks } : own;
    checked = withSource(overrideFile, () => loadWorkflow(file));
    if (checked.stateDir !== pack.stateDir) {
      throw new WorkflowError([`${overrideFile}: \`stateDir\` must stay "${pack.stateDir}", the folder this file is in`]);
    }
  }

  const stateDir = join(project, pack.stateDir);
  const profileFile = join(stateDir, checked.profile);
  const profile = existsSync(profileFile) ? readJson(profileFile) : {};
  if (!isObject(profile)) throw new WorkflowError([`${profileFile}: must hold an object`]);
  // Checked again with the values filled in, as if the pack had written them; main and master are added back here
  const wf = withSource(`${profileFile} (with its values)`, () => loadWorkflow(fill(file, profile)));

  let normalizeVersion = (name, text) => text;
  if (wf.hooks) {
    const hooksFile = join(packDir, wf.hooks);
    let hooks;
    try {
      hooks = await import(pathToFileURL(hooksFile).href);
    } catch (e) {
      throw new WorkflowError([`${hooksFile}: the pack's hooks can't be loaded (${e.message})`]);
    }
    if (typeof hooks.normalizeVersion !== 'function') {
      throw new WorkflowError([`${hooksFile}: must export a \`normalizeVersion(file, text, profile)\` function`]);
    }
    normalizeVersion = (name, text) => hooks.normalizeVersion(name, text, profile);
  }

  /** The pattern with {changeId} and the path variables filled in. */
  const expand = (pattern, { changeId = '' } = {}) =>
    pattern.replace(/\{([A-Za-z0-9_-]+)\}/g, (all, name) => (name === 'changeId' ? changeId : Object.hasOwn(wf.paths, name) ? wf.paths[name] : all));

  return { wf, project, stateDir, flowFile, packDir, overridden, profile, normalizeVersion, expand, t: messages(wf.language) };
}

function withSource(source, load) {
  try {
    return load();
  } catch (e) {
    if (e instanceof WorkflowError) throw new WorkflowError(e.errors.map((m) => `${source}: ${m}`));
    throw e;
  }
}
