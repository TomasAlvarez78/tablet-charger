// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 engine/board.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// The board: where each change is in its flow, who works on it, how long each phase takes and what happened.
// It only reads <stateDir>/ (it never writes to the records).
//
//   board.mjs [--project <repo>] [--port 4747] [--open]     local web board (http://localhost:4747), refreshes itself
//   board.mjs --terminal [--once] [--project <repo>]         the same board in the terminal (Ctrl+C to quit)
//   board.mjs --html <file> [--project <repo>]               a static snapshot in one HTML file
//   Options: --slow <min> (default 20): when an agent phase without maxMinutes counts as slow.
import { spawn } from 'node:child_process';
import { createServer } from 'node:http';
import { existsSync, readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { basename, join, resolve as resolvePath } from 'node:path';
import { allPhases, resolve, WorkflowError } from '../lib/workflow.mjs';
import { loadContext } from './context.mjs';

const readJson = (f) => { try { return JSON.parse(readFileSync(f, 'utf8')); } catch { return null; } };
const asId = (v) => (v == null ? v : String(v));

/** Everything the board shows, read from the records, the evidence and the flow. */
export function boardState(ctx, { slow = 20 } = {}) {
  const { wf, t } = ctx;
  const govDir = join(ctx.stateDir, 'governance');
  const files = existsSync(govDir) ? readdirSync(govDir).filter((f) => f.endsWith('.json')) : [];
  const lanePhases = (lane) => {
    try {
      return resolve(wf, lane).phases.flatMap((p) => (p.type === 'per-task' ? p.phases.map((q) => q.id) : [p.id]));
    } catch (e) {
      if (e instanceof WorkflowError) return [];
      throw e;
    }
  };
  const records = files.map((f) => readJson(join(govDir, f))).filter((r) => r && (r.ticket || r.id)).map((r) => {
    // records of the old engine have numbers for phase ids
    const rec = { ...r, id: r.ticket ?? r.id, phase: asId(r.phase),
      gates: (r.gates || []).map((g) => ({ ...g, phase: asId(g.phase) })),
      history: (r.history || []).map((h) => ({ ...h, phase: asId(h.phase), to: asId(h.to) })) };
    const runDir = join(ctx.stateDir, 'runs', r.changeId || '');
    let evidence = [];
    if (r.changeId && existsSync(runDir)) {
      // the change's own folder and its task folders (per-task phases)
      const tasks = readdirSync(runDir, { withFileTypes: true }).filter((d) => d.isDirectory() && d.name.startsWith('task-')).map((d) => d.name);
      evidence = ['', ...tasks].flatMap((sub) => readdirSync(join(runDir, sub)).filter((f) => f.endsWith('.json') && f !== 'iterations.json')
        .map((f) => ({ file: sub ? `${sub}/${f}` : f, mtime: statSync(join(runDir, sub, f)).mtime.toISOString(), status: (readJson(join(runDir, sub, f)) || {}).status || null })))
        .sort((a, b) => b.mtime.localeCompare(a.mtime));
    }
    const iterations = (readJson(join(runDir, 'iterations.json')) || {}).runs?.length || 0;
    return { ...rec, lanePhases: lanePhases(r.lane), evidence, iterations };
  }).sort((a, b) => (a.status === 'closed') - (b.status === 'closed') || (b.updatedAt || '').localeCompare(a.updatedAt || ''));
  // the agent of an auditor phase is the flow's auditor, as resolve() gives it
  const owner = (p) => (p.agent === '{auditor}' ? wf.auditor : p.agent || null);
  const phases = Object.fromEntries(allPhases(wf.phases).map((p) => [p.id, { name: p.name, type: p.type, owner: owner(p), maxMinutes: p.maxMinutes ?? null }]));
  return { project: basename(ctx.project), now: new Date().toISOString(), slowMinutes: slow, lang: t.lang, govDir: `${wf.stateDir}/governance/`,
    close: wf.close ? { agent: wf.close.agent, mode: wf.close.mode ?? null } : null,
    texts: t.table('board.', 'event.', 'status.'), phases, tickets: records };
}

// ---------------------------------------------------------------- view model (shared by the web page and the terminal)
// Sent to the browser with toString(): it may use nothing from outside the function.
export function view(r, S, nowMs) {
  const T = (key, values = {}) => String(S.texts[key] ?? key).replace(/\{([A-Za-z0-9_]+)\}/g, (all, k) => (Object.hasOwn(values, k) ? values[k] : all));
  const ms = (a) => (a ? Date.parse(a) : null);
  const ph = (p) => S.phases[String(p)] || { name: T('board.phase', { phase: p }), type: 'agent' };
  const m = (p) => (r.metrics && r.metrics.phases && r.metrics.phases[p]) || {};
  const hist = r.history || [];
  const closedAt = (hist.find((h) => h.event === 'closed') || {}).at;
  const steps = r.lanePhases.map((p) => {
    const mm = m(p), d = ph(p), current = r.phase === p && r.status !== 'closed';
    const done = !current && mm.completedAt && (!mm.enteredAt || mm.completedAt >= mm.enteredAt);
    const start = ms(mm.enteredAt), end = done ? ms(mm.completedAt) : current ? nowMs : null;
    const prevSec = mm.totalSeconds != null && !done ? mm.totalSeconds : 0;
    const seconds = done ? (mm.totalSeconds ?? (start && end ? Math.max(0, (end - start) / 1000) : null))
      : current && start ? prevSec + Math.max(0, (nowMs - start) / 1000) : (mm.totalSeconds || null);
    const refusals = hist.filter((h) => h.event === 'complete-refused' && h.phase === p).length;
    const rejections = hist.filter((h) => h.event === 'rejected' && h.phase === p).length;
    return { p, name: d.name, type: d.type, owner: d.owner, state: done ? 'done' : current ? 'current' : 'pending',
      seconds, iterations: mm.iterations ?? null, refusals, rejections };
  });
  const cur = steps.find((s) => s.state === 'current') || null;
  let now = null;
  if (r.status === 'closed') now = { kind: 'closed', title: T('board.closedTitle'), detail: T('board.closedDetail') };
  else if (r.status === 'closing') now = { kind: 'agent', title: T('board.closing'), who: S.close ? S.close.agent : null,
    detail: T('board.closingDetail', { agent: S.close ? S.close.agent : '', mode: S.close && S.close.mode ? S.close.mode : '-' }) };
  else if (r.status === 'ready-to-close') now = { kind: 'agent', title: T('board.readyTitle'), who: T('board.orchestrator'), detail: T('board.readyDetail') };
  else if (cur) {
    const mm = m(cur.p);
    if (cur.type === 'gate') {
      const pres = hist.filter((h) => h.event === 'gate-presented' && h.phase === cur.p && h.at >= (mm.enteredAt || '')).pop();
      now = { kind: 'gate', title: `${cur.p} · ${cur.name}`, who: T('board.you'), detail: pres ? T('board.gateWaiting') : T('board.gatePreparing'),
        since: pres ? pres.at : mm.enteredAt };
    } else {
      const del = hist.filter((h) => h.event === 'phase-delegated' && h.phase === cur.p && h.at >= (mm.enteredAt || '')).pop();
      const refusedLast = hist.filter((h) => h.event === 'complete-refused' && h.phase === cur.p).pop();
      now = { kind: 'agent', title: `${cur.p} · ${cur.name}`, who: cur.owner, since: mm.enteredAt,
        detail: del ? T('board.agentWorking') : T('board.notDelegated'),
        refused: refusedLast && refusedLast.at >= (mm.enteredAt || '') ? (refusedLast.problems || []).slice(0, 3) : null,
        limitMin: ph(cur.p).maxMinutes ?? S.slowMinutes };
    }
  }
  const lastEvidence = r.evidence && r.evidence[0] ? r.evidence[0] : null;
  const totalSec = ((closedAt ? ms(closedAt) : nowMs) - ms(r.createdAt)) / 1000;
  return { steps, now, lastEvidence, totalSec };
}

export function describe(h, S) {
  const T = (key, values = {}) => String(S.texts[key] ?? key).replace(/\{([A-Za-z0-9_]+)\}/g, (all, k) => (Object.hasOwn(values, k) ? values[k] : all));
  const name = (p) => (S.phases[String(p)] || {}).name || T('board.phase', { phase: p });
  const by = h.by ? T('event.by', { name: h.by }) : '';
  switch (h.event) {
    case 'started': return T('event.started', { lane: h.lane, by });
    case 'phase-entered': return T('event.phase-entered', { phase: h.phase, name: name(h.phase) });
    case 'phase-delegated': return T('event.phase-delegated', { phase: h.phase, agent: h.agent });
    case 'gate-presented': return T('event.gate-presented', { phase: h.phase });
    case 'phase-completed': return T('event.phase-completed', { phase: h.phase });
    case 'complete-refused': return T('event.complete-refused', { phase: h.phase, count: (h.problems || []).length });
    case 'gate-approved': return T('event.gate-approved', { phase: h.phase, by: h.by });
    case 'rejected': return T('event.rejected', { phase: h.phase, by: h.by, reason: h.reason, to: h.to });
    case 'returned': return T('event.returned', { phase: h.phase, to: h.to });
    case 'lane-changed': return T('event.lane-changed', { from: h.from ? T('event.from', { lane: h.from }) : '', to: h.to ? T('event.to', { lane: h.to }) : '', by });
    case 'exception-added': return T('event.exception-added', { rule: h.rule ? ` (${h.rule})` : '', by });
    case 'lane-completed': return T('event.lane-completed');
    case 'branch-changed': return T('event.branch-changed', { branch: h.to });
    case 'closed': return T('event.closed');
    default: return h.event;
  }
}

// ---------------------------------------------------------------- terminal
function fmt(sec) {
  if (sec == null) return '';
  sec = Math.round(sec); const h = Math.floor(sec / 3600), mi = Math.floor((sec % 3600) / 60), s = sec % 60;
  return h ? `${h}h ${String(mi).padStart(2, '0')}m` : mi ? `${mi}m ${String(s).padStart(2, '0')}s` : `${s}s`;
}
const clock = (iso) => new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
function terminal(ctx, opts, once) {
  const { t } = ctx;
  const C = process.stdout.isTTY ? { b: '\x1b[1m', d: '\x1b[2m', g: '\x1b[32m', y: '\x1b[33m', c: '\x1b[36m', r: '\x1b[31m', x: '\x1b[0m' } : { b: '', d: '', g: '', y: '', c: '', r: '', x: '' };
  const draw = () => {
    const S = boardState(ctx, opts), nowMs = Date.now(), L = [];
    L.push(`${C.b}${t('board.header', { project: S.project })}${C.x}  ${C.d}${new Date().toLocaleTimeString()}${once ? '' : '  ' + t('board.quit')}${C.x}`, '');
    if (!S.tickets.length) L.push(`${C.d}${t('board.noRecords', { govDir: S.govDir })}${C.x}`);
    for (const r of S.tickets.filter((x) => x.status !== 'closed').concat(S.tickets.filter((x) => x.status === 'closed').slice(0, 3))) {
      const v = view(r, S, nowMs);
      L.push(`${C.b}${r.id}${C.x}  ${t('board.lane', { lane: r.lane })}  ·  ${r.branch || ''}  ·  ${t(`status.${r.status}`)}  ·  ${t('board.total')} ${fmt(v.totalSec)}`);
      L.push('  ' + v.steps.map((s) => (s.state === 'done' ? `${C.g}✓${s.p}${C.x}` : s.state === 'current' ? `${s.type === 'gate' ? C.y : C.c}${C.b}▶${s.p}${C.x}` : `${C.d}·${s.p}${C.x}`)).join('  '));
      if (v.now) {
        const el = v.now.since ? (nowMs - Date.parse(v.now.since)) / 1000 : null;
        const slow = v.now.kind === 'agent' && v.now.limitMin && el > v.now.limitMin * 60;
        L.push(`  ${C.b}${t('board.now')}:${C.x} ${v.now.title}${v.now.who ? '  ·  ' + v.now.who : ''}${el != null ? '  ·  ' + (slow ? C.r : '') + fmt(el) + C.x : ''}`);
        L.push(`  ${C.d}${v.now.detail}${slow ? ` ${C.r}${t('board.slow', { minutes: v.now.limitMin })}` : ''}${C.x}`);
        if (v.now.refused) L.push(`  ${C.r}${t('board.refusedBy')}: ${v.now.refused.join(' · ')}${C.x}`);
      }
      if (v.lastEvidence) L.push(`  ${C.d}${t('board.lastEvidence')}: ${v.lastEvidence.file} ${t('board.ago', { time: fmt((nowMs - Date.parse(v.lastEvidence.mtime)) / 1000) })}${C.x}`);
      for (const h of (r.history || []).slice(-4).reverse()) L.push(`  ${C.d}${clock(h.at)}  ${describe(h, S)}${C.x}`);
      L.push('');
    }
    process.stdout.write((once ? '' : '\x1b[2J\x1b[H') + L.join('\n') + '\n');
  };
  draw();
  if (!once) setInterval(draw, 2000);
}

// ---------------------------------------------------------------- web
const PAGE = (initial, lang, texts) => `<!DOCTYPE html>
<html lang="${lang}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${texts['board.title']}</title>
<style>
:root{--ink:#1f2933;--muted:#5b6670;--line:#dde3e8;--bg:#f6f8fa;--card:#fff;--agent:#2f6fb3;--agentbg:#e8f1fb;--you:#c27c0e;--youbg:#fff4dc;--ok:#2e8b57;--okbg:#e7f5ec;--orq:#1f8a7a;--bad:#b23b3b;--badbg:#fbeaea}
*{box-sizing:border-box}body{margin:0;font:14px/1.45 Inter,'Segoe UI',Helvetica,Arial,sans-serif;color:var(--ink);background:var(--bg)}
header{display:flex;align-items:center;gap:16px;padding:14px 28px;background:var(--card);border-bottom:1px solid var(--line);position:sticky;top:0;z-index:2}
header h1{font-size:17px;margin:0}header .proj{color:var(--muted)}header .upd{margin-left:auto;color:var(--muted);font-size:12.5px}
.dot{display:inline-block;width:8px;height:8px;border-radius:50%;background:var(--ok);margin-right:6px;vertical-align:1px}.dot.off{background:var(--bad)}
main{max-width:1180px;margin:0 auto;padding:22px 28px 40px}
.tabs{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:18px}.tab{border:1px solid var(--line);background:var(--card);border-radius:999px;padding:6px 14px;cursor:pointer;font:inherit;color:var(--ink)}
.tab.on{border-color:var(--ink);font-weight:600}.tab .st{font-size:11.5px;color:var(--muted);margin-left:6px}
.card{background:var(--card);border:1px solid var(--line);border-radius:14px;padding:20px 22px;margin-bottom:16px}
.head{display:flex;align-items:baseline;gap:12px;flex-wrap:wrap}.head .t{font-size:24px;font-weight:700}
.chip{font-size:12px;font-weight:600;padding:3px 10px;border-radius:999px;background:var(--bg);border:1px solid var(--line);color:var(--muted)}
.chip.lane{color:var(--agent);border-color:#bcd3ec;background:var(--agentbg)}.chip.closed{color:var(--ok);background:var(--okbg);border-color:#b9dfc8}
.head .meta{color:var(--muted)}.head .total{margin-left:auto;color:var(--muted)}.head .total b{color:var(--ink)}
.now{display:grid;grid-template-columns:1fr auto;gap:8px 24px;align-items:center;border-left:6px solid var(--agent)}
.now.gate{border-left-color:var(--you);background:linear-gradient(90deg,var(--youbg),#fff 60%)}.now.closed{border-left-color:var(--ok)}
.now .lbl{font-size:12px;font-weight:700;letter-spacing:.04em;color:var(--muted);text-transform:uppercase}
.now .title{font-size:20px;font-weight:700}.now .who{color:var(--muted)}.now .who b{color:var(--ink)}
.now .timer{font-size:34px;font-weight:700;font-variant-numeric:tabular-nums;text-align:right}.now .timer small{display:block;font-size:12px;font-weight:400;color:var(--muted)}
.bar{grid-column:1/-1;height:8px;background:var(--bg);border-radius:99px;overflow:hidden}.bar i{display:block;height:100%;background:var(--agent);border-radius:99px;transition:width .6s}
.bar.slow i{background:var(--bad)}.warn{grid-column:1/-1;color:var(--bad);font-weight:600}.refused{grid-column:1/-1;background:var(--badbg);color:var(--bad);border-radius:8px;padding:8px 12px;font-size:13px}
.pulse{display:inline-block;width:10px;height:10px;border-radius:50%;background:currentColor;margin-right:8px;animation:p 1.4s infinite}@keyframes p{50%{opacity:.25}}
.steps{display:flex;gap:0;overflow-x:auto;padding:6px 2px 2px}
.step{flex:1;min-width:96px;text-align:center;position:relative}.step:before{content:'';position:absolute;top:17px;left:-50%;width:100%;height:3px;background:var(--line);z-index:0}.step:first-child:before{display:none}
.step.done:before,.step.current:before{background:var(--ok)}
.circ{position:relative;z-index:1;width:36px;height:36px;margin:0 auto 6px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-weight:700;border:2px solid var(--line);background:#fff;color:var(--muted)}
.done .circ{background:var(--ok);border-color:var(--ok);color:#fff}.current .circ{background:var(--agent);border-color:var(--agent);color:#fff;box-shadow:0 0 0 5px var(--agentbg)}
.current.gate .circ{background:var(--you);border-color:var(--you);box-shadow:0 0 0 5px var(--youbg)}.pending.gate .circ{border-color:#e5c58f;color:var(--you)}
.step .n{font-size:12.5px;font-weight:600;line-height:1.25}.step .d{font-size:12px;color:var(--muted);font-variant-numeric:tabular-nums}.step .x{font-size:11.5px;color:var(--bad)}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}@media(max-width:860px){.grid{grid-template-columns:1fr}.now{grid-template-columns:1fr}.now .timer{text-align:left}}
h2{font-size:13px;letter-spacing:.04em;text-transform:uppercase;color:var(--muted);margin:0 0 12px}
.list{list-style:none;margin:0;padding:0}.list li{display:flex;gap:12px;padding:7px 0;border-top:1px solid var(--bg)}.list li:first-child{border-top:0}
.list time{color:var(--muted);font-variant-numeric:tabular-nums;min-width:118px;white-space:nowrap;font-size:12.5px}.ok{color:var(--ok);font-weight:600}.no{color:var(--bad);font-weight:600}
.empty{color:var(--muted);text-align:center;padding:60px 0}
.legend{display:flex;gap:16px;color:var(--muted);font-size:12.5px;margin-top:8px}.legend span:before{content:'';display:inline-block;width:10px;height:10px;border-radius:50%;margin-right:6px;vertical-align:-1px;background:var(--c)}
</style></head><body>
<header><h1>${texts['board.title']}</h1><span class="proj" id="proj"></span><span class="upd" id="upd"></span></header>
<main id="app"></main>
<script>
const LIVE = ${initial ? 'false' : 'true'};
const TEXTS = ${JSON.stringify(texts).replace(/</g, '\\u003c')};
let S = ${initial ? JSON.stringify(initial).replace(/</g, '\\u003c') : 'null'}, sel = null, lastOk = Date.now();
const view = ${view.toString()};
const describe = ${describe.toString()};
const T = (key, values = {}) => String(TEXTS[key] ?? key).replace(/\\{([A-Za-z0-9_]+)\\}/g, (all, k) => (Object.hasOwn(values, k) ? values[k] : all));
const esc = (s) => String(s ?? '').replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
function fmt(sec){ if(sec==null) return '—'; sec=Math.round(sec); const h=Math.floor(sec/3600), m=Math.floor(sec%3600/60), s=sec%60;
  return h? h+'h '+String(m).padStart(2,'0')+'m' : m? m+'m '+String(s).padStart(2,'0')+'s' : s+'s'; }
const hhmm = (iso) => { const d = new Date(iso); return d.toLocaleDateString([], {day:'2-digit',month:'2-digit'}) + ' ' + d.toLocaleTimeString([], {hour:'2-digit',minute:'2-digit'}); };
const statusTxt = (s) => TEXTS['status.' + s] || s;
function render(){
  if(!S) return;
  const nowMs = LIVE ? Date.now() : Date.parse(S.now);
  document.getElementById('proj').textContent = S.project;
  const age = Math.round((Date.now()-lastOk)/1000);
  document.getElementById('upd').innerHTML = LIVE ? '<span class="dot'+(age>10?' off':'')+'"></span>'+(age>10?esc(T('board.offline',{seconds:age})):esc(T('board.live'))) : esc(T('board.snapshotOf',{when:hhmm(S.now)}));
  const app = document.getElementById('app');
  if(!S.tickets.length){ app.innerHTML = '<div class="empty">'+T('board.empty')+'</div>'; return; }
  if(!sel || !S.tickets.some(t=>t.id===sel)) sel = S.tickets[0].id;
  const t = S.tickets.find(x=>x.id===sel), v = view(t, S, nowMs);
  let h = S.tickets.length < 2 ? '' : '<div class="tabs">' + S.tickets.map(x=>'<button class="tab'+(x.id===sel?' on':'')+'" data-t="'+esc(x.id)+'">'+esc(x.id)+'<span class="st">'+esc(statusTxt(x.status))+'</span></button>').join('') + '</div>';
  h += '<div class="card"><div class="head"><span class="t">'+esc(t.id)+'</span><span class="chip lane">'+esc(T('board.lane',{lane:t.lane}))+'</span><span class="chip'+(t.status==='closed'?' closed':'')+'">'+esc(statusTxt(t.status))+'</span>'
     + '<span class="meta">'+esc(t.branch||'')+'</span><span class="total">'+esc(T('board.totalTime'))+' <b>'+fmt(v.totalSec)+'</b></span></div></div>';
  const n = v.now;
  if(n){
    const el = n.since ? (nowMs-Date.parse(n.since))/1000 : null;
    const slow = n.kind==='agent' && n.limitMin && el > n.limitMin*60;
    h += '<div class="card now '+n.kind+'"><div><div class="lbl">'+esc(n.kind==='closed'?T('board.state'):T('board.now'))+'</div><div class="title">'+(n.kind!=='closed'?'<span class="pulse" style="color:'+(n.kind==='gate'?'var(--you)':'var(--agent)')+'"></span>':'')+esc(n.title)+'</div>'
       + '<div class="who">'+(n.who?'<b>'+esc(n.who)+'</b> · ':'')+esc(n.detail)+'</div></div>';
    if(el!=null) h += '<div class="timer">'+fmt(el)+'<small>'+esc(n.kind==='gate'?T('board.waiting'):T('board.inPhase'))+'</small></div>';
    if(n.kind==='agent' && n.limitMin && el!=null){ const pct=Math.min(100, el/(n.limitMin*60)*100);
      h += '<div class="bar'+(slow?' slow':'')+'"><i style="width:'+pct+'%"></i></div>';
      if(slow) h += '<div class="warn">'+esc(T('board.slowWeb',{minutes:n.limitMin}))+'</div>'; }
    if(n.refused && n.refused.length) h += '<div class="refused"><b>'+esc(T('board.refusedWeb'))+'</b> '+n.refused.map(esc).join(' · ')+'</div>';
    h += '</div>';
  }
  h += '<div class="card"><h2>'+esc(T('board.path'))+'</h2><div class="steps">' + v.steps.map(s=>'<div class="step '+s.state+(s.type==='gate'?' gate':'')+'"><div class="circ">'+(s.state==='done'?'✓':esc(s.p))+'</div>'
     + '<div class="n">'+esc(s.name)+'</div><div class="d">'+(s.seconds!=null?fmt(s.seconds):(s.type==='gate'?esc(T('board.youShort')):''))+'</div>'
     + ((s.refusals||s.rejections)?'<div class="x">'+(s.rejections?esc(T('board.rejections',{count:s.rejections})):'')+(s.refusals&&s.rejections?' · ':'')+(s.refusals?esc(T('board.retries',{count:s.refusals})):'')+'</div>':'')+'</div>').join('') + '</div>'
     + '<div class="legend"><span style="--c:var(--ok)">'+esc(T('board.legendDone'))+'</span><span style="--c:var(--agent)">'+esc(T('board.legendAgent'))+'</span><span style="--c:var(--you)">'+esc(T('board.legendPerson'))+'</span><span style="--c:var(--line)">'+esc(T('board.legendPending'))+'</span></div></div>';
  const gates = (t.gates||[]).slice().reverse();
  h += '<div class="grid"><div class="card"><h2>'+esc(T('board.approvals'))+'</h2>' + (gates.length ? '<ul class="list">' + gates.map(g=>'<li><time>'+hhmm(g.at)+'</time><span>'+esc(T('board.phase',{phase:g.phase}))+' · <span class="'+(g.decision==='approved'?'ok">'+esc(T('board.approved')):'no">'+esc(T('board.rejected')))+'</span> '+esc(T('board.byName',{name:g.by}))+(g.reason?' — '+esc(g.reason):'')+(g.notes?' — '+esc(g.notes):'')+'</span></li>').join('') + '</ul>' : '<div class="who" style="color:var(--muted)">'+esc(T('board.noApprovals'))+'</div>')
     + ((t.exceptions||[]).length ? '<h2 style="margin-top:16px">'+esc(T('board.exceptions'))+'</h2><ul class="list">'+t.exceptions.map(e=>'<li><time>'+hhmm(e.at)+'</time><span>'+esc(e.rule)+' — '+esc(e.reason)+' ('+esc(e.approvedBy)+')</span></li>').join('')+'</ul>' : '')
     + (v.lastEvidence ? '<h2 style="margin-top:16px">'+esc(T('board.lastEvidence'))+'</h2><div>'+esc(v.lastEvidence.file)+' · '+esc(T('board.ago',{time:fmt((nowMs-Date.parse(v.lastEvidence.mtime))/1000)}))+(v.lastEvidence.status?' · '+esc(v.lastEvidence.status):'')+'</div>' : '')
     + '</div>';
  const hist = (t.history||[]).slice(-14).reverse();
  h += '<div class="card"><h2>'+esc(T('board.activity'))+'</h2><ul class="list">' + hist.map(e=>'<li><time>'+hhmm(e.at)+'</time><span>'+esc(describe(e, S))+'</span></li>').join('') + '</ul></div></div>';
  app.innerHTML = h;
  app.querySelectorAll('.tab').forEach(b=>b.onclick=()=>{ sel=b.dataset.t; render(); });
}
async function poll(){ try{ const r = await fetch('/api/state',{cache:'no-store'}); if(r.ok){ S = await r.json(); lastOk = Date.now(); } }catch(e){} render(); }
if(LIVE){ poll(); setInterval(poll, 3000); setInterval(render, 1000); } else render();
</script></body></html>`;

function serve(ctx, opts, port, open) {
  const { t } = ctx;
  const texts = t.table('board.', 'event.', 'status.');
  const srv = createServer((req, res) => {
    if (req.url.startsWith('/api/state')) { res.writeHead(200, { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' }); return res.end(JSON.stringify(boardState(ctx, opts))); }
    if (req.url === '/' || req.url.startsWith('/?')) { res.writeHead(200, { 'content-type': 'text/html; charset=utf-8' }); return res.end(PAGE(null, t.lang, texts)); }
    res.writeHead(404); res.end();
  });
  srv.on('error', (e) => { console.error(e.code === 'EADDRINUSE' ? t('board.portBusy', { port, next: port + 1 }) : e.message); process.exit(2); });
  srv.listen(port, '127.0.0.1', () => {
    const url = `http://localhost:${port}`;
    console.log(t('board.serving', { project: basename(ctx.project), url }));
    if (open) {
      const [c, a] = process.platform === 'win32' ? ['cmd', ['/c', 'start', '', url]] : [process.platform === 'darwin' ? 'open' : 'xdg-open', [url]];
      // without a browser opener, the URL above is enough
      try { spawn(c, a, { stdio: 'ignore', detached: true }).on('error', () => {}).unref(); } catch { /* open it by hand */ }
    }
  });
}

export async function run(argv, { workflow }) {
  const opt = (n, d) => { const i = argv.indexOf(n); return i >= 0 && argv[i + 1] && !argv[i + 1].startsWith('--') ? argv[i + 1] : d; };
  const flag = (n) => argv.includes(n);
  let ctx;
  try {
    ctx = await loadContext({ workflow, project: opt('--project', process.cwd()) });
  } catch (e) {
    if (!(e instanceof WorkflowError)) throw e;
    console.error(e.message);
    process.exit(2);
  }
  const opts = { slow: Number(opt('--slow', 20)) };
  if (flag('--html')) {
    const file = resolvePath(opt('--html', 'board.html'));
    writeFileSync(file, PAGE(boardState(ctx, opts), ctx.t.lang, ctx.t.table('board.', 'event.', 'status.')));
    console.log(ctx.t('board.snapshotWritten', { file }));
  } else if (flag('--terminal')) terminal(ctx, opts, flag('--once'));
  else serve(ctx, opts, Number(opt('--port', 4747)), flag('--open'));
}
