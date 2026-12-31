// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 lib/workflow.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// Reads and checks a pack's workflow.json, so the engine never runs a flow with a mistake in it.
// What a pack can declare is in openspec/specs/workflow-format/spec.md.
import { posix, win32 } from 'node:path';

/** A workflow.json that can't be used. `errors` has one plain message per mistake. */
export class WorkflowError extends Error {
  constructor(errors) {
    super(errors.join('\n'));
    this.name = 'WorkflowError';
    this.errors = errors;
  }
}

/** The rules of AGENTS.md that every flow keeps. The engine checks them before any git action. */
export const FIXED_RULES = Object.freeze({
  gatesAreDecidedByAPerson: true,
  noPush: true,
  noForce: true,
  noHardReset: true,
  noCommitsOnProtectedBranches: true,
  evidenceIsNeverDeleted: true,
});
const ALWAYS_PROTECTED = ['main', 'master'];
/** agy only reads: a throwaway copy, plan mode, sandboxed. No field of workflow.json changes this. */
const AGY_AUDIT = Object.freeze({ tool: 'agy', args: Object.freeze(['--mode', 'plan', '--sandbox']), copy: 'git-archive' });

const KEBAB = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const PHASE_ID = /^[A-Za-z0-9][A-Za-z0-9-]*$/;
const show = (v) => JSON.stringify(v);
const isText = (v) => typeof v === 'string' && v.length > 0;
const isPlainObject = (v) => v !== null && typeof v === 'object' && !Array.isArray(v);
const isTextList = (v) => Array.isArray(v) && v.length > 0 && v.every(isText);

// Each check returns null when the value is fine, or what is allowed.
const oneOf = (...values) => (v) => (values.includes(v) ? null : `must be one of ${values.map(show).join(', ')}`);
const boolean = (v) => (typeof v === 'boolean' ? null : 'must be true or false');
const text = (v) => (isText(v) ? null : 'must be a non-empty string');
const textList = (v) => (isTextList(v) ? null : 'must be a non-empty list of non-empty strings');
const agentName = (v) => (isText(v) && KEBAB.test(v) ? null : 'must be an agent name in kebab-case');
const agentList = (v) => (isTextList(v) && v.every((a) => KEBAB.test(a)) ? null : 'must be a non-empty list of agent names in kebab-case');
const isOutside = (v) => posix.isAbsolute(v) || win32.isAbsolute(v) || /^[A-Za-z]:/.test(v) || v.split(/[\\/]+/).includes('..');
const relativePath = (v) => (!isText(v) ? 'must be a non-empty relative path'
  : isOutside(v) ? 'must be a relative path that stays inside its folder' : null);

// A value the project's profile may set: { "profile": "a.b", "default": <plain value> }. The engine resolves it;
// here only its shape is checked, and its default as a plain value would be.
const PROFILE_PATH = /^[A-Za-z0-9_-]+(?:\.[A-Za-z0-9_-]+)*$/;
const isProfileValue = (v) => isPlainObject(v) && Object.hasOwn(v, 'profile');
const profileValue = (check) => (v) => {
  const extra = Object.keys(v).find((k) => k !== 'profile' && k !== 'default');
  if (extra) return `has unknown field "${extra}"; a profile value is { "profile": "a.b", "default": … }`;
  if (!(typeof v.profile === 'string' && PROFILE_PATH.test(v.profile))) return '`profile` must be a dotted path, like "git.baseBranch"';
  if (!Object.hasOwn(v, 'default')) return 'needs `default`, for when the profile doesn\'t set it';
  const problem = check(v.default);
  return problem ? `\`default\` ${problem}` : null;
};
const orProfile = (check) => (v) => (isProfileValue(v) ? profileValue(check)(v) : check(v));

const VARIABLES = {
  ticket: { default: false, check: boolean },
  sdd: { default: 'openspec', check: oneOf('openspec', 'none') },
  tests: { default: 'after', check: oneOf('first', 'after') },
  unit: { default: 'change', check: oneOf('change', 'task') },
  auditor: {
    default: 'none',
    check: (v) => (v === 'none' || v === 'agy' || (isText(v) && KEBAB.test(v)) ? null : 'must be "none", "agy" or an agent name in kebab-case'),
  },
  checks: { default: [], check: textList },
  maxRetries: { default: 2, check: (v) => (Number.isInteger(v) && v >= 0 ? null : 'must be a whole number of 0 or more') },
  isolation: { default: 'worktree', check: oneOf('worktree', 'branch') },
  language: { default: 'es', check: (v) => (typeof v === 'string' && /^[a-z]{2}$/.test(v) ? null : 'must be a two-letter code like "en"') },
  targets: {
    default: ['claude'],
    check: (v) => (Array.isArray(v) && v.length > 0 && v.every((t) => ['claude', 'copilot'].includes(t)) && new Set(v).size === v.length
      ? null : 'must be a list of "claude" and/or "copilot"'),
  },
};
const WHEN_VARIABLES = ['ticket', 'sdd', 'tests', 'unit', 'auditor'];
const OTHER_FIELDS = ['version', 'name', 'stateDir', 'protectedBranches', 'phases', 'lanes', 'returns', 'close',
  'baseBranch', 'profile', 'paths', 'ignore', 'scopeIgnore', 'evidenceScopes', 'versionSensitive', 'freeze', 'hooks', 'laneOrder'];
const PATH_NAME = /^[A-Za-z][A-Za-z0-9]*$/;
// {name} in a path, wide enough to catch typos like {change_id}; brace globs like *.{js,mjs} have a comma, so they
// never match
const PLACEHOLDER = /\{([A-Za-z0-9_-]+)\}/g;

const PHASE_FIELDS = {
  agent: ['agent', 'steps', 'mode', 'evidence', 'files', 'maxMinutes', 'role', 'evidenceIf', 'filesExceptLanes', 'preCheck', 'onFail', 'checkFrozenSince'],
  gate: ['summaryOf', 'freezesCode', 'maxMinutes'],
  check: ['command', 'maxMinutes', 'preCheck', 'onFail', 'checkFrozenSince'],
  'per-task': ['phases'],
};
const PHASE_CHECKS = {
  agent: (v) => (v === '{auditor}' ? null : agentName(v)),
  steps: (v) => (isTextList(v) && v.every((s) => KEBAB.test(s)) ? null : 'must be a non-empty list of agent names, without {auditor}'),
  mode: text,
  command: text,
  evidence: textList,
  files: textList,
  maxMinutes: orProfile((v) => (Number.isFinite(v) && v > 0 ? null : 'must be a number above 0')),
  summaryOf: textList,
  freezesCode: boolean,
  role: oneOf('test', 'code'),
  evidenceIf: checkEvidenceIf,
  filesExceptLanes: textList,
  preCheck: oneOf('evidence-verify'),
  onFail: oneOf('return', 'stay'),
  checkFrozenSince: text,
};

function checkEvidenceIf(v) {
  if (!isPlainObject(v) || Object.keys(v).length === 0) return 'must be an object with `changed` and/or `profile`';
  for (const [key, map] of Object.entries(v)) {
    if (key !== 'changed' && key !== 'profile') return `has unknown field "${key}"`;
    if (!isPlainObject(map) || Object.keys(map).length === 0) return `\`${key}\` must map evidence names to ${key === 'changed' ? 'lists of files' : 'true, false or profile values'}`;
    for (const [name, value] of Object.entries(map)) {
      const problem = key === 'changed' ? textList(value) : orProfile(boolean)(value);
      if (problem) return `\`${key}.${name}\` ${problem}`;
    }
  }
  return null;
}

/**
 * Checks a workflow (parsed object or JSON text) and returns it with every default filled in.
 * Throws a WorkflowError listing all mistakes at once.
 */
export function loadWorkflow(input) {
  const file = typeof input === 'string' ? JSON.parse(input) : input;
  const errors = [];
  if (!isPlainObject(file)) throw new WorkflowError(['workflow.json must hold an object']);

  for (const key of Object.keys(file)) {
    if (key.startsWith('x-') || Object.hasOwn(VARIABLES, key) || OTHER_FIELDS.includes(key)) continue;
    if (key === 'fixedRules') errors.push('`fixedRules`: the fixed rules belong to the engine; a pack can add gates, not change them');
    else errors.push(`\`${key}\`: unknown field`);
  }
  if (file.version !== 1) errors.push(`\`version\`: must be 1 (got ${show(file.version)})`);
  if (!(isText(file.name) && KEBAB.test(file.name))) errors.push(`\`name\`: must be kebab-case, like "my-pack" (got ${show(file.name)})`);
  else if (file.name === 'skills') errors.push('`name`: "skills" is reserved, because .agents/skills/ holds the OpenSpec skills');

  const wf = { version: 1, name: file.name };
  for (const [key, { default: dflt, check }] of Object.entries(VARIABLES)) {
    if (!Object.hasOwn(file, key)) { wf[key] = structuredClone(dflt); continue; }
    const problem = check(file[key]);
    if (problem) errors.push(`\`${key}\`: ${problem} (got ${show(file[key])})`);
    wf[key] = file[key];
  }
  wf.stateDir = Object.hasOwn(file, 'stateDir') ? checkStateDir(file.stateDir, errors) : `.agents/${file.name}`;
  const branches = file.protectedBranches ?? [];
  const withFixed = (list) => Object.freeze([...new Set([...ALWAYS_PROTECTED, ...(isTextList(list) ? list : [])])]);
  const branchesProblem = Object.hasOwn(file, 'protectedBranches') && orProfile((v) => (isTextList(v) ? null : 'must be a non-empty list of branch names'))(branches);
  if (branchesProblem) errors.push(`\`protectedBranches\`: ${branchesProblem}`);
  // From the profile, main and master are added again once the engine resolves it
  wf.protectedBranches = isProfileValue(branches) ? { profile: branches.profile, default: withFixed(branches.default) } : withFixed(branches);
  checkEngineFields(file, wf, errors);

  wf.phases = checkPhases(file.phases, errors);
  const ids = new Set();
  for (const { id } of allPhases(wf.phases)) {
    if (typeof id !== 'string') continue;
    if (ids.has(id)) errors.push(`phase "${id}": the id is used twice; ids must be unique, inside groups too`);
    ids.add(id);
  }

  wf.lanes = checkLanes(file, wf.phases, errors);

  wf.returns = Object.hasOwn(file, 'returns') ? file.returns : {};
  if (!isPlainObject(wf.returns) || !Object.values(wf.returns).every(isText)) {
    errors.push('`returns`: must be an object from phase id to phase id, like { "audit": "code" }');
    wf.returns = {};
  }
  for (const [from, to] of Object.entries(wf.returns)) {
    for (const id of [from, to]) if (!ids.has(id)) errors.push(`\`returns\`: phase "${id}" doesn't exist`);
  }
  for (const p of allPhases(wf.phases)) {
    for (const id of isTextList(p.summaryOf) ? p.summaryOf : []) if (!ids.has(id)) errors.push(`phase "${p.id}": \`summaryOf\` names phase "${id}", which doesn't exist`);
    if (p.type === 'check' && !Object.hasOwn(p, 'command') && Array.isArray(wf.checks) && wf.checks.length === 0) {
      errors.push(`phase "${p.id}": a check phase needs \`command\`, or \`checks\` with at least one command`);
    }
  }

  wf.laneOrder = checkLaneOrder(file, Object.keys(wf.lanes), errors);
  checkPhaseLinks(wf, errors);
  wf.close = checkClose(file.close ?? null, Object.keys(wf.lanes), errors);
  checkPlaceholders(wf, errors);
  checkUnit(wf, errors);
  if (!errors.length) checkReturns(wf, errors);
  if (wf.sdd === 'none') checkWithoutSdd(wf, errors);
  wf.fixedRules = FIXED_RULES;
  wf.audit = wf.auditor === 'agy' ? AGY_AUDIT : null;
  for (const key of Object.keys(file)) if (key.startsWith('x-')) wf[key] = file[key];

  // Resolving needs a sound file; once it is, every lane is resolved so a mistake in any of them shows now.
  if (!errors.length) for (const lane of Object.keys(wf.lanes)) errors.push(...resolveLane(wf, lane).errors);
  if (errors.length) throw new WorkflowError([...new Set(errors)]);
  return wf;
}

/**
 * The flow of one lane of a loaded workflow: its phases with `when` and `{auditor}` applied, the lane's own
 * `returns` (source phase id to resolved target), and `close`, or null when the lane skips it.
 */
export function resolve(wf, laneName) {
  if (!Object.hasOwn(wf.lanes, laneName)) {
    throw new WorkflowError([`lane "${laneName}" isn't declared; the lanes are: ${Object.keys(wf.lanes).join(', ')}`]);
  }
  const { flow, errors } = resolveLane(wf, laneName);
  if (errors.length) throw new WorkflowError(errors);
  return flow;
}

function resolveLane(wf, name) {
  const errors = [];
  const listed = wf.lanes[name].phases ? new Set(wf.lanes[name].phases) : null;
  const keep = (p) => whenMatches(p.when, wf) && !(p.agent === '{auditor}' && wf.auditor === 'none');
  const apply = (p) => (p.agent === '{auditor}'
    ? { ...p, agent: wf.auditor, evidence: p.evidence.map((e) => (e === '{auditor}' ? wf.auditor : e)) }
    : { ...p });

  const phases = [];
  for (const p of wf.phases) {
    if ((listed && !listed.has(p.id)) || !keep(p)) continue;
    if (p.type !== 'per-task') { phases.push(apply(p)); continue; }
    const inner = p.phases.filter(keep).map(apply);
    if (inner.length) phases.push({ ...p, phases: inner });
    else if (wf.unit === 'task') errors.push(`lane "${name}": per-task phase "${p.id}" has no phases left`);
  }
  const kept = new Set(allPhases(phases).map((p) => p.id));
  for (const p of allPhases(phases)) if (p.summaryOf) p.summaryOf = p.summaryOf.filter((id) => kept.has(id));

  const flat = allPhases(phases);
  if (wf.tests === 'first') {
    const code = flat.findIndex((p) => p.role === 'code');
    if (code >= 0 && !flat.slice(0, code).some((p) => p.role === 'test')) {
      errors.push(`lane "${name}": \`tests\` is "first", but no phase with role "test" comes before phase "${flat[code].id}"`);
    }
  }
  if (wf.sdd === 'none') {
    for (const p of flat) for (const f of p.files ?? []) if (isOpenSpecPath(f)) errors.push(`phase "${p.id}": with \`sdd\` "none" it can't need "${f}"`);
  }

  const returns = {};
  for (const [from, to] of Object.entries(wf.returns)) {
    if (!kept.has(from)) continue;
    const { list } = scopeOf(wf, to);
    const keptHere = list.slice(0, list.indexOf(to) + 1).filter((id) => kept.has(id));
    if (keptHere.length) returns[from] = keptHere.at(-1);
    else errors.push(`lane "${name}": phase "${from}" has no phase left to return to (it returns to "${to}", which this lane drops, and so every phase before it)`);
  }

  const close = wf.close && !(wf.close.exceptLanes ?? []).includes(name) ? wf.close : null;
  return { flow: { lane: name, phases, returns, close }, errors };
}

/** The list a phase id belongs to: the top-level phases, or the phases of its per-task group. */
function scopeOf(wf, id) {
  const group = wf.phases.find((p) => p.type === 'per-task' && p.phases.some((q) => q.id === id));
  return { group: group?.id ?? null, list: (group ? group.phases : wf.phases).map((p) => p.id) };
}

// Checks that hold in every lane: a rejection goes back, and doesn't cross the edge of a per-task group.
function checkReturns(wf, errors) {
  for (const [from, to] of Object.entries(wf.returns)) {
    const source = scopeOf(wf, from);
    const target = scopeOf(wf, to);
    if (source.group !== target.group) {
      errors.push(source.group
        ? `\`returns\`: phase "${from}" is inside per-task phase "${source.group}", so it can only return to a phase of that group, not "${to}"`
        : `\`returns\`: phase "${from}" can't return to "${to}", which is inside per-task phase "${target.group}"; return to "${target.group}"`);
    } else if (source.list.indexOf(to) >= source.list.indexOf(from)) {
      errors.push(`\`returns\`: phase "${from}" can't return to "${to}", which doesn't come before it; a rejection only goes back`);
    }
  }
}

const isOpenSpecPath = (path) => /^openspec(?:\/|$)/.test(posix.normalize(path.replace(/\\/g, '/')));

// Without SDD there is no OpenSpec change: no tasks.md to repeat over, and no openspec/ paths to check.
function checkWithoutSdd(wf, errors) {
  if (wf.unit === 'task') errors.push('`unit` can\'t be "task" when `sdd` is "none": the tasks come from the OpenSpec change');
  for (const key of ['exists', 'absent']) {
    const paths = wf.close?.check?.[key];
    if (Array.isArray(paths)) for (const f of paths) if (isText(f) && isOpenSpecPath(f)) errors.push(`\`close.check.${key}\`: with \`sdd\` "none" it can't name "${f}"`);
  }
}

function whenMatches(when, wf) {
  return Object.entries(when ?? {}).every(([key, value]) => (Array.isArray(value) ? value : [value]).includes(wf[key]));
}

function checkLanes(file, phases, errors) {
  if (!Object.hasOwn(file, 'lanes')) return { default: {} };
  const { lanes } = file;
  if (!isPlainObject(lanes) || Object.keys(lanes).length === 0) {
    errors.push('`lanes`: must have at least one lane, like { "change": {} }');
    return { default: {} };
  }
  const top = new Set(phases.map((p) => p.id));
  const groupOf = new Map(phases.filter((p) => p.type === 'per-task').flatMap((g) => (g.phases ?? []).map((p) => [p.id, g.id])));
  const byId = new Map(allPhases(phases).map((p) => [p.id, p]));
  for (const [name, lane] of Object.entries(lanes)) {
    const label = `lane "${name}"`;
    if (!isPlainObject(lane)) { errors.push(`${label}: must be an object like { "phases": ["code"] }`); continue; }
    for (const key of Object.keys(lane)) if (!['description', 'phases', 'inputs', 'signoffs'].includes(key)) errors.push(`${label}: unknown field "${key}"`);
    if (Object.hasOwn(lane, 'description') && !isText(lane.description)) errors.push(`${label}: \`description\` must be a non-empty string`);
    if (Object.hasOwn(lane, 'inputs') && !(isPlainObject(lane.inputs) && Object.values(lane.inputs).every(isText))) {
      errors.push(`${label}: \`inputs\` must be an object of non-empty strings, like { "bump": "minor" }`);
    }
    if (Object.hasOwn(lane, 'signoffs')) {
      if (!isPlainObject(lane.signoffs) || Object.keys(lane.signoffs).length === 0) errors.push(`${label}: \`signoffs\` must map gates to names, like { "approve": ["consumers"] }`);
      else for (const [id, names] of Object.entries(lane.signoffs)) {
        const p = byId.get(id);
        const inLane = !Array.isArray(lane.phases) || lane.phases.includes(id) || lane.phases.includes(groupOf.get(id));
        if (!p || p.type !== 'gate' || !inLane) errors.push(`${label}: \`signoffs\` names "${id}", which isn't a gate of this lane`);
        if (!(isTextList(names) && names.every((n) => KEBAB.test(n)))) errors.push(`${label}: \`signoffs.${id}\` must be a non-empty list of names in kebab-case`);
      }
    }
    if (!Object.hasOwn(lane, 'phases')) continue;
    if (!isTextList(lane.phases)) { errors.push(`${label}: \`phases\` must be a non-empty list of phase ids`); continue; }
    for (const id of lane.phases) {
      if (groupOf.has(id)) errors.push(`${label}: phase "${id}" is inside per-task phase "${groupOf.get(id)}"; name the group instead`);
      else if (!top.has(id)) errors.push(`${label}: phase "${id}" doesn't exist`);
    }
  }
  return lanes;
}

function checkClose(close, laneNames, errors) {
  if (close === null) return null;
  if (!isPlainObject(close)) { errors.push('`close`: must be an object like { "agent": "planner" }'); return null; }
  for (const key of Object.keys(close)) if (!['agent', 'mode', 'exceptLanes', 'check', 'evidence'].includes(key)) errors.push(`\`close\`: unknown field "${key}"`);
  if (Object.hasOwn(close, 'evidence') && !isTextList(close.evidence)) errors.push('`close.evidence` must be a non-empty list of evidence names');
  const agentProblem = agentName(close.agent);
  if (agentProblem) errors.push(`\`close.agent\` ${agentProblem}`);
  if (Object.hasOwn(close, 'mode') && text(close.mode)) errors.push(`\`close.mode\` ${text(close.mode)}`);
  if (Object.hasOwn(close, 'exceptLanes')) {
    if (!isTextList(close.exceptLanes)) errors.push('`close.exceptLanes` must be a non-empty list of lane names');
    else for (const lane of close.exceptLanes) if (!laneNames.includes(lane)) errors.push(`\`close.exceptLanes\`: lane "${lane}" isn't declared`);
  }
  if (Object.hasOwn(close, 'check')) {
    const { check } = close;
    const where = '`close.check`';
    if (!isPlainObject(check) || !(Object.hasOwn(check, 'exists') || Object.hasOwn(check, 'absent'))) {
      errors.push(`${where} must have \`exists\` and/or \`absent\`: lists of paths`);
    } else {
      for (const key of Object.keys(check)) {
        if (!['exists', 'absent'].includes(key)) errors.push(`${where}: unknown field "${key}"`);
        else if (!isTextList(check[key])) errors.push(`\`close.check.${key}\` must be a non-empty list of paths`);
      }
    }
  }
  return close;
}

// The fields the engine reads besides the flow: where the profile is, what it may set, and which files count.
function checkEngineFields(file, wf, errors) {
  const field = (key, check, dflt) => {
    if (!Object.hasOwn(file, key)) return structuredClone(dflt);
    const problem = check(file[key]);
    if (problem) errors.push(`\`${key}\`: ${problem}`);
    return file[key];
  };
  wf.baseBranch = field('baseBranch', orProfile(text), 'main');
  wf.profile = field('profile', (v) => (isText(v) && !/[\\/:]/.test(v) && v !== '.' && v !== '..' ? null : 'must be a file name in `stateDir`, without folders'), 'profile.json');
  wf.ignore = field('ignore', textList, []);
  wf.scopeIgnore = field('scopeIgnore', textList, []);
  wf.versionSensitive = field('versionSensitive', agentList, []);
  wf.hooks = field('hooks', relativePath, null);

  wf.paths = field('paths', (v) => (isPlainObject(v) ? null : 'must map names to relative paths, like { "config": "conf/app.yaml" }'), {});
  if (!isPlainObject(wf.paths)) wf.paths = {};
  for (const [name, value] of Object.entries(wf.paths)) {
    if (!PATH_NAME.test(name) || name === 'changeId') errors.push(`\`paths\`: "${name}" must be letters and digits, and not "changeId"`);
    const problem = orProfile(relativePath)(value);
    if (problem) errors.push(`\`paths.${name}\` ${problem}`);
  }

  wf.evidenceScopes = { default: ['**'], agents: {} };
  if (Object.hasOwn(file, 'evidenceScopes')) {
    const v = file.evidenceScopes;
    if (!isPlainObject(v)) errors.push('`evidenceScopes`: must be an object with `default` and/or `agents`');
    else {
      for (const key of Object.keys(v)) if (key !== 'default' && key !== 'agents') errors.push(`\`evidenceScopes\`: unknown field "${key}"`);
      if (Object.hasOwn(v, 'default')) {
        if (isTextList(v.default)) wf.evidenceScopes.default = v.default;
        else errors.push('`evidenceScopes.default` must be a non-empty list of globs');
      }
      if (Object.hasOwn(v, 'agents')) {
        if (!isPlainObject(v.agents)) errors.push('`evidenceScopes.agents` must map agent names to lists of globs');
        else for (const [agent, globs] of Object.entries(v.agents)) {
          if (!KEBAB.test(agent)) errors.push(`\`evidenceScopes.agents\`: "${agent}" must be an agent name in kebab-case`);
          if (!isTextList(globs)) errors.push(`\`evidenceScopes.agents.${agent}\` must be a non-empty list of globs`);
          else wf.evidenceScopes.agents[agent] = globs;
        }
      }
    }
  }

  wf.freeze = { allowed: [], versionOnly: [] };
  if (Object.hasOwn(file, 'freeze')) {
    const v = file.freeze;
    if (!isPlainObject(v) || Object.keys(v).length === 0) errors.push('`freeze`: must be an object with `allowed` and/or `versionOnly`');
    else for (const [key, list] of Object.entries(v)) {
      if (key !== 'allowed' && key !== 'versionOnly') errors.push(`\`freeze\`: unknown field "${key}"`);
      else if (!isTextList(list)) errors.push(`\`freeze.${key}\` must be a non-empty list of paths`);
      else wf.freeze[key] = list;
    }
    // Only the pack knows where a file keeps its version, so the engine asks its hook
    if (wf.freeze.versionOnly.length && !Object.hasOwn(file, 'hooks')) {
      errors.push('`freeze.versionOnly` needs `hooks`: a module with a `normalizeVersion` hook, which masks the version in each file');
    }
  }
}

function checkLaneOrder(file, lanes, errors) {
  if (!Object.hasOwn(file, 'laneOrder')) return lanes;
  const order = file.laneOrder;
  const fine = isTextList(order) && order.length === lanes.length && new Set(order).size === order.length && order.every((l) => lanes.includes(l));
  if (!fine) errors.push(`\`laneOrder\`: must list each declared lane once, from the lightest to the heaviest (the lanes are: ${lanes.join(', ')})`);
  return fine ? order : lanes;
}

// Settings of a phase that name another phase or a lane.
function checkPhaseLinks(wf, errors) {
  const all = allPhases(wf.phases);
  const order = all.map((p) => p.id);
  const lanes = Object.keys(wf.lanes);
  for (const p of all) {
    const label = `phase "${p.id}"`;
    if (isTextList(p.filesExceptLanes)) {
      if (!Object.hasOwn(p, 'files')) errors.push(`${label}: \`filesExceptLanes\` needs \`files\``);
      for (const lane of p.filesExceptLanes) if (!lanes.includes(lane)) errors.push(`${label}: \`filesExceptLanes\`: lane "${lane}" isn't declared`);
    }
    if (p.onFail === 'return' && !Object.hasOwn(wf.returns, p.id)) errors.push(`${label}: \`onFail\` "return" needs an entry for it in \`returns\``);
    if (isText(p.checkFrozenSince)) {
      const g = all.find((q) => q.id === p.checkFrozenSince);
      if (!g || g.type !== 'gate' || g.freezesCode !== true || order.indexOf(g.id) >= order.indexOf(p.id)) {
        errors.push(`${label}: \`checkFrozenSince\` must name an earlier gate with \`freezesCode\` (got ${show(p.checkFrozenSince)})`);
      }
    }
  }
}

// Every {name} in a path must be {changeId} or a declared path variable.
function checkPlaceholders(wf, errors) {
  const known = new Set(['changeId', ...Object.keys(wf.paths)]);
  const look = (where, list) => {
    for (const s of Array.isArray(list) ? list : []) {
      if (typeof s !== 'string') continue;
      for (const [, name] of s.matchAll(PLACEHOLDER)) if (!known.has(name)) errors.push(`${where}: {${name}} isn't {changeId} or a variable of \`paths\``);
    }
  };
  for (const p of allPhases(wf.phases)) {
    look(`phase "${p.id}": \`files\``, p.files);
    const changed = isPlainObject(p.evidenceIf) && isPlainObject(p.evidenceIf.changed) ? p.evidenceIf.changed : {};
    for (const [name, files] of Object.entries(changed)) look(`phase "${p.id}": \`evidenceIf.changed.${name}\``, files);
  }
  look('`freeze.allowed`', wf.freeze.allowed);
  look('`freeze.versionOnly`', wf.freeze.versionOnly);
  look('`evidenceScopes.default`', wf.evidenceScopes.default);
  for (const [agent, globs] of Object.entries(wf.evidenceScopes.agents)) look(`\`evidenceScopes.agents.${agent}\``, globs);
  look('`close.check.exists`', wf.close?.check?.exists);
  look('`close.check.absent`', wf.close?.check?.absent);
}

function checkUnit(wf, errors) {
  if (wf.unit !== 'task') return;
  const groups = wf.phases.filter((p) => p.type === 'per-task');
  if (groups.length !== 1) errors.push(`\`unit\` is "task", so the flow needs exactly one per-task phase (it has ${groups.length})`);
  for (const g of groups) if (Object.hasOwn(g, 'when')) errors.push(`phase "${g.id}": with \`unit\` "task", the per-task phase can't have \`when\``);
}

/** Returns stateDir with forward slashes, or reports why it can't be used. */
function checkStateDir(dir, errors) {
  const problem = '`stateDir`: must be a relative folder inside the repository, outside .git and .agents/skills';
  if (!isText(dir)) { errors.push(`${problem} (got ${show(dir)})`); return dir; }
  // C:state is relative to drive C's own folder on Windows, so any drive letter leaves the repository
  if (posix.isAbsolute(dir) || win32.isAbsolute(dir) || /^[A-Za-z]:/.test(dir)) { errors.push(`${problem} (got ${show(dir)}, which is outside it)`); return dir; }
  const parts = dir.split(/[\\/]+/);
  const clean = posix.normalize(parts.join('/')).replace(/\/+$/, '');
  // Windows and macOS usually ignore case, so .GIT is .git
  const lower = clean.toLowerCase();
  const inside = (folder) => lower === folder || lower.startsWith(`${folder}/`);
  if (parts.includes('..') || clean === '.' || inside('.git') || inside('.agents/skills')) errors.push(`${problem} (got ${show(dir)})`);
  return clean;
}

function checkPhases(list, errors, group = null) {
  const where = group ? `per-task phase "${group}": \`phases\`` : '`phases`';
  if (!Array.isArray(list) || list.length === 0) { errors.push(`${where}: must be a non-empty list of phases`); return []; }
  return list.map((p, i) => checkPhase(p, i, errors, group));
}

function checkPhase(p, index, errors, group) {
  if (!isPlainObject(p)) { errors.push(`phase #${index + 1}: must be an object`); return {}; }
  const label = `phase "${p.id ?? `#${index + 1}`}"`;
  if (!(typeof p.id === 'string' && PHASE_ID.test(p.id))) errors.push(`${label}: \`id\` must be letters, digits and dashes (got ${show(p.id)})`);
  if (!isText(p.name)) errors.push(`${label}: \`name\` must be a non-empty string`);
  const fields = Object.hasOwn(PHASE_FIELDS, p.type) ? PHASE_FIELDS[p.type] : null;
  if (!fields) {
    errors.push(`${label}: \`type\` must be one of "agent", "gate", "check", "per-task" (got ${show(p.type)})`);
    return { ...p };
  }
  for (const key of Object.keys(p)) {
    if (['id', 'name', 'type', 'when'].includes(key) || fields.includes(key)) continue;
    if (p.type === 'gate' && (key === 'agent' || key === 'steps')) {
      errors.push(`${label}: a gate is decided by a person, so it can't have \`${key}\``);
      continue;
    }
    errors.push(`${label}: unknown field "${key}" for a phase of type ${p.type}`);
  }
  for (const key of fields) {
    if (Object.hasOwn(p, key) && Object.hasOwn(PHASE_CHECKS, key)) {
      const problem = PHASE_CHECKS[key](p[key]);
      if (problem) errors.push(`${label}: \`${key}\` ${problem}`);
    }
  }
  if (Object.hasOwn(p, 'when')) checkWhen(p.when, label, errors);

  const phase = { ...p };
  if (p.type === 'agent') {
    if (!Object.hasOwn(p, 'agent')) errors.push(`${label}: an agent phase needs \`agent\``);
    phase.evidence = p.evidence ?? [p.agent];
  }
  if (p.type === 'per-task') {
    if (group) errors.push(`${label}: a per-task phase can't be inside per-task phase "${group}"`);
    else phase.phases = checkPhases(p.phases, errors, p.id);
  }
  return phase;
}

function checkWhen(when, label, errors) {
  if (!isPlainObject(when) || Object.keys(when).length === 0) {
    errors.push(`${label}: \`when\` must be an object like { "tests": "first" }`);
    return;
  }
  for (const [key, value] of Object.entries(when)) {
    if (!WHEN_VARIABLES.includes(key)) { errors.push(`${label}: \`when\` can't use "${key}"; it can use ${WHEN_VARIABLES.join(', ')}`); continue; }
    const values = Array.isArray(value) ? value : [value];
    const bad = values.find((v) => VARIABLES[key].check(v));
    if (values.length === 0) errors.push(`${label}: \`when.${key}\` must not be an empty list`);
    else if (bad !== undefined) errors.push(`${label}: \`when.${key}\` ${VARIABLES[key].check(bad)} (got ${show(bad)})`);
  }
}

/** Every phase, groups first and then their phases, in file order. */
export function allPhases(phases) {
  return phases.flatMap((p) => (p.type === 'per-task' ? [p, ...(p.phases ?? [])] : [p]));
}

// ---------- small rules the engine uses ----------

/** Conventional Commits types, which also start a branch name when there is no ticket. */
export const COMMIT_TYPES = Object.freeze(['feat', 'fix', 'docs', 'refactor', 'test', 'perf', 'build', 'ci', 'chore', 'style', 'revert']);
const TICKET = /^[A-Za-z][A-Za-z0-9]*-\d+$/;

/** The title in lower case, with every run of other characters turned into one dash; at most 50 characters. */
export function slug(title) {
  if (typeof title !== 'string') return '';
  return title.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-+/, '').slice(0, 50).replace(/-+$/, '');
}

/**
 * The id that names a change in the state folder: the ticket, the OpenSpec change name, or a slug of the title.
 * `ticket`, `change` and `title` are what the person or the planner gave.
 */
export function changeId(wf, { ticket, change, title } = {}) {
  if (wf.ticket) {
    if (typeof ticket !== 'string' || !TICKET.test(ticket)) {
      throw new WorkflowError([`ticket ${JSON.stringify(ticket)} isn't valid: use a letter, then letters or digits, a dash and digits, like ABC-12`]);
    }
    return ticket.toUpperCase();
  }
  if (wf.sdd === 'openspec') {
    if (typeof change !== 'string' || !KEBAB.test(change)) {
      throw new WorkflowError([`change ${JSON.stringify(change)} isn't valid: use the OpenSpec change name, in kebab-case`]);
    }
    return change;
  }
  const id = slug(title ?? '');
  if (!id) throw new WorkflowError(['the title needs at least one letter or digit, to name the change']);
  return id;
}

/** The branch for a change: <TICKET>/<slug of the title>, or <type>/<change id>. */
export function branchName(wf, { ticket, change, title, type } = {}) {
  const id = changeId(wf, { ticket, change, title });
  if (wf.ticket) {
    const rest = slug(title ?? '');
    if (!rest) throw new WorkflowError(['the title needs at least one letter or digit, to name the branch']);
    return `${id}/${rest}`;
  }
  if (!COMMIT_TYPES.includes(type)) {
    throw new WorkflowError([`type ${JSON.stringify(type)} isn't valid: use one of ${COMMIT_TYPES.join(', ')}`]);
  }
  return `${type}/${id}`;
}

/** After a KO: try again while within `maxRetries` KO in a row on the same phase, then ask a person. */
export function retryDecision(wf, koInARow) {
  return koInARow <= wf.maxRetries ? 'retry' : 'ask-person';
}
