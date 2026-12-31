// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 engine/govern.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// The state machine. Deterministic: no model decides whether a change moves on.
// Record: <project>/<stateDir>/governance/<id>.json   ·   Flow: the pack's workflow.json, or <stateDir>/workflow.json
//
//   govern.mjs start    (--ticket ABC-12 | --change <name> | --title "...") --lane <lane> [--change-id <name>] [--by <name>]
//   govern.mjs status   [--ticket T | --change C] [--json]
//   govern.mjs next     [--ticket T | --change C]          who runs, with what inputs, and what evidence to leave
//   govern.mjs complete <phase>                            checks the evidence of an agent or check phase and moves on
//   govern.mjs approve  <phase> --by <name> [--notes ..] [--<signoff> ..]   a person's decision at a gate
//   govern.mjs reject   <phase> --by <name> --reason .. [--to <phase>]
//   govern.mjs lane     <lane> --by <name> [--reason ..]   moves up a lane (down needs --allow-downgrade)
//   govern.mjs except   --rule ID --reason .. --by <name> [--scope file:line] [--until YYYY-MM-DD]
//   govern.mjs scope                                       changed files that no task mentions
//   govern.mjs close                                       closes the change, once its close checks hold
//   govern.mjs audit                                       checks that every gate and evidence is consistent
// Common options: --project <repo> (default cwd) · --json
// Exit: 0 OK · 1 refused by the flow (missing evidence, gate, ...) · 2 usage error
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { readTasks } from '../lib/tasks.mjs';
import { allPhases, resolve, retryDecision, slug, WorkflowError } from '../lib/workflow.mjs';
import { loadContext } from './context.mjs';
import { runDir, verifyChange, writeEvidence } from './evidence.mjs';
import { differsFromBase, freshness, gitIn, globRe, isOwnFile, legacyStamp, matchesAny, versionFiles } from './stamp.mjs';

const BOOL_FLAGS = ['--json', '--allow-downgrade'];
const TICKET = /^[A-Za-z][A-Za-z0-9]*-\d+$/;
const KEBAB = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

export async function run(argv, { workflow }) {
  const cmd = argv[0];
  const pos = [];
  for (let i = 1; i < argv.length; i++) {
    if (argv[i].startsWith('--')) { if (!BOOL_FLAGS.includes(argv[i])) i++; continue; }
    pos.push(argv[i]);
  }
  const opt = (n) => { const i = argv.indexOf(n); return i >= 0 ? argv[i + 1] : undefined; };
  const flag = (n) => argv.includes(n);
  const JSON_OUT = flag('--json');

  let ctx;
  try {
    ctx = await loadContext({ workflow, project: opt('--project') || process.cwd() });
  } catch (e) {
    if (!(e instanceof WorkflowError)) throw e;
    console.error(e.message);
    process.exit(2);
  }
  const { wf, t, project: PROJECT } = ctx;
  // Packs with a ticket keep the key `ticket` in records and output; the others use `id`
  const ID = wf.ticket ? 'ticket' : 'id';

  const human = (o) => {
    if (o.refused) return `${t('refused', { reason: o.refused })}${o.missing ? '\n  - ' + o.missing.join('\n  - ') : ''}`;
    return Object.entries(o).map(([k, v]) => `${k}: ${typeof v === 'object' ? JSON.stringify(v) : v}`).join('\n');
  };
  function out(obj, code = 0) {
    if (JSON_OUT) console.log(JSON.stringify(obj, null, 2));
    else if (typeof obj === 'string') console.log(obj);
    else console.log(human(obj));
    process.exit(code);
  }
  const refuse = (reason, extra = {}) => out({ ok: false, refused: reason, ...extra }, 1);
  const usage = (msg) => { console.error(msg); process.exit(2); };

  // ---------- git
  const git = gitIn(PROJECT);
  const branch = () => git('rev-parse', '--abbrev-ref', 'HEAD');
  function changedFiles() {
    const mb = git('merge-base', 'HEAD', wf.baseBranch) || git('rev-parse', 'HEAD');
    const tracked = (mb ? git('diff', '--name-only', mb) : '') || '';
    const untracked = git('ls-files', '--others', '--exclude-standard') || '';
    return [...new Set([...tracked.split('\n'), ...untracked.split('\n')])]
      .filter((f) => f && !isOwnFile(ctx, f) && !matchesAny(wf.ignore, f));
  }

  const fileHash = (f) => { try { return createHash('sha256').update(readFileSync(join(PROJECT, f))).digest('hex').slice(0, 16); } catch { return 'deleted'; } };
  const snapshot = () => Object.fromEntries(changedFiles().sort().map((f) => [f, fileHash(f)]));
  /** The existing paths that match a pattern whose segments may hold * (no **), like archive/*-name. */
  function globPaths(pattern) {
    let found = [''];
    for (const part of pattern.split('/')) {
      const next = [];
      for (const base of found) {
        const dir = join(PROJECT, base);
        const at = (name) => (base ? `${base}/${name}` : name);
        if (!part.includes('*')) { if (existsSync(join(dir, part))) next.push(at(part)); continue; }
        if (!existsSync(dir) || !statSync(dir).isDirectory()) continue;
        const re = globRe(part);
        for (const name of readdirSync(dir)) if (re.test(name)) next.push(at(name));
      }
      found = next;
    }
    return found;
  }

  // ---------- record
  const govDir = join(ctx.stateDir, 'governance');
  const recPath = (id) => join(govDir, `${id}.json`);
  const idOf = (r) => r[ID] ?? r.ticket ?? r.id;
  // Records written before phase ids were strings have numbers: read them as the ids they are
  function normalize(r) {
    const s = (v) => (v == null ? v : String(v));
    r.phase = s(r.phase);
    for (const g of r.gates || []) { g.phase = s(g.phase); if (g.returnTo != null) g.returnTo = s(g.returnTo); }
    for (const h of r.history || []) for (const k of ['phase', 'to', 'from']) if (typeof h[k] === 'number') h[k] = s(h[k]);
    return r;
  }
  const readRecord = (f) => normalize(JSON.parse(readFileSync(f, 'utf8')));
  function recordId() {
    const given = opt(wf.ticket ? '--ticket' : '--change');
    if (given) return wf.ticket ? given.toUpperCase() : given;
    if (wf.ticket) {
      const m = (branch() || '').match(/^([A-Za-z][A-Za-z0-9]*-\d+)\//);
      if (m) return m[1].toUpperCase();
    }
    const open = existsSync(govDir)
      ? readdirSync(govDir).filter((f) => f.endsWith('.json')).map((f) => readRecord(join(govDir, f))).filter((r) => r.status !== 'closed')
      : [];
    if (open.length === 1) return idOf(open[0]);
    usage(t(wf.ticket ? 'id.unknownTicket' : 'id.unknownChange'));
  }
  const startArgs = (id) => (wf.ticket ? `--ticket ${id}` : `--change ${id}`);
  function load(id) {
    if (!existsSync(recPath(id))) refuse(t('record.missing', { id, startArgs: startArgs(id) }));
    return readRecord(recPath(id));
  }
  const now = () => new Date().toISOString();
  const log = (r, event, data = {}) => r.history.push({ at: now(), event, ...data });
  function save(r) {
    const b = branch();
    if (b && b !== r.branch && !wf.protectedBranches.includes(b)) { log(r, 'branch-changed', { from: r.branch, to: b }); r.branch = b; }
    mkdirSync(govDir, { recursive: true });
    r.updatedAt = now();
    writeFileSync(recPath(idOf(r)), JSON.stringify(r, null, 2) + '\n');
  }

  // ---------- the flow of a record's lane
  const flows = new Map();
  const flowOf = (r) => { if (!flows.has(r.lane)) flows.set(r.lane, resolve(wf, r.lane)); return flows.get(r.lane); };
  /** The phases a change goes through, in order: a per-task group stands for its own phases. */
  const lanePhases = (r) => flowOf(r).phases.flatMap((p) => (p.type === 'per-task' ? p.phases.map((q) => q.id) : [p.id]));
  // A phase as the lane resolved it ({auditor} filled in); a phase outside the lane as the file has it
  const phaseDef = (r, p) => allPhases(flowOf(r).phases).find((x) => x.id === p) ?? allPhases(wf.phases).find((x) => x.id === p);
  // With `unit` "task" a per-task group runs once per task; otherwise its phases are plain phases
  const groupOf = (r, p) => (wf.unit === 'task' ? flowOf(r).phases.find((g) => g.type === 'per-task' && g.phases.some((q) => q.id === p)) ?? null : null);

  // ---------- tasks
  /** The change's tasks, from its tasks.md; without one there is a single task, "1". */
  function tasksOf(r) {
    const file = join(PROJECT, 'openspec', 'changes', r.changeId, 'tasks.md');
    let tasks = [];
    try {
      if (existsSync(file)) tasks = readTasks(readFileSync(file, 'utf8'), wf);
    } catch (e) {
      if (e instanceof WorkflowError) refuse(e.message, { missing: e.errors });
      throw e;
    }
    return tasks.length ? tasks : [{ id: '1', text: '', done: false, test: wf.tests, reason: null }];
  }
  const nextTask = (r) => tasksOf(r).find((x) => !x.done && !(r.doneTasks || []).includes(x.id)) ?? null;
  /**
   * The task a group starts at when the flow comes into it: the next one to do; with none, the last task when the
   * group hasn't run in this pass (every task checked, or a return from before it), so it always runs once.
   */
  const firstTaskOf = (r, g) => nextTask(r) ?? (r.metrics.phases[g.phases.at(-1).id]?.completedAt ? null : tasksOf(r).at(-1));
  /** Enters the phase at a position of the lane: a per-task group at its next task, past it when none is left. */
  function moveTo(r, idx) {
    const list = lanePhases(r);
    if (idx >= list.length) {
      r.phase = null; r.status = flowOf(r).close ? 'closing' : 'ready-to-close'; log(r, 'lane-completed');
      return;
    }
    const g = groupOf(r, list[idx]);
    if (g && list[idx] === g.phases[0].id && groupOf(r, r.phase) !== g) {
      const first = firstTaskOf(r, g);
      if (!first) { moveTo(r, list.indexOf(g.phases.at(-1).id) + 1); return; }
      r.task = first.id;
    }
    enterPhase(r, list[idx]);
  }

  function enterPhase(r, p) {
    r.phase = p; r.status = 'in-progress';
    const prev = r.metrics.phases[p] || {};
    r.metrics.phases[p] = {
      ...prev,
      enteredAt: now(),
      completedAt: null,
      iterationsAtEntry: iterationsCount(r),
      visits: (prev.visits || 0) + 1,
      totalSeconds: prev.totalSeconds ?? (prev.minutes != null ? prev.minutes * 60 : 0),
      totalIterations: prev.totalIterations ?? (prev.iterations || 0),
    };
    log(r, 'phase-entered', { phase: p });
  }
  /** Adds the visit that ends now to the phase's totals, whether or not it completes the phase. */
  function addVisit(r, p) {
    const m = r.metrics.phases[p] || {};
    const deltaSec = m.enteredAt ? Math.max(0, Math.round((Date.now() - Date.parse(m.enteredAt)) / 1000)) : 0;
    const deltaIter = Math.max(0, iterationsCount(r) - (m.iterationsAtEntry || 0));
    m.totalSeconds = (m.totalSeconds || 0) + deltaSec;
    m.totalIterations = (m.totalIterations || 0) + deltaIter;
    m.minutes = Math.round(m.totalSeconds / 60);
    m.iterations = m.totalIterations;
    r.metrics.phases[p] = m;
  }
  function finishPhase(r, p) {
    addVisit(r, p);
    r.metrics.phases[p].completedAt = now();
    // the group's last phase ends its task: the group starts again at the next task, if any
    const g = groupOf(r, p);
    if (g && p === g.phases.at(-1).id) {
      r.doneTasks = [...new Set([...(r.doneTasks || []), r.task])];
      const next = nextTask(r);
      if (next) {
        // the group's phases are pending again for the new task
        for (const q of g.phases) if (r.metrics.phases[q.id]) r.metrics.phases[q.id].completedAt = null;
        r.task = next.id;
        enterPhase(r, g.phases[0].id);
        return;
      }
    }
    moveTo(r, lanePhases(r).indexOf(p) + 1);
  }
  // A build tool may count its runs in iterations.json next to the evidence
  function iterationsCount(r) {
    try { return JSON.parse(readFileSync(join(runDir(ctx, r.changeId), 'iterations.json'), 'utf8')).runs.length; } catch { return 0; }
  }

  // ---------- evidence
  // a per-task phase's evidence is the current task's, unless another task is named
  const taskFor = (r, p, task) => (p != null && groupOf(r, p) ? task ?? r.task : undefined);
  function readEvidence(r, agent, p, task) {
    const f = join(runDir(ctx, r.changeId, taskFor(r, p, task)), `${agent}.json`);
    if (!existsSync(f)) return { agent, missing: true };
    try { return { agent, ...JSON.parse(readFileSync(f, 'utf8')) }; } catch { return { agent, invalid: true }; }
  }
  function requiredEvidence(r, p) {
    const d = phaseDef(r, p);
    return [...new Set([...(d.evidence || []), ...(d.type === 'check' ? [d.id] : []), ...(r.evidenceAtClose ? r.evidenceAtClose[p] || [] : conditionalEvidence(r, p))])];
  }
  /** The evidence that `evidenceIf` requires with the files and the profile as they are now. */
  function conditionalEvidence(r, p) {
    const list = [];
    const { changed: ifChanged = {}, profile: ifProfile = {} } = phaseDef(r, p).evidenceIf || {};
    // closed before `close` recorded it: only the change's own branch tells which files it changed
    if (Object.keys(ifChanged).length && !(r.status === 'closed' && branch() !== r.branch)) {
      const changed = changedFiles();
      // a change of only the project's version doesn't count
      for (const [agent, files] of Object.entries(ifChanged)) {
        if (files.map((f) => ctx.expand(f, { changeId: r.changeId })).some((f) => changed.includes(f) && differsFromBase(ctx, f))) list.push(agent);
      }
    }
    for (const [agent, required] of Object.entries(ifProfile)) if (required === true) list.push(agent);
    return list;
  }
  /**
   * What `evidenceIf` asked of a change, to keep when it closes. After a merge its files no longer differ from the
   * base branch, so an evidence that is there and passes counts too.
   */
  function evidenceToKeep(r, p) {
    const { changed = {}, profile = {} } = phaseDef(r, p).evidenceIf || {};
    const asked = conditionalEvidence(r, p);
    const passes = (agent) => !checkEvidence(r, p, { requireFresh: false, checkFiles: false, agents: [agent] }).length && !earlierTasksEvidence(r, p, [agent]).length;
    return [...new Set([...Object.keys(changed), ...Object.keys(profile)])].filter((agent) => asked.includes(agent) || passes(agent));
  }
  const completedPhases = (r) => Object.entries(r.metrics.phases).filter(([, m]) => m.completedAt).map(([k]) => k);
  const liveExceptions = (r) => new Set((r.exceptions || []).filter((e) => !e.until || e.until >= now().slice(0, 10)).map((e) => e.rule));
  /** A fail counts unless every one of its blockers has a live exception. */
  const failsFor = (e, exceptions) => {
    if (e.status !== 'fail') return [];
    const blockers = (e.findings || []).filter((f) => f.severity === 'blocker');
    const uncovered = blockers.filter((f) => !exceptions.has(f.id));
    return !blockers.length || uncovered.length ? [uncovered] : [];
  };
  function checkEvidence(r, p, { requireFresh = true, checkFiles = true, task, agents = requiredEvidence(r, p) } = {}) {
    const problems = [];
    const exceptions = liveExceptions(r);
    for (const agent of agents) {
      const e = readEvidence(r, agent, p, task);
      if (e.missing) { problems.push(t('evidence.missing', { agent, runDir: relRunDir(r, p, task) })); continue; }
      if (e.invalid) { problems.push(t('evidence.invalidJson', { agent })); continue; }
      if (!e.status || !e.git) { problems.push(t('evidence.contract', { agent })); continue; }
      if (requireFresh) {
        const fr = freshness(ctx, { ...e, agent, changeId: e.changeId || r.changeId });
        const changed = fr.changed.length ? ': ' + fr.changed.slice(0, 5).join(', ') + (fr.changed.length > 5 ? '…' : '') : '';
        if (fr.stale) problems.push(t('evidence.stale', { agent, reason: fr.reason, changed }));
      }
      if (e.status === 'blocked') problems.push(t('evidence.blocked', { agent }));
      for (const uncovered of failsFor(e, exceptions)) {
        problems.push(t('evidence.fail', { agent, uncovered: uncovered.length ? t('evidence.uncovered', { list: uncovered.map((f) => f.id || f.description).join(', ') }) : '' }));
      }
    }
    const d = phaseDef(r, p);
    if (checkFiles && d.files && !(d.filesExceptLanes || []).includes(r.lane)) for (const pattern of d.files) {
      const f = ctx.expand(pattern, { changeId: r.changeId });
      if (!existsSync(join(PROJECT, f))) problems.push(t('file.missing', { file: f }));
    }
    return problems;
  }
  const relRunDir = (r, p, task) => [wf.stateDir, 'runs', r.changeId, ...(taskFor(r, p, task) ? [`task-${taskFor(r, p, task)}`] : [])].join('/');
  /**
   * The evidence of a per-task phase for the tasks done before the current one: once a later task starts, earlier
   * work is expected to change, so it is checked for presence and status only.
   */
  function earlierTasksEvidence(r, p, agents) {
    if (!groupOf(r, p)) return [];
    // every task folder counts, whether or not its task is checked in tasks.md now
    const dir = runDir(ctx, r.changeId);
    const tasks = existsSync(dir) ? readdirSync(dir, { withFileTypes: true })
      .filter((d) => d.isDirectory() && d.name.startsWith('task-')).map((d) => d.name.slice(5)).filter((task) => task !== r.task).sort() : [];
    return tasks.flatMap((task) => checkEvidence(r, p, { requireFresh: false, checkFiles: false, task, agents }).map((problem) => t('evidence.ofTask', { task, problem })));
  }
  const testExceptions = (r) => tasksOf(r).filter((x) => x.reason).map((x) => ({ task: x.id, test: x.test, reason: x.reason }));

  /** Phase ids with a per-task group standing for its own phases. */
  const expandGroups = (r, ids) => ids.flatMap((id) => flowOf(r).phases.find((g) => g.id === id && g.type === 'per-task')?.phases.map((q) => q.id) ?? [id]);

  function gateSummary(r, p) {
    const lines = [];
    let tasks = false;
    for (const sp of expandGroups(r, phaseDef(r, p).summaryOf || [])) {
      if (!lanePhases(r).includes(sp)) continue;
      tasks ||= !!groupOf(r, sp);
      for (const agent of requiredEvidence(r, sp)) {
        const e = readEvidence(r, agent, sp);
        lines.push(e.missing ? t('summary.noEvidence', { agent }) : t('summary.line', { agent, status: e.status, summary: e.summary || '' }));
      }
    }
    if (tasks) for (const x of testExceptions(r)) lines.push(t('summary.task', { task: x.task, test: x.test, reason: x.reason }));
    return lines;
  }

  // ---------- frozen code after a freezing gate
  /** The files changed since a freezing gate was approved, or null when it has no approval with a snapshot. */
  function frozenChanges(r, sincePhase) {
    const gate = [...r.gates].reverse().find((g) => g.phase === sincePhase && g.decision === 'approved');
    if (!gate?.snapshot) return null;
    const allowed = wf.freeze.allowed.map((g) => ctx.expand(g, { changeId: r.changeId }));
    const versionOnly = new Set(versionFiles(ctx));
    // the snapshot's files are hashed directly: after a merge into the base branch they leave the diff, and that
    // doesn't mean they changed
    const cur = { ...snapshot(), ...Object.fromEntries(Object.keys(gate.snapshot).map((f) => [f, fileHash(f)])) };
    const files = [];
    for (const f of new Set([...Object.keys(gate.snapshot), ...Object.keys(cur)])) {
      if (gate.snapshot[f] === cur[f]) continue;
      if (versionOnly.has(f) ? onlyVersionChanged(f, gate) : matchesAny(allowed, f)) continue;
      files.push(f);
    }
    return files;
  }
  const frozenIssue = (file, phase) => t('freeze.changed', { file, phase });
  const frozenViolations = (r, phase, counts = () => true) =>
    frozenChanges(r, phase)?.filter(counts).map((f) => frozenIssue(f, phase)) ?? [t('freeze.noApproval', { phase })];
  /** The freezing gates that a person approved. */
  const freezingGates = (r) => [...new Set(r.gates.filter((g) => g.decision === 'approved' && phaseDef(r, g.phase)?.freezesCode).map((g) => g.phase))];
  /**
   * Which of those changes can still be the closed change's own. On its branch, all of them. On a protected branch or
   * the base branch, uncommitted edits: nobody works there, while commits are later work. On any other branch, none.
   */
  function afterClose(r) {
    const b = branch();
    if (b === r.branch) return () => true;
    if (b !== wf.baseBranch && !wf.protectedBranches.includes(b)) return () => false;
    // a rename counts as its old path deleted: the new one may be a path the freeze allows
    const uncommitted = [git('diff', '--name-only', '--no-renames', 'HEAD'), git('ls-files', '--others', '--exclude-standard')].flatMap((x) => (x || '').split('\n'));
    return (f) => uncommitted.includes(f);
  }
  function onlyVersionChanged(f, gate) {
    const before = gate.contents?.[f];
    if (before == null || !existsSync(join(PROJECT, f))) return false;
    const after = readFileSync(join(PROJECT, f), 'utf8');
    return ctx.normalizeVersion(f, before).trimEnd() === ctx.normalizeVersion(f, after).trimEnd();
  }

  // ---------- fixed rules: a person decides
  const agents = new Set([
    ...allPhases(wf.phases).flatMap((p) => [p.agent, p.type === 'check' ? p.id : null, ...(p.steps || []), ...(p.evidence || []),
      ...Object.keys(p.evidenceIf?.changed || {}), ...Object.keys(p.evidenceIf?.profile || {})]),
    wf.close?.agent, ...(wf.close?.evidence || []), wf.auditor === 'none' ? null : wf.auditor,
  ].filter((a) => a && a !== '{auditor}').map((a) => a.toLowerCase()));
  /** The name of the person who decides, or null when none was given. */
  const person = (by) => {
    if (typeof by !== 'string' || !by.trim()) return null;
    if (agents.has(by.trim().toLowerCase())) refuse(t('by.agent', { name: by }));
    return by;
  };
  const phaseArg = () => pos[0] ?? usage(t('usage'));

  // ---------- KO: refused completions of a phase since it last completed, across returns
  function koInARow(r, p) {
    let count = 0;
    for (const h of r.history) {
      if (h.phase !== p) continue;
      if (h.event === 'phase-completed') count = 0;
      else if (h.event === 'complete-refused') count++;
    }
    return count;
  }

  /** The phase a return lands on: a per-task group's id stands for its first phase. */
  const landing = (r, to) => flowOf(r).phases.find((g) => g.id === to && g.type === 'per-task')?.phases[0].id ?? to;
  /** Back to an earlier phase of the lane: the phases from there on are pending again, keeping their totals. */
  function goBack(r, to) {
    addVisit(r, r.phase);
    const first = landing(r, to);
    const list = lanePhases(r);
    const cleared = list.slice(list.indexOf(first));
    // back to the group or before it: its tasks run again, from the first one not checked in tasks.md
    const g = groupOf(r, cleared.find((lp) => groupOf(r, lp)));
    if (g && !groupOf(r, to)) { r.doneTasks = []; r.task = null; }
    for (const lp of cleared) if (r.metrics.phases[lp]) r.metrics.phases[lp].completedAt = null;
    if (g && first === g.phases[0].id && !groupOf(r, to)) r.task = firstTaskOf(r, g).id;
    enterPhase(r, first);
  }

  // A check phase's evidence: its commands' exit codes and the end of their output
  function runChecks(r, d) {
    const commands = [];
    let output = '';
    for (const command of d.command ? [d.command] : wf.checks) {
      const started = Date.now();
      const res = spawnSync(command, { cwd: PROJECT, shell: true, encoding: 'utf8', maxBuffer: 64 * 1024 * 1024 });
      commands.push({ cmd: command, exitCode: res.status ?? 1, durationMs: Date.now() - started });
      output += `$ ${command}\n${res.stdout || ''}${res.stderr || ''}`;
    }
    const failed = commands.filter((c) => c.exitCode !== 0);
    const report = { status: failed.length ? 'fail' : 'pass', summary: commands.map((c) => `${c.cmd} → ${c.exitCode}`).join('; '),
      findings: [], commands, output: output.split('\n').slice(-200).join('\n') };
    writeEvidence(ctx, { change: r.changeId, agent: d.id, report, task: groupOf(r, d.id) ? r.task : undefined, overwriteMd: true });
    return failed.map((c) => t('check.failed', { command: c.cmd, code: c.exitCode }));
  }

  // ---------- commands
  switch (cmd) {
    case 'start': {
      const lane = opt('--lane');
      let id, changeId;
      if (wf.ticket) {
        const ticket = opt('--ticket');
        if (!ticket || !lane) usage(t('start.usageTicket'));
        if (!TICKET.test(ticket)) usage(t('start.badTicket'));
        id = ticket.toUpperCase();
      } else {
        const change = opt('--change');
        if ((!change && !opt('--title')) || !lane) usage(t('start.usageChange'));
        if (change && !KEBAB.test(change)) usage(t('start.badChange', { change }));
        id = change || slug(opt('--title'));
        if (!id) usage(t('start.usageChange'));
      }
      if (!Object.hasOwn(wf.lanes, lane)) usage(t('start.badLane', { lane, lanes: wf.laneOrder.join(', ') }));
      if (existsSync(recPath(id))) refuse(t('start.exists', { id }));
      const b = branch();
      const warnings = [];
      const expected = t(wf.ticket ? 'start.ticketBranch' : 'start.typeBranch', { id });
      if (b && wf.protectedBranches.includes(b)) warnings.push(t('start.protected', { branch: b, expected }));
      else if (wf.ticket && b && !b.toUpperCase().startsWith(id + '/')) warnings.push(t('start.otherBranch', { branch: b, expected }));
      if (wf.ticket) {
        const suffix = b && b.includes('/') ? b.split('/').slice(1).join('-') : 'change';
        changeId = opt('--change-id') || `${id.toLowerCase()}-${suffix.toLowerCase().replace(/[^a-z0-9-]+/g, '-')}`;
      } else changeId = id;
      const r = { [ID]: id, lane, changeId, branch: b, baseBranch: wf.baseBranch, status: 'in-progress', phase: null, createdAt: now(),
        createdBy: opt('--by') || null, policyVersion: wf.version, gates: [], exceptions: [], metrics: { phases: {} }, history: [] };
      log(r, 'started', { lane, by: opt('--by') || null });
      moveTo(r, 0);
      save(r);
      out({ ok: true, [ID]: id, lane, changeId, phase: r.phase, warnings, record: recPath(id) });
    }
    case 'status': {
      const r = load(recordId());
      const p = r.phase;
      out({ [ID]: idOf(r), lane: r.lane, status: r.status, phase: p, phaseName: p ? phaseDef(r, p).name : null, lanePhases: lanePhases(r),
        changeId: r.changeId, branch: r.branch,
        gates: r.gates.map((g) => t('gate.line', { phase: g.phase, decision: g.decision, by: g.by, at: g.at.slice(0, 16) })),
        exceptions: r.exceptions.length,
        metrics: Object.fromEntries(Object.entries(r.metrics.phases).map(([k, v]) => [k, { minutes: v.minutes ?? null, iterations: v.iterations ?? null }])) });
    }
    case 'next': {
      const r = load(recordId());
      const id = idOf(r);
      const flow = flowOf(r);
      if (r.status === 'closed') out({ [ID]: id, status: 'closed', action: t('next.closed') });
      if (r.status === 'ready-to-close') out({ [ID]: id, action: 'govern.mjs close', note: t('next.noClose', { lane: r.lane }) });
      if (r.status === 'closing') out({ [ID]: id, action: t('next.closeAction'), agent: flow.close.agent, mode: flow.close.mode ?? null,
        inputs: { changeId: r.changeId }, evidence: flow.close.evidence ?? [], then: 'govern.mjs close' });
      const p = r.phase;
      const d = phaseDef(r, p);
      { // recorded once per entry into the phase: the board shows it
        const ev = d.type === 'gate' ? 'gate-presented' : 'phase-delegated';
        const entered = r.metrics.phases[p]?.enteredAt || '';
        if (!r.history.some((h) => h.event === ev && h.phase === p && h.at >= entered)) { log(r, ev, { phase: p, agent: d.agent || null }); save(r); }
      }
      const covers = expandGroups(r, d.summaryOf || []).some((sp) => groupOf(r, sp));
      if (d.type === 'gate') out({ [ID]: id, phase: p, name: d.name, type: t('type.gate'), freezesCode: !!d.freezesCode,
        signoffs: wf.lanes[r.lane].signoffs?.[p] ?? [], summary: gateSummary(r, p), ...(covers ? { testExceptions: testExceptions(r) } : {}),
        action: t('next.gateAction', { phase: p }) });
      // past the retry limit, a person decides whether to try again
      const ko = koInARow(r, p);
      const ask = retryDecision(wf, ko) === 'ask-person' ? { askPerson: true, message: t('next.askPerson', { phase: p, count: ko, max: wf.maxRetries }) } : {};
      const task = groupOf(r, p) ? { task: tasksOf(r).find((x) => x.id === r.task) ?? { id: r.task } } : {};
      if (d.type === 'check') out({ [ID]: id, lane: r.lane, phase: p, name: d.name, type: t('type.check'), ...task,
        commands: d.command ? [d.command] : wf.checks, action: t('next.checkAction', { phase: p }), ...ask });
      out({ [ID]: id, lane: r.lane, phase: p, name: d.name, type: t('type.agent'), ...task, agent: d.agent, mode: d.mode || null, steps: d.steps || null,
        inputs: { [ID]: id, changeId: r.changeId, lane: r.lane, ...wf.lanes[r.lane].inputs, baseBranch: r.baseBranch, protectedBranches: wf.protectedBranches },
        preCheck: d.preCheck ? `evidence.mjs verify --project . --change ${r.changeId}` : null,
        requiredEvidence: requiredEvidence(r, p).map((a) => `${relRunDir(r, p)}/${a}.json`),
        then: `govern.mjs complete ${p}`, ...ask });
    }
    case 'complete': {
      const p = phaseArg();
      const r = load(recordId());
      if (r.phase !== p) refuse(t('phase.notCurrent', { current: r.phase, phase: p }));
      const d = phaseDef(r, p);
      if (d.type === 'gate') refuse(t('complete.isGate', { phase: p }));
      const problems = d.type === 'check' ? runChecks(r, d) : [];
      problems.push(...checkEvidence(r, p));
      // a lane without the freezing gate has nothing frozen to check
      if (d.checkFrozenSince && lanePhases(r).includes(d.checkFrozenSince)) problems.push(...frozenViolations(r, d.checkFrozenSince));
      if (d.preCheck === 'evidence-verify' && existsSync(runDir(ctx, r.changeId))) {
        for (const e of verifyChange(ctx, r.changeId)) {
          if (e.auxiliary || (e.valid && !e.stale) || requiredEvidence(r, p).includes(e.agent)) continue;
          problems.push(e.valid ? t('evidence.stale', { agent: e.agent, reason: e.staleReason, changed: e.changedInScope?.length ? ': ' + e.changedInScope.slice(0, 5).join(', ') : '' })
            : t('evidence.invalidJson', { agent: e.agent ?? e.file }));
        }
      }
      if (problems.length) {
        log(r, 'complete-refused', { phase: p, problems });
        // A phase that sends its work back by itself, when its own evidence failed, while it is within the retry limit;
        // past it, a person decides
        const failed = requiredEvidence(r, p).some((a) => failsFor(readEvidence(r, a, p), liveExceptions(r)).length);
        const to = flowOf(r).returns[p];
        if (d.onFail === 'return' && failed && to && koInARow(r, p) <= wf.maxRetries) {
          log(r, 'returned', { phase: p, to });
          goBack(r, to);
          save(r);
          refuse(t('complete.returned', { phase: p, to }), { missing: problems, returnedTo: to });
        }
        save(r);
        refuse(t('complete.refused', { phase: p }), { missing: problems });
      }
      log(r, 'phase-completed', { phase: p });
      finishPhase(r, p);
      save(r);
      out({ ok: true, completed: p, nextPhase: r.phase, status: r.status });
    }
    case 'approve': {
      const p = phaseArg();
      const by = person(opt('--by'));
      if (!by) usage(t('approve.usage'));
      const r = load(recordId());
      if (r.phase !== p) refuse(t('phase.notCurrent', { current: r.phase, phase: p }));
      const d = phaseDef(r, p);
      if (d.type !== 'gate') refuse(t('approve.notGate', { phase: p }));
      const signoffs = wf.lanes[r.lane].signoffs?.[p] ?? [];
      for (const name of signoffs) if (!opt(`--${name}`)) refuse(t('approve.signoff', { lane: r.lane, phase: p, name }));
      const summaryProblems = [];
      for (const sp of expandGroups(r, d.summaryOf || [])) {
        if (lanePhases(r).includes(sp) && phaseDef(r, sp).type !== 'gate') summaryProblems.push(...checkEvidence(r, sp, { requireFresh: true }), ...earlierTasksEvidence(r, sp));
      }
      if (summaryProblems.length) refuse(t('approve.evidence'), { missing: summaryProblems });
      const st = legacyStamp(ctx);
      const g = { phase: p, decision: 'approved', by, at: now(), commit: st.head, diffHash: st.diffHash, notes: opt('--notes') || '',
        ...Object.fromEntries(signoffs.map((name) => [name, opt(`--${name}`)])) };
      if (d.freezesCode) {
        g.snapshot = snapshot();
        // the version files are kept whole even when they don't differ from the base yet, so a later bump can pass
        const kept = [...new Set(versionFiles(ctx))].filter((f) => existsSync(join(PROJECT, f)));
        g.contents = Object.fromEntries(kept.map((f) => [f, readFileSync(join(PROJECT, f), 'utf8')]));
      }
      r.gates.push(g);
      log(r, 'gate-approved', { phase: p, by });
      finishPhase(r, p);
      save(r);
      out({ ok: true, approved: p, by, nextPhase: r.phase, status: r.status });
    }
    case 'reject': {
      const p = phaseArg();
      const by = person(opt('--by')), reason = opt('--reason');
      if (!by || !reason) usage(t('reject.usage'));
      const r = load(recordId());
      if (r.phase !== p) refuse(t('phase.notCurrent', { current: r.phase, phase: p }));
      // the lane's own return, which already falls back to the nearest earlier phase the lane keeps
      const to = opt('--to') || flowOf(r).returns[p] || p;
      const list = lanePhases(r);
      if (!list.includes(landing(r, to))) refuse(t('reject.notInLane', { phase: to, lane: r.lane }));
      if (list.indexOf(landing(r, to)) > list.indexOf(p)) refuse(t('reject.forward'));
      r.gates.push({ phase: p, decision: 'rejected', by, at: now(), reason, returnTo: to });
      log(r, 'rejected', { phase: p, by, reason, to });
      goBack(r, to);
      save(r);
      out({ ok: true, rejected: p, returnedTo: to, reason });
    }
    case 'lane': {
      const lane = pos[0], by = person(opt('--by'));
      if (!Object.hasOwn(wf.lanes, lane || '') || !by) usage(t('lane.usage'));
      const r = load(recordId());
      const up = wf.laneOrder.indexOf(lane) > wf.laneOrder.indexOf(r.lane);
      if (!up && !flag('--allow-downgrade')) refuse(t('lane.downgrade', { from: r.lane, to: lane }));
      const from = r.lane;
      r.lane = lane;
      log(r, 'lane-changed', { from, to: lane, by, reason: opt('--reason') || '' });
      // the first phase of the new lane that wasn't completed; with none, the new lane has ended
      const done = new Set(Object.entries(r.metrics.phases).filter(([, m]) => m.completedAt).map(([k]) => k));
      const target = lanePhases(r).find((x) => !done.has(x));
      if (r.phase != null && target !== r.phase) addVisit(r, r.phase);
      if (target === undefined) {
        if (r.phase != null) log(r, 'lane-completed');
        r.phase = null;
        r.status = flowOf(r).close ? 'closing' : 'ready-to-close';
      } else if (target !== r.phase) {
        if (groupOf(r, target) && r.task == null) r.task = (firstTaskOf(r, groupOf(r, target)) ?? tasksOf(r).at(-1)).id;
        enterPhase(r, target);
      }
      save(r);
      out({ ok: true, lane, from, phase: r.phase });
    }
    case 'except': {
      const rule = opt('--rule'), reason = opt('--reason'), by = person(opt('--by')), until = opt('--until');
      if (!rule || !reason || !by) usage(t('except.usage'));
      if (until && !/^\d{4}-\d{2}-\d{2}$/.test(until)) usage(t('except.until'));
      const r = load(recordId());
      r.exceptions.push({ rule, reason, approvedBy: by, at: now(), scope: opt('--scope') || null, until: until || null });
      log(r, 'exception-added', { rule, by });
      save(r);
      out({ ok: true, exception: rule });
    }
    case 'scope': {
      if (wf.sdd === 'none') refuse(t('scope.noSdd'));
      const r = load(recordId());
      const folder = `openspec/changes/${r.changeId}`;
      const docs = ['tasks.md', 'design.md', 'proposal.md'].map((f) => join(PROJECT, folder, f)).filter(existsSync)
        .map((f) => readFileSync(f, 'utf8')).join('\n');
      if (!docs) refuse(t('scope.noDocs', { change: r.changeId }));
      const changed = changedFiles();
      const unmapped = changed.filter((f) => !f.startsWith(`${folder}/`) && !matchesAny(wf.scopeIgnore, f)).filter((f) => {
        const base = f.split('/').pop();
        const stem = base.replace(/\.[^.]+$/, '') || base;
        return !docs.includes(f) && !docs.includes(base) && !docs.includes(stem);
      });
      out({ ok: unmapped.length === 0, changed: changed.length, unmapped, note: t(unmapped.length ? 'scope.unmapped' : 'scope.ok') }, unmapped.length ? 1 : 0);
    }
    case 'close': {
      const r = load(recordId());
      if (!['closing', 'ready-to-close'].includes(r.status)) refuse(t('close.tooEarly', { status: r.status }));
      const problems = [];
      const close = flowOf(r).close;
      if (close) {
        for (const agent of close.evidence || []) {
          const e = readEvidence(r, agent);
          if (e.missing) problems.push(t('close.missingEvidence', { agent }));
          else if (e.invalid || !e.status) problems.push(t('evidence.contract', { agent }));
          else if (['fail', 'blocked'].includes(e.status)) problems.push(t('close.badEvidence', { agent, status: e.status }));
        }
        for (const pattern of close.check?.exists || []) {
          const path = ctx.expand(pattern, { changeId: r.changeId });
          if (!globPaths(path).length) problems.push(t('close.notFound', { path }));
        }
        for (const pattern of close.check?.absent || []) {
          const path = ctx.expand(pattern, { changeId: r.changeId });
          if (globPaths(path).length) problems.push(t('close.stillThere', { path }));
        }
      }
      if (problems.length) refuse(t('close.refused'), { missing: problems });
      // the state of the frozen files at this moment: later work changes them too. It doesn't stop the close, because
      // the lane has ended and there is no phase to go back to
      r.frozenAtClose = freezingGates(r).flatMap((phase) => (frozenChanges(r, phase) ?? []).map((file) => ({ phase, file })));
      r.evidenceAtClose = Object.fromEntries(completedPhases(r).filter((p) => phaseDef(r, p)?.evidenceIf).map((p) => [p, evidenceToKeep(r, p)]));
      r.status = 'closed';
      r.closedAt = now();
      log(r, 'closed');
      save(r);
      out({ ok: true, closed: idOf(r), warnings: r.frozenAtClose.map((x) => frozenIssue(x.file, x.phase)) });
    }
    case 'audit': {
      const r = load(recordId());
      const issues = [];
      const list = lanePhases(r);
      const order = allPhases(wf.phases).map((x) => x.id);
      const done = completedPhases(r);
      for (const p of done) {
        const d = phaseDef(r, p);
        if (!d) continue;
        if (d.type === 'gate' && !r.gates.some((g) => g.phase === p && g.decision === 'approved')) issues.push(t('audit.noApproval', { phase: p }));
        if (d.type === 'agent' || d.type === 'check') {
          // once closed, the change's own folders may have moved (an archive): only check freshness and files while open
          const open = r.status !== 'closed';
          for (const problem of [...checkEvidence(r, p, { requireFresh: open, checkFiles: open }), ...earlierTasksEvidence(r, p)]) {
            issues.push(t('audit.phaseProblem', { phase: p, problem }));
          }
        }
      }
      for (const g of r.gates.filter((x) => x.decision === 'approved')) if (!g.by) issues.push(t('audit.noApprover', { phase: g.phase }));
      const frozen = freezingGates(r).filter((p) => r.phase === null || order.indexOf(r.phase) > order.indexOf(p));
      const closed = r.status === 'closed';
      const counts = closed ? afterClose(r) : () => true;
      for (const p of frozen) issues.push(...frozenViolations(r, p, counts));
      issues.push(...(r.frozenAtClose ?? []).map((x) => frozenIssue(x.file, x.phase)));
      // closed before `close` recorded its state, and this branch can't tell
      const depends = frozen.length || done.some((p) => phaseDef(r, p)?.evidenceIf?.changed);
      const note = closed && depends && !r.evidenceAtClose && branch() !== r.branch ? { note: t('audit.notChecked', { branch: r.branch }) } : {};
      const outside = r.history.filter((h) => h.event === 'phase-entered').map((h) => h.phase).filter((p) => !list.includes(p));
      if (outside.length) issues.push(t('audit.outOfLane', { phases: [...new Set(outside)].join(', ') }));
      const expired = r.exceptions.filter((e) => e.until && e.until < now().slice(0, 10)).map((e) => e.rule);
      if (expired.length) issues.push(t('audit.expired', { rules: expired.join(', ') }));
      // a file changed both before and after closing is reported once
      const unique = [...new Set(issues)];
      out({ ok: unique.length === 0, [ID]: idOf(r), lane: r.lane, status: r.status, issues: unique, ...note }, unique.length ? 1 : 0);
    }
    default:
      usage(t('usage'));
  }
}
