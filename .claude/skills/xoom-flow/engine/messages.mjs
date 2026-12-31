// agent-kit 876fbb9e4a9d30fde421ca2f12351c27d2c288c6 engine/messages.mjs (a copy: don't edit it, run scripts/sync-engine.mjs)
// Copyright 2026 Tomas Alvarez
// SPDX-License-Identifier: Apache-2.0
//
// Every text the engine shows, once per language. The es texts are the ones the engine had before it moved into the
// kit, so a pack that speaks Spanish sees the same output. {name} is filled in from the values given; any other brace,
// like {json,md}, is plain text.

export const TEXTS = {
  // ---------- govern: output and usage
  refused: { es: '✗ RECHAZADO: {reason}', en: '✗ REFUSED: {reason}' },
  usage: {
    es: 'Uso: govern.mjs start|status|next|complete|approve|reject|lane|except|scope|close|audit [...]  (ver encabezado del script)',
    en: 'Usage: govern.mjs start|status|next|complete|approve|reject|lane|except|scope|close|audit [...]  (see the README)',
  },
  'id.unknownTicket': {
    es: 'No se pudo determinar el ticket: usar --ticket <ticket> o una rama <ticket>/descripcion.',
    en: "Can't tell which ticket: use --ticket <ticket> or a branch <ticket>/description.",
  },
  'id.unknownChange': {
    es: 'No se pudo determinar el cambio: usar --change <nombre>.',
    en: "Can't tell which change: use --change <name>.",
  },
  'record.missing': {
    es: 'No existe registro para {id}. Iniciar con: govern.mjs start {startArgs} --lane <carril>',
    en: 'There is no record for {id}. Start with: govern.mjs start {startArgs} --lane <lane>',
  },

  // ---------- evidence checks
  'evidence.missing': { es: 'falta evidencia {agent}.json en {runDir}/', en: 'missing evidence {agent}.json in {runDir}/' },
  'evidence.invalidJson': { es: '{agent}.json no es JSON válido', en: "{agent}.json isn't valid JSON" },
  'evidence.contract': {
    es: '{agent}.json no cumple el contrato (escribirla con evidence.mjs write)',
    en: "{agent}.json doesn't follow the contract (write it with evidence.mjs write)",
  },
  'evidence.stale': {
    es: '{agent}: evidencia desactualizada ({reason}{changed}) → re-ejecutar ese agente',
    en: '{agent}: evidence is out of date ({reason}{changed}) → run that agent again',
  },
  'evidence.blocked': { es: '{agent}: status blocked', en: '{agent}: status blocked' },
  'evidence.fail': { es: '{agent}: status fail{uncovered}', en: '{agent}: status fail{uncovered}' },
  'evidence.uncovered': { es: ' (blockers sin excepción: {list})', en: ' (blockers without an exception: {list})' },
  'evidence.ofTask': { es: 'tarea {task}: {problem}', en: 'task {task}: {problem}' },
  'file.missing': { es: 'falta {file}', en: 'missing {file}' },
  'stamp.none': { es: 'sin sello', en: 'no stamp' },
  'stamp.legacy': { es: 'sello anterior (head + árbol completo)', en: 'old stamp (head + whole tree)' },
  'stamp.scopeChanged': { es: 'cambió el alcance {scope}', en: 'scope {scope} changed' },

  // ---------- freezing
  'freeze.noApproval': { es: 'no hay aprobación registrada del gate {phase}', en: 'gate {phase} has no recorded approval' },
  'freeze.changed': { es: '{file} cambió después de la aprobación del gate {phase}', en: '{file} changed after gate {phase} was approved' },

  // ---------- gate summary
  'summary.noEvidence': { es: '- {agent}: SIN EVIDENCIA', en: '- {agent}: NO EVIDENCE' },
  'summary.line': { es: '- {agent}: {status} — {summary}', en: '- {agent}: {status} — {summary}' },
  'summary.task': { es: '- tarea {task}: test {test} — {reason}', en: '- task {task}: test {test} — {reason}' },

  // ---------- start
  'start.usageTicket': { es: 'start requiere --ticket y --lane', en: 'start needs --ticket and --lane' },
  'start.usageChange': { es: 'start requiere --change o --title, y --lane', en: 'start needs --change or --title, and --lane' },
  'start.badTicket': { es: 'ticket inválido (formato ABC-12)', en: 'invalid ticket (format ABC-12)' },
  'start.badChange': { es: 'nombre de cambio inválido: {change} (kebab-case)', en: 'invalid change name: {change} (kebab-case)' },
  'start.badLane': { es: 'carril inválido: {lane} ({lanes})', en: 'invalid lane: {lane} ({lanes})' },
  'start.exists': { es: 'ya existe el registro de {id}', en: 'there is already a record for {id}' },
  'start.protected': {
    es: 'estás en la rama protegida {branch}: crear la rama {expected} antes de implementar',
    en: "you're on the protected branch {branch}: create the branch {expected} before writing code",
  },
  'start.ticketBranch': { es: '{id}/<descripcion>', en: '{id}/<description>' },
  'start.typeBranch': { es: '<tipo>/{id}', en: '<type>/{id}' },
  'start.otherBranch': {
    es: 'la rama {branch} no corresponde al ticket (esperado {expected})',
    en: "the branch {branch} doesn't match the ticket (expected {expected})",
  },

  // ---------- status and next
  'gate.line': { es: '{phase}:{decision} por {by} ({at})', en: '{phase}:{decision} by {by} ({at})' },
  'next.closed': { es: 'nada: ticket cerrado', en: 'nothing: the change is closed' },
  'next.noClose': { es: 'carril sin cierre ({lane})', en: 'lane without a closing step ({lane})' },
  'next.closeAction': { es: 'cierre', en: 'close' },
  'next.gateAction': {
    es: 'presentar el resumen y pedir decisión → govern.mjs approve {phase} --by <nombre>  |  govern.mjs reject {phase} --by <nombre> --reason "<motivo>"',
    en: 'show the summary and ask for a decision → govern.mjs approve {phase} --by <name>  |  govern.mjs reject {phase} --by <name> --reason "<reason>"',
  },
  'next.checkAction': {
    es: 'el motor corre los comandos al completar: govern.mjs complete {phase}',
    en: 'the engine runs the commands on complete: govern.mjs complete {phase}',
  },
  'next.askPerson': {
    es: 'la fase {phase} tuvo {count} KO seguidos (máximo {max}): parar y preguntar a una persona',
    en: 'phase {phase} had {count} KO in a row (at most {max}): stop and ask a person',
  },
  'type.gate': { es: 'gate-humano', en: 'human-gate' },
  'type.agent': { es: 'agente', en: 'agent' },
  'type.check': { es: 'chequeo', en: 'check' },

  // ---------- complete, approve, reject
  'phase.notCurrent': { es: 'la fase actual es {current}, no {phase}', en: 'the current phase is {current}, not {phase}' },
  'complete.isGate': { es: 'la fase {phase} es un gate humano: usar approve/reject', en: 'phase {phase} is a human gate: use approve/reject' },
  'complete.refused': { es: 'la fase {phase} no puede completarse', en: "phase {phase} can't be completed" },
  'complete.returned': { es: 'la fase {phase} falló: vuelve a {to}', en: 'phase {phase} failed: back to {to}' },
  'check.failed': { es: 'el comando {command} terminó con código {code}', en: 'the command {command} ended with code {code}' },
  'approve.usage': { es: 'approve requiere --by <nombre> (aprobación humana)', en: 'approve needs --by <name> (a person approves)' },
  'approve.notGate': { es: 'la fase {phase} no es un gate humano', en: "phase {phase} isn't a human gate" },
  'approve.signoff': {
    es: 'carril {lane}: el gate {phase} requiere --{name} "<{name}>"',
    en: 'lane {lane}: gate {phase} needs --{name} "<{name}>"',
  },
  'approve.evidence': {
    es: 'no se puede aprobar con evidencias faltantes, vencidas o fallidas',
    en: "can't approve with missing, stale or failed evidence",
  },
  'by.agent': {
    es: 'decide una persona: {name} es un agente del flujo',
    en: 'a person decides: {name} is an agent of the flow',
  },
  'reject.usage': { es: 'reject requiere --by y --reason', en: 'reject needs --by and --reason' },
  'reject.notInLane': { es: 'la fase {phase} no pertenece al carril {lane}', en: "phase {phase} isn't in lane {lane}" },
  'reject.forward': { es: 'reject sólo puede volver hacia atrás', en: 'reject can only go back' },

  // ---------- lane, except, scope, close, audit
  'lane.usage': { es: 'lane <carril> --by <nombre>', en: 'lane <lane> --by <name>' },
  'lane.downgrade': {
    es: 'bajar de {from} a {to} requiere --allow-downgrade (decisión humana explícita)',
    en: 'going down from {from} to {to} needs --allow-downgrade (an explicit decision by a person)',
  },
  'except.usage': { es: 'except requiere --rule --reason --by', en: 'except needs --rule --reason --by' },
  'except.until': { es: '--until va con formato AAAA-MM-DD', en: '--until takes the form YYYY-MM-DD' },
  'scope.noSdd': {
    es: 'scope compara con el change de OpenSpec, y este flujo no usa SDD',
    en: "scope compares with the OpenSpec change, and this flow doesn't use SDD",
  },
  'scope.noDocs': { es: 'no hay tasks/design/proposal en openspec/changes/{change}', en: 'there is no tasks/design/proposal in openspec/changes/{change}' },
  'scope.unmapped': {
    es: 'archivos modificados que ninguna tarea/diseño menciona: justificar en tasks.md o revertir',
    en: 'changed files that no task or design mentions: explain them in tasks.md or revert them',
  },
  'scope.ok': { es: 'todo archivo modificado está mencionado en el change', en: 'every changed file is mentioned in the change' },
  'close.tooEarly': {
    es: 'el ticket está en {status}; sólo se cierra al terminar el carril',
    en: 'the change is {status}; it closes only once the lane has ended',
  },
  'close.missingEvidence': { es: 'falta evidencia {agent}.json', en: 'missing evidence {agent}.json' },
  'close.badEvidence': { es: '{agent}: {status}', en: '{agent}: {status}' },
  'close.notFound': { es: 'no se encontró {path}', en: '{path} was not found' },
  'close.stillThere': { es: '{path} todavía existe', en: '{path} still exists' },
  'close.refused': { es: 'no se puede cerrar', en: "can't close" },
  'audit.noApproval': { es: 'fase {phase} completada sin aprobación registrada', en: 'phase {phase} completed without a recorded approval' },
  'audit.phaseProblem': { es: 'fase {phase}: {problem}', en: 'phase {phase}: {problem}' },
  'audit.noApprover': { es: 'gate {phase} sin aprobador', en: 'gate {phase} has no approver' },
  'audit.outOfLane': {
    es: 'fases fuera del carril en el historial: {phases} (cambio de carril registrado?)',
    en: 'phases outside the lane in the history: {phases} (was a lane change recorded?)',
  },
  'audit.notChecked': {
    es: 'la revisión no es completa (archivos congelados y evidencias que dependen de los archivos cambiados): se cerró antes de que `close` registrara esos datos. Para revisarlo todo, correr audit en la rama {branch}',
    en: 'this check is not complete (frozen files, and evidence that depends on changed files): the change was closed before `close` recorded that. To check everything, run audit on branch {branch}',
  },
  'audit.expired': { es: 'excepciones vencidas: {rules}', en: 'expired exceptions: {rules}' },

  // ---------- evidence.mjs
  'ev.usage': { es: 'Uso: evidence.mjs stamp|write|verify --project <repo> [...]', en: 'Usage: evidence.mjs stamp|write|verify --project <repo> [...]' },
  'ev.writeUsage': { es: 'write requiere --change --agent --file', en: 'write needs --change --agent --file' },
  'ev.invalid': { es: 'Evidencia inválida: {errors}', en: 'Invalid evidence: {errors}' },
  'ev.missingField': { es: 'falta {field}', en: 'missing {field}' },
  'ev.badStatus': { es: 'status inválido: {status}', en: 'invalid status: {status}' },
  'ev.agentKebab': { es: 'agent debe ser kebab-case', en: 'agent must be kebab-case' },
  'ev.findingFields': { es: 'finding sin severity/description', en: 'finding without severity/description' },
  'ev.written': { es: 'Evidencia escrita en {path}.{json,md}', en: 'Evidence written to {path}.{json,md}' },
  'ev.noDir': { es: 'No existe {dir}', en: '{dir} does not exist' },
  'ev.badJson': { es: 'JSON inválido', en: 'invalid JSON' },
  'md.date': { es: 'Fecha', en: 'Date' },
  'md.commit': { es: 'Commit', en: 'Commit' },
  'md.noCommits': { es: 'sin commits', en: 'no commits' },
  'md.dirty': { es: ' — con cambios sin commitear', en: ' — with uncommitted changes' },
  'md.status': { es: 'Estado', en: 'Status' },
  'md.summary': { es: 'Resumen', en: 'Summary' },
  'md.findings': { es: 'Hallazgos', en: 'Findings' },
  'md.table': { es: '| Severidad | Archivo:línea | Descripción | Recomendación |', en: '| Severity | File:line | Description | Recommendation |' },
  'md.commands': { es: 'Comandos ejecutados', en: 'Commands run' },
  'md.openQuestions': { es: 'Preguntas abiertas', en: 'Open questions' },
  'md.nextSteps': { es: 'Próximos pasos', en: 'Next steps' },
  'md.artifacts': { es: 'Artefactos', en: 'Artifacts' },

  // ---------- board (the web page gets these too, to format them in the browser)
  'board.title': { es: 'Gobernanza', en: 'Governance' },
  'board.phase': { es: 'Fase {phase}', en: 'Phase {phase}' },
  'board.closedTitle': { es: 'Ticket cerrado', en: 'Change closed' },
  'board.closedDetail': { es: 'Todas las fases completas y el cierre hecho.', en: 'Every phase is complete and the change is closed.' },
  'board.closing': { es: 'Cierre', en: 'Closing' },
  'board.closingDetail': { es: '{agent} en modo {mode}, para cerrar el ticket.', en: '{agent} in {mode} mode, to close the change.' },
  'board.readyTitle': { es: 'Listo para cerrar', en: 'Ready to close' },
  'board.orchestrator': { es: 'orquestador', en: 'orchestrator' },
  'board.readyDetail': { es: 'Falta ejecutar govern.mjs close.', en: 'govern.mjs close is still to run.' },
  'board.you': { es: 'Vos', en: 'You' },
  'board.gateWaiting': { es: 'Esperando tu decisión: aprobar o rechazar.', en: 'Waiting for your decision: approve or reject.' },
  'board.gatePreparing': { es: 'El orquestador está preparando el resumen para que decidas.', en: 'The orchestrator is preparing the summary for you to decide.' },
  'board.agentWorking': { es: 'El agente está trabajando.', en: 'The agent is working.' },
  'board.notDelegated': { es: 'El orquestador todavía no delegó esta fase.', en: "The orchestrator hasn't handed this phase over yet." },
  'event.started': { es: 'Ticket iniciado en carril {lane}{by}', en: 'Change started in lane {lane}{by}' },
  'event.by': { es: ' por {name}', en: ' by {name}' },
  'event.phase-entered': { es: 'Entró a la fase {phase} · {name}', en: 'Entered phase {phase} · {name}' },
  'event.phase-delegated': { es: 'Fase {phase} delegada a {agent}', en: 'Phase {phase} handed to {agent}' },
  'event.gate-presented': { es: 'Fase {phase}: resumen presentado, esperando decisión', en: 'Phase {phase}: summary shown, waiting for a decision' },
  'event.phase-completed': { es: 'Fase {phase} completada', en: 'Phase {phase} completed' },
  'event.complete-refused': { es: 'El control no dejó completar la fase {phase}: {count} pendiente(s)', en: "The check didn't let phase {phase} complete: {count} left" },
  'event.gate-approved': { es: 'Fase {phase} aprobada por {by}', en: 'Phase {phase} approved by {by}' },
  'event.rejected': { es: 'Fase {phase} rechazada por {by}: {reason} → vuelve a {to}', en: 'Phase {phase} rejected by {by}: {reason} → back to {to}' },
  'event.returned': { es: 'Fase {phase} falló: vuelve a {to}', en: 'Phase {phase} failed: back to {to}' },
  'event.lane-changed': { es: 'Carril cambiado{from}{to}{by}', en: 'Lane changed{from}{to}{by}' },
  'event.from': { es: ' de {lane}', en: ' from {lane}' },
  'event.to': { es: ' a {lane}', en: ' to {lane}' },
  'event.exception-added': { es: 'Excepción registrada{rule}{by}', en: 'Exception recorded{rule}{by}' },
  'event.lane-completed': { es: 'Todas las fases del carril completas', en: 'Every phase of the lane is complete' },
  'event.branch-changed': { es: 'Rama: {branch}', en: 'Branch: {branch}' },
  'event.closed': { es: 'Ticket cerrado', en: 'Change closed' },
  'board.header': { es: 'Gobernanza · {project}', en: 'Governance · {project}' },
  'board.quit': { es: '(Ctrl+C para salir)', en: '(Ctrl+C to quit)' },
  'board.noRecords': { es: 'No hay tickets en {govDir}. Se inicia con govern.mjs start.', en: 'There are no changes in {govDir}. Start one with govern.mjs start.' },
  'board.lane': { es: 'carril {lane}', en: 'lane {lane}' },
  'board.total': { es: 'total', en: 'total' },
  'board.now': { es: 'Ahora', en: 'Now' },
  'board.slow': { es: 'Tarda más de {minutes} min.', en: 'Taking more than {minutes} min.' },
  'board.refusedBy': { es: 'Rechazado por el control', en: 'Refused by the check' },
  'board.lastEvidence': { es: 'Última evidencia', en: 'Last evidence' },
  'board.ago': { es: 'hace {time}', en: '{time} ago' },
  'status.in-progress': { es: 'en curso', en: 'in progress' },
  'status.closing': { es: 'cerrando', en: 'closing' },
  'status.ready-to-close': { es: 'listo para cerrar', en: 'ready to close' },
  'status.closed': { es: 'cerrado', en: 'closed' },
  'board.offline': { es: 'sin conexión con el tablero ({seconds} s)', en: 'no connection to the board ({seconds} s)' },
  'board.live': { es: 'en vivo', en: 'live' },
  'board.snapshotOf': { es: 'Foto del {when}', en: 'Snapshot of {when}' },
  'board.empty': {
    es: '<b>No hay tickets todavía.</b><br>Cuando el orquestador ejecute <code>govern.mjs start</code>, el ticket aparece acá.',
    en: '<b>No changes yet.</b><br>When the orchestrator runs <code>govern.mjs start</code>, the change shows up here.',
  },
  'board.totalTime': { es: 'Tiempo total', en: 'Total time' },
  'board.state': { es: 'Estado', en: 'Status' },
  'board.waiting': { es: 'esperando', en: 'waiting' },
  'board.inPhase': { es: 'en esta fase', en: 'in this phase' },
  'board.slowWeb': {
    es: 'Tarda más de {minutes} min. Revisá el chat: puede estar trabado o esperando una respuesta tuya.',
    en: 'Taking more than {minutes} min. Check the chat: it may be stuck, or waiting for your answer.',
  },
  'board.refusedWeb': { es: 'El control rechazó completar la fase:', en: 'The check refused to complete the phase:' },
  'board.path': { es: 'Recorrido', en: 'Path' },
  'board.youShort': { es: 'vos', en: 'you' },
  'board.rejections': { es: '{count} rechazo(s)', en: '{count} rejection(s)' },
  'board.retries': { es: '{count} reintento(s)', en: '{count} retry(ies)' },
  'board.legendDone': { es: 'completa', en: 'complete' },
  'board.legendAgent': { es: 'agente trabajando', en: 'agent working' },
  'board.legendPerson': { es: 'decide una persona', en: 'a person decides' },
  'board.legendPending': { es: 'pendiente', en: 'pending' },
  'board.approvals': { es: 'Aprobaciones', en: 'Approvals' },
  'board.approved': { es: 'aprobada', en: 'approved' },
  'board.rejected': { es: 'rechazada', en: 'rejected' },
  'board.byName': { es: 'por {name}', en: 'by {name}' },
  'board.noApprovals': { es: 'Todavía no hubo aprobaciones.', en: 'No approvals yet.' },
  'board.exceptions': { es: 'Excepciones', en: 'Exceptions' },
  'board.activity': { es: 'Actividad', en: 'Activity' },
  'board.portBusy': { es: 'El puerto {port} está ocupado: probá con --port {next}', en: 'Port {port} is in use: try --port {next}' },
  'board.serving': { es: 'Tablero de gobernanza de {project}: {url}  (Ctrl+C para cerrar)', en: 'Governance board for {project}: {url}  (Ctrl+C to stop)' },
  'board.snapshotWritten': { es: 'Foto del tablero: {file}', en: 'Board snapshot: {file}' },
};

const PLACEHOLDER = /\{([A-Za-z0-9_]+)\}/g;

/** Fills {name} from `values`; a name without a value stays as it is. */
export const format = (text, values = {}) => text.replace(PLACEHOLDER, (all, name) => (Object.hasOwn(values, name) ? String(values[name]) : all));

/** The language the engine speaks for a flow's `language`: es or en, and en for any other. */
export const languageOf = (language) => (language === 'es' ? 'es' : 'en');

/** t(key, values) for one language. Throws on an unknown key, so a typo shows in tests rather than to a person. */
export function messages(language) {
  const lang = languageOf(language);
  const t = (key, values) => {
    if (!Object.hasOwn(TEXTS, key)) throw new Error(`no message "${key}"`);
    return format(TEXTS[key][lang], values);
  };
  t.lang = lang;
  /** The raw texts whose key starts with one of the prefixes, for the board's page. */
  t.table = (...prefixes) => Object.fromEntries(Object.entries(TEXTS).filter(([k]) => prefixes.some((p) => k.startsWith(p))).map(([k, v]) => [k, v[lang]]));
  return t;
}
