---
name: xoom-flow
description: Takes a change of the Xoom photo frame through its flow, from the proposal to the archive - runs each phase with its agent, has agy audit it and presents each gate to a person. Use to start, continue or review a change or a fix that follows this flow.
---

# The xoom flow

You are the orchestrator. The engine (`govern.mjs`) decides what comes next; you do what it says, hand the work to
agents and ask a person at the gates. You don't do an agent's work yourself, and you don't skip or reorder phases.

The process is the one in the project's `AGENTS.md`. Read it first; if this skill says something else, tell the user.

## Fixed rules

- Only a person approves a gate, by name. An agent never does, and neither do you.
- No push, `--force` or `reset --hard`.
- No commits on protected branches.
- Evidence is never deleted. A new run adds evidence next to the old one.

Give these rules to every agent you start. Merging into `main` is the user's too: you only show the command.

## Paths

The change is made in a git worktree, and the user keeps using the project from the main folder. The commands run from the
main folder's copy of this skill, since the worktree may not have one. Below, and in the agents, these are absolute paths:

- `<main>`: the root of the user's repository;
- `<flow>`: this skill's folder;
- `<worktree>`: the change's worktree, next to the main folder: `<main>-<change>`.

`next` gives commands in short, like `govern.mjs complete code`. Run them as here, always with `--project`, `--change`
and `--json`: the answers named below are fields of that JSON.

```sh
node "<flow>/govern.mjs" next --project "<worktree>" --change <change> --json
node "<flow>/govern.mjs" status --project "<worktree>" --change <change> --json
node "<flow>/board.mjs" --project "<worktree>" --terminal --once
```

## Start

If the change already has a worktree (`git worktree list`), continue it with `next`.

1. Agree with the user on the change's name (kebab-case) and its lane:
   - `fix` brings back what a spec already says. Find the requirement in `openspec/specs/` and show it. If there is none, it
     is a `change`.
   - `change` is anything that changes what a spec says.

   Tell them that the flow spends Claude and agy credits.
2. Make the worktree, with a [Conventional Commits](https://www.conventionalcommits.org) type in the branch's name (`fix`,
   `feat`…), with this command:

   ```sh
   git -C "<main>" worktree add -b <type>/<change> "<worktree>" main
   ```

   It is outside the folder of this session: the user can allow it with `/add-dir`.
3. Check that git ignores the records and the evidence in the worktree, or they would end up in a commit:

   ```sh
   git -C "<worktree>" check-ignore -q .agents/xoom/x
   ```

   If it fails, stop, and don't start the change. Ask the user to add `.agents/xoom/` to `.git/info/exclude` in the main
   folder, which covers its worktrees too, and check again. A `.gitignore` works only once it is committed on `main`.
4. Start the change, and tell the user about any `warnings`:

   ```sh
   node "<flow>/govern.mjs" start --project "<worktree>" --change <change> --lane <lane> --json
   ```
5. Write what the user asked in `<worktree>/.agents/xoom/runs/<change>/request.md`, in their words and in Spanish; in a
   fix, also the requirement that it brings back, with its spec. The agents start from it and agy audits against it, so
   show it to the user first, and leave out anything private.

## Loop

Run `next`, do what it says, and run it again, until the change is closed. Never guess the next phase.

First look at `askPerson`. If it is true, stop: show its `message` and what failed, and wait for the user to say
what to do. To correct it, they [send it back](#sending-back). Then go by what `next` answers:

| Answer | What to do |
|---|---|
| `type` is `agente`, and `agent` isn't `agy` | [Agent phase](#agent-phase) |
| `type` is `agente`, and `agent` is `agy` | [Audit](#audit) |
| `type` is `chequeo` | Run `complete <phase>`. The engine runs the `commands` and writes the evidence. If it is refused with `returnedTo`, they failed and the flow already went back: go on with `next` |
| `type` is `gate-humano` | [Gate](#gate) |
| No `type`, and an `agent` with `then` | The change is approved, and is [closing](#close) |
| No `type`, and `action` is `govern.mjs close` | Run `close`: a fix has nothing to archive |
| `status` is `closed` | [After closing](#after-closing) |

### Agent phase

1. Start the subagent named in `agent`, and give it: `<worktree>` and `<flow>`, the change's name as its `changeId`, the
   phase, its `mode` if there is one, the `task` if there is one (it works on that task only), the path of `request.md`, and
   the fixed rules. If the work was sent back, also the reason: after the tests it is in `findings`, in `xoom-tester.json`; after an audit it is `answer`, in agy's
   evidence, and after the checks it is `output`, in `checks.json`.
2. When it ends, run the command in `then`. If it is refused, `missing` says why:
   - evidence is missing or stale: give the reason to the agent that leaves it, to check its work and leave it again;
   - an agent reported `fail` or `blocked`: show the user its findings and ask what to do.

   Don't write or edit an agent's evidence yourself.

For the `device` phase, first ask the user to connect the tablet by USB with debugging allowed, and wait. If the report is
`warn`, show each finding to the user and ask what they saw, before the last gate. If something is wrong, the change is
[sent back](#sending-back).

### Audit

agy only reads. Always start it with this script, never by hand: it makes the throwaway copy, chooses what is sent and
leaves the evidence. Leave out `--task` when `next` gives no `task`. It can take several minutes, so run it in the background.

```sh
node "<flow>/agy-audit.mjs" --project "<worktree>" --change <change> --task <task>
```

If it exits with 2, there was no audit, and it says why. Otherwise run the command in `then`:

- It is accepted. If `next` gave a `task` and the lane is `change`, check that task off in `openspec/changes/<change>/tasks.md` and add that to its commit, before
  you run `next`. The proposal's audit has no task, and a fix has no list of them.

  ```sh
  git -C "<worktree>" commit --amend --no-edit -- openspec/changes/<change>/tasks.md
  ```
- It is refused with `returnedTo`: agy said KO, and the flow already went back. Go on with `next`. The dev and the
  tester both see the task again, so give agy's reason to the two of them: either the code or the tests may be what is wrong.
- It is refused without `returnedTo`: agy couldn't judge it or didn't answer, or there were too many KO. Show the user why.

If you or the dev don't agree with a KO, don't argue with agy by trying again: ask the user.

### Sending back

A person can send the change back to an earlier phase, from any phase, with a reason:

```sh
node "<flow>/govern.mjs" reject <phase> --project "<worktree>" --change <change> --by "<name>" --reason "<reason>" --to <earlier> --json
```

Without `--to`, it goes where the flow says. From the last gate, a change goes back to the first task that isn't checked in
`tasks.md`, or to the last one if all are. To redo another task, first uncheck it there and commit that.

### Gate

1. Show the user the `summary`, what agy said, also the notes that don't block, and every entry of `testExceptions` with its
   reason. Say what is missing or failed; don't soften it. And also:
   - to approve the proposal: what will change, what is out of scope, and the tasks;
   - to approve merging: the commits and the files, with `git -C "<worktree>" log --stat main..HEAD`. If the change is big,
     offer a review by the `architecture-reviewer` agent. It spends credits, so start it only if they say yes, and give it `<worktree>`
     and the files that change.
2. Ask for a decision, and wait for an explicit answer in this conversation. Silence, an earlier approval or an agent's
   opinion is not an approval.
3. Record it with the name of the person who decided. Ask for the name if you don't know it. To reject,
   [send it back](#sending-back).

   ```sh
   node "<flow>/govern.mjs" approve <phase> --project "<worktree>" --change <change> --by "<name>" --json
   ```

### Close

Start the `agent` with its `mode`, as in an [agent phase](#agent-phase). Check that the evidence it left is from now, and not
the proposal's. Then close; if it is refused, show the user what is missing.

```sh
node "<flow>/govern.mjs" close --project "<worktree>" --change <change> --json
```

## After closing

1. Check the record: `issues` must be empty. If it isn't, show it to the user.

   ```sh
   node "<flow>/govern.mjs" audit --project "<worktree>" --change <change> --json
   ```
2. Copy the records and the evidence to the main folder. They are only in the worktree, and `git worktree remove` deletes
   them without a warning. The copy never replaces anything: if it fails because the change is already there,
   stop and tell the user.

   ```sh
   node -e "for (const p of process.argv.slice(3)) require('node:fs').cpSync(process.argv[1] + p, process.argv[2] + p, { recursive: true, force: false, errorOnExist: true })" "<worktree>/.agents/xoom/" "<main>/.agents/xoom/" "runs/<change>" "governance/<change>.json"
   ```
3. Show the user these commands, and don't run them:

   ```text
   git -C "<main>" merge --ff-only <type>/<change>
   git -C "<main>" worktree remove "<worktree>"
   git -C "<main>" branch -d <type>/<change>
   ```

If the user gives up a change halfway, copy its records in the same way before suggesting to remove the worktree.
