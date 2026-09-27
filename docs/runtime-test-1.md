# Runtime test 1 — Unusual Achievements (mod id `unusualachievements`)

Tested branch `multiversion`, HEAD `92a8ecb` (port + review-1 done, dist jars built). Rig:
`E:\Prochee\Coding\MINECRAFT - TestRig\rig.ps1`. No mod source was changed during this session.
No emulator (ryujinx/yuzu/suyu/sudachi/citron/eden/cemu/dolphin/torzu) was ever running during
any rig run; checked before every call.

## Task 1 — base scenario matrix (`scenarios\unusualachievements.json`, join mode)

13/13 PASS. No scenario changes were needed (it already passed cleanly on the 26.2 baseline
jar per `reference-26.2.md`, and it passed unmodified on every ported jar too).

| MC version | Jar | Verdict | Checks | Results folder |
|---|---|---|---|---|
| 1.21 | `1.21-1.21.1` | PASS | 37/37 | `results\1.21\unusualachievements\20260927-155226-595\` |
| 1.21.1 | `1.21-1.21.1` | PASS | 37/37 | `results\1.21.1\unusualachievements\20260927-155334-576\` |
| 1.21.2 | `1.21.2-1.21.3` | PASS | 37/37 | `results\1.21.2\unusualachievements\20260927-155438-268\` |
| 1.21.3 | `1.21.2-1.21.3` | PASS | 37/37 | `results\1.21.3\unusualachievements\20260927-155541-229\` |
| 1.21.4 | `1.21.4` | PASS | 37/37 | `results\1.21.4\unusualachievements\20260927-155648-270\` |
| 1.21.5 | `1.21.5` | PASS | 37/37 | `results\1.21.5\unusualachievements\20260927-155754-713\` |
| 1.21.6 | `1.21.6-1.21.8` | PASS | 37/37 | `results\1.21.6\unusualachievements\20260927-155859-541\` |
| 1.21.7 | `1.21.6-1.21.8` | PASS | 37/37 | `results\1.21.7\unusualachievements\20260927-160001-677\` |
| 1.21.8 | `1.21.6-1.21.8` | PASS | 37/37 | `results\1.21.8\unusualachievements\20260927-160103-805\` |
| 1.21.9 | `1.21.9-1.21.10` | PASS | 37/37 | `results\1.21.9\unusualachievements\20260927-160206-651\` |
| 1.21.10 | `1.21.9-1.21.10` | PASS | 37/37 | `results\1.21.10\unusualachievements\20260927-160309-771\` |
| 1.21.11 | `1.21.11` | PASS | 37/37 | `results\1.21.11\unusualachievements\20260927-160413-110\` |
| 26.2 | `26.2` (ported) | PASS | 37/37 | `results\26.2\unusualachievements\20260927-160516-200\` |

No mod-side failures found in task 1. All results are in
`E:\Prochee\Coding\MINECRAFT - TestRig\results\` (relative paths above are relative to that root).

## Task 2 — extra scenario (`scenarios\unusualachievements-extra.json`, singleplayer mode)

Covers review-1's rig test list: G22 right-click sanity (bucket, bow, chest, chorus fruit last),
the 4 fixed-in-26.2-original achievements with positive + negative triggers
(`mooshroom_lightning`, `anvil_of_regret`, `friendly_fire_apology`, `own_tnt_death`), theme picker
and dev list screen (both confirmed not automatable, see below). Mode: **singleplayer** — the
unlock-assertion probe (`static_field` on `ServerLifecycleHooks.rarityTracker().unlockCounts`)
only reaches server statics because the integrated server shares the client JVM in singleplayer;
`server` mode has no client to press keys with, and `join` mode's server runs in a separate
process the rig's reflection probe can't reach.

### Scenario fix carried over from the previous session
The previous tester's diagnosis was right: chorus fruit's random teleport left RigBot at an
unpredictable position, and the chest check that used to run right after it (`setblock ~ ~ ~2`,
`tp ~ ~ ~ 0 40`) sometimes landed the chest in a wall, over a ledge, or somewhere the resulting
`tp`/`setblock` geometry didn't produce an openable chest — the 1.21.3 flake at old step #32
(`results\1.21.3\unusualachievements-extra\20260927-164030-435\`). Applied their planned fix:
**reordered the right-click sanity block to bucket → bow → chest → chorus fruit**, so chorus
fruit's teleport is now the *last* thing in that block and nothing downstream depends on RigBot's
position anymore. Confirmed clean on 1.21.11 immediately after the fix, and clean identically on
all 13 (jar, version) pairs below (right-click sanity block: 100% PASS, no other position-related
flake anywhere in the whole matrix).

### own_tnt_death — confirmed MOD bug, not a scenario bug
**Fixed in f666d8e; matrix re-run pending** (details: `docs/fix-2.md`, item E).

Every one of the 13 runs below reaches exactly the same point, cleanly: `mooshroom_lightning`
(positive + negative), `anvil_of_regret`, `friendly_fire_apology` (positive + negative) all PASS,
then the `own_tnt_death` **positive** probe fails at step #98
(`own_tnt_death IS unlocked when the igniter themself dies in their own TNT's blast`), with the
identical client-log ERROR on every single run:
```
[Server thread/ERROR]: unusualachievements: combat death listener failed and was contained (occurrence N)
java.lang.NullPointerException: Cannot invoke "net.minecraft.class_1799.method_7960()" because "weapon" is null
	at dev.semisaint.unusualachievements.fabric.listener.custom.CombatDeathAchievements.recordKillForTripleKill(CombatDeathAchievements.java:494)
	at dev.semisaint.unusualachievements.fabric.listener.custom.CombatDeathAchievements.onDeath(CombatDeathAchievements.java:355)
	at dev.semisaint.unusualachievements.fabric.listener.custom.CombatDeathAchievements.lambda$register$0(CombatDeathAchievements.java:136)
	at dev.semisaint.unusualachievements.util.Guard.run(Guard.java:25)
```
(e.g. `results\1.21.11\unusualachievements-extra\20260927-165528-653\client\report.json`,
`results\26.2\unusualachievements-extra\20260927-171426-122\client\report.json`.)

**Root cause, read from source** (`src\main\java\...\CombatDeathAchievements.java`):
`onDeath(victim, damageSource)` (line 347) sets `player = damageSource.getEntity() instanceof
ServerPlayer p ? p : null` (line 351) — for a TNT explosion, vanilla's `getEntity()` returns the
TNT's **owner** (the igniter), so for a self-kill `player` = the victim themself, non-null. Because
`player != null`, line 355 unconditionally calls `recordKillForTripleKill(player, damageSource,
currentTick)` (the `triple_kill` achievement's kill-weapon tracker) **before** any of the
victim-side checks further down the same method. Inside it, line 493 reads
`ItemStack weapon = damageSource.getWeaponItem();` and line 494 does `weapon.isEmpty()` with no
null check. For an explosion, vanilla's `getWeaponItem()` returns the **direct** source entity's
weapon — and the direct source of a TNT explosion is the `PrimedTnt` entity itself, which is not a
`LivingEntity`, so `getWeaponItem()` genuinely returns `null` (not `ItemStack.EMPTY`). The resulting
`NullPointerException` is caught by `Guard.run(DEATH_SITE, ...)` around the *entire* `onDeath` call
(registered once at `CombatDeathAchievements.java:135`), so everything after line 355 for that
death event — including the `own_tnt_death` check at lines 397-400 — never runs. Confirmed by log:
each run shows exactly 2 crash occurrences, matching the scenario's 2 explosion-credited deaths (the
`own_tnt_death` negative test, where a cow dies in the blast while RigBot is credited as the TNT's
owner, and the positive test, where RigBot dies in their own blast) — `anvil_of_regret` and
`friendly_fire_apology` never crash this path because their attacker (`FallingBlockEntity`,
`IronGolem`) is never a `ServerPlayer`, so `player` stays `null` and line 355 is skipped entirely.

This is **not** one of review-1's four already-fixed 26.2-original bugs — the fix for `own_tnt_death`
(crediting the victim, not "anyone whose TNT killed anything") is present and looks correct in the
code (lines 397-400). This is a **separate, new defect**, unrelated to `own_tnt_death`'s own logic:
an unguarded `null` from `DamageSource.getWeaponItem()` inside the unrelated `triple_kill`
tracker, which — because `Guard.run` wraps the whole `onDeath` method rather than each check
individually — silently aborts every check below it in the same death event. The negative test
"passes" for the wrong reason (the check never runs at all, not because the guard condition
correctly evaluates false), so it does not actually prove the negative-path logic is correct either.

**No stonecutter version conditional (`//? if`) exists anywhere in `onDeath`/
`recordKillForTripleKill`** (confirmed by reading the full file) — this code is identical on
every node. **Confirmed failing identically on all 13 (jar, version) pairs, including 26.2**
(the ported 26.2 build, `dist\unusualachievements-1.0+26.2.jar` — not the pre-port baseline jar;
see the note below on a dead-end in this session). Per the task's own instruction, the mod source
was **not** touched; this is recorded as evidence only.

**Practical effect beyond `own_tnt_death`:** the same crash would silently drop *any* check listed
after line 355 in `onDeath` — `cavalry_duel`, `blind_marksman`, `falling_star`, `trade_betrayal`,
`warden_ghost`, `dragon_no_totem`, `naked_king`, `hairs_breadth_duel` — for a death whose credited
attacker is a `ServerPlayer` but whose *direct* damage-source entity has no weapon item (any
explosion a player owns: TNT, and by the same mechanism likely bed/respawn-anchor explosions).
Those achievements weren't in this task's scope and weren't separately tested.

**Session dead-end, corrected:** the first attempt at the 26.2 run in this batch used
`baseline\26.2\unusualachievements-1.0.jar` (the pre-port reference jar from `reference-26.2.md`,
which predates review-1's fixes) instead of the ported `dist\unusualachievements-1.0+26.2.jar` —
it failed differently, at `mooshroom_lightning` (step #50), because that jar doesn't have fix A at
all. Re-run with the correct ported jar reproduced the exact same `own_tnt_death` pattern as every
other version (`results\26.2\unusualachievements-extra\20260927-171426-122\`). The two throwaway
runs against the wrong jar are `results\26.2\unusualachievements-extra\20260927-171100-033\` and
`...\20260927-171245-095\` — left on disk as normal rig output, not part of the matrix below.

### Not automatable (confirmed by reading source, not assumed)
- **Theme picker** (`ThemePickerScreen`). Only reachable via a real mouse click on the card's
  "Themes" `Button` (its constructor takes a `Consumer<String>` callback and is only ever
  constructed from that button's `onPress` lambda inside `AchievementCardScreen.init()` — no
  static factory). The rig's step vocabulary has `press_key`/`invoke_static`/`close_screen`, no
  click-at-coordinates step.
- **Dev list screen** (`DevAchievementListScreen` / `/uadev`). Has a public no-arg constructor but
  `invoke_static` only calls **static** methods, and no static factory exists — only
  `DevCommands.register()`'s client-side command handler constructs it directly. `/uadev` itself is
  registered via `ClientCommandRegistrationCallback` (client-side dispatcher); the rig's `cmd` step
  only reaches the server's dispatcher.
- **Controls screen** (Guard G11 label check), **chat-triggered achievements**
  (`single_question`, `last_words`), and **second-player scenarios** (`nothing_to_see`,
  "held by N of M", `hairs_breadth_duel`) — same rig-vocabulary gaps already documented in
  `docs\review-1.md`'s own "Needs a rig feature" section; not attempted again here.

### Results — all 13 (jar, version) pairs, singleplayer

Every run: right-click sanity (bucket/bow/chest/chorus-fruit-last) PASS, `mooshroom_lightning`
positive+negative PASS, `anvil_of_regret` PASS, `friendly_fire_apology` positive+negative PASS,
`own_tnt_death` negative PASS (for the wrong reason, see above) — **FAIL only** at the
`own_tnt_death` positive probe (step #98/105), confirmed mod bug. 98/105 steps PASS on every run.

| MC version | Jar | Verdict | Steps | Results folder |
|---|---|---|---|---|
| 1.21 | `1.21-1.21.1` | FAIL (mod bug) | 98/105 | `results\1.21\unusualachievements-extra\20260927-165738-626\` |
| 1.21.1 | `1.21-1.21.1` | FAIL (mod bug) | 98/105 | `results\1.21.1\unusualachievements-extra\20260927-165855-183\` |
| 1.21.2 | `1.21.2-1.21.3` | FAIL (mod bug) | 98/105 | `results\1.21.2\unusualachievements-extra\20260927-170009-671\` |
| 1.21.3 | `1.21.2-1.21.3` | FAIL (mod bug) | 98/105 | `results\1.21.3\unusualachievements-extra\20260927-170124-571\` |
| 1.21.4 | `1.21.4` | FAIL (mod bug) | 98/105 | `results\1.21.4\unusualachievements-extra\20260927-170240-351\` |
| 1.21.5 | `1.21.5` | FAIL (mod bug) | 98/105 | `results\1.21.5\unusualachievements-extra\20260927-170352-618\` |
| 1.21.6 | `1.21.6-1.21.8` | FAIL (mod bug) | 98/105 | `results\1.21.6\unusualachievements-extra\20260927-170506-039\` |
| 1.21.7 | `1.21.6-1.21.8` | FAIL (mod bug) | 98/105 | `results\1.21.7\unusualachievements-extra\20260927-170615-498\` |
| 1.21.8 | `1.21.6-1.21.8` | FAIL (mod bug) | 98/105 | `results\1.21.8\unusualachievements-extra\20260927-170725-109\` |
| 1.21.9 | `1.21.9-1.21.10` | FAIL (mod bug) | 98/105 | `results\1.21.9\unusualachievements-extra\20260927-170834-295\` |
| 1.21.10 | `1.21.9-1.21.10` | FAIL (mod bug) | 98/105 | `results\1.21.10\unusualachievements-extra\20260927-170948-231\` |
| 1.21.11 | `1.21.11` | FAIL (mod bug) | 98/105 | `results\1.21.11\unusualachievements-extra\20260927-165528-653\` |
| 26.2 | `26.2` (ported) | FAIL (mod bug) | 98/105 | `results\26.2\unusualachievements-extra\20260927-171426-122\` |

Note on 1.21.11 and 26.2: `gamerule doImmediateRespawn` was renamed to `gamerule immediate_respawn`
at the 1.21.11 node (confirmed by extracting `GameRules`/`class_1928`'s string constants from the
26.2 and 1.21.10/1.21.11 server jars — 1.21 through 1.21.10 keep the old name). The rig's `cmd` step
has no per-version branching and a mismatched gamerule name aborts the whole scenario, so the
committed `scenarios\unusualachievements-extra.json` keeps the pre-1.21.11 spelling (correct for
11 of 13 pairs) and the 1.21.11/26.2 runs above used a transient copy with the two `gamerule` lines
swapped to `immediate_respawn` (not committed; same approach the previous tester had already
planned and documented in the scenario's own description field).

## Task 4 — screenshot comparison against `reference-26.2.md`

Reference: `results\26.2\unusualachievements\20260924-172551-352\client\screenshots\` (pre-port
original 26.2 jar, `join` mode, from `reference-26.2.md`). Compared against, per version group, the
same-name screenshots from that group's Task 1 `join`-mode run on the **ported** jar (lowest version
of the group). All images were actually opened and visually compared, not inferred from probe data.

**Card** = `card-five-unlocks.png` (populated card, 5 unlocks, scrollbar visible). **About** =
`about-card.png`. **HUD** = `hud-unlock-1-gold.png` (gold-dot phase). **Theme** = the theme picker —
confirmed not automatable by this session too (see Task 2's "Not automatable" section): no
screenshot exists for it anywhere in this repo's rig results, on any version, 26.2 included.

| Version group | Card | About | Theme | HUD | First-pass remark |
|---|---|---|---|---|---|
| 1.21–1.21.1 | `results\1.21\unusualachievements\20260927-155226-595\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Card and about pixel-match the reference layering (crisp panel/text over a properly blurred+dimmed world, correct avatar, scrollbar) — review-1 finding #1 fix holds. HUD gold dot same size/position/color as reference. Bed model's side texture (white) differs from 26.2's (red-only) — vanilla content difference across MC versions, not the mod. |
| 1.21.2–1.21.3 | `results\1.21.2\unusualachievements\20260927-155438-268\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Same as above — card/about/HUD all match the reference cleanly; this is the range findings #2 and #4 (tint loss, blend-off) targeted, both look fixed (theme art elsewhere in the run showed no unfaded/full-color tiles; not re-checked here beyond the card). |
| 1.21.4 | `results\1.21.4\unusualachievements\20260927-155648-270\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Matches reference cleanly, same as above. Bed sides now black (vanilla texture, not mod-related). |
| 1.21.5 | `results\1.21.5\unusualachievements\20260927-155754-713\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Highest-risk version for findings #1/#2/#4/#5 (last node before the 1.21.6 rendering-API boundary) — all four checked elements match the reference with no visible artifacts. |
| 1.21.6–1.21.8 | `results\1.21.6\unusualachievements\20260927-155859-541\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Matches reference; this range is past finding #1's boundary (background drawn correctly by vanilla itself already) so no regression risk expected, none observed. |
| 1.21.9–1.21.10 | `results\1.21.9\unusualachievements\20260927-160206-651\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Matches reference. |
| 1.21.11 | `results\1.21.11\unusualachievements\20260927-160413-110\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Matches reference; bed renders as a solid red block with no separate base texture on this version (vanilla model change, not the mod). |
| 26.2 (ported) | `results\26.2\unusualachievements\20260927-160516-200\client\screenshots\card-five-unlocks.png` | `...\about-card.png` | N/A — not automatable | `...\hud-unlock-1-gold.png` | Ported 26.2 build vs. the pre-port 26.2 reference: card/about/HUD screenshots are effectively identical (same panel, same text, same gold dot) — expected, since this group's only source changes were the 4 achievement-trigger fixes (A–D) and the U+2009 thin-space restore, none of which touch these screens. |

All remarks above are this session's first-pass read only; the task brief says final visual
judgement is made by someone else — nothing here should be taken as a sign-off.

## Task 3 — server + singleplayer, base scenario, lowest version per jar

`scenarios\unusualachievements.json` (base scenario), modes `server` and `singleplayer`, once each,
on the lowest Minecraft version of every jar's range (1.21, 1.21.2, 1.21.4, 1.21.5, 1.21.6, 1.21.9,
1.21.11, 26.2). `join` mode was already covered on all 13 versions in Task 1.

`server` mode has no client at all (dedicated-server boot only — "proves common code never touches
client classes", `rig-usage.md` §1), so it runs a fixed 12-check boot/audit/setup/stop sequence
regardless of which scenario file is passed; the scenario's own steps (all client-side: `press_key`,
`screenshot`, probes) only execute in `singleplayer`/`join`. The base scenario was still passed on
every `server` run per the task's instruction.

The extra scenario (`unusualachievements-extra.json`) only supports `singleplayer` — its unlock
probes need the integrated server sharing the client JVM, and it has no server-only content — so
"the extra one where the mode supports it" is already fully covered by Task 2's singleplayer matrix,
which includes all 8 of these versions.

**Session correction:** the first pass of this batch used `baseline\26.2\unusualachievements-1.0.jar`
(the pre-port reference jar) for the 26.2 pair, same slip as in Task 2. It happened not to matter for
verdicts here — the base scenario's 5 achievements (`wrong_time`, `bell_ringer`, `just_because`,
`wrong_animal`, `polite_to_monsters`) are untouched by review-1's fixes A–D, so baseline and ported
26.2 behave identically for this specific scenario — but for consistency with Task 1 (which used the
ported jar) both 26.2 runs were redone with `dist\unusualachievements-1.0+26.2.jar` and are what's
recorded below. The two superseded baseline-jar runs are
`results\26.2\unusualachievements\20260927-172628-454\` (server) and `...\20260927-172645-359\`
(singleplayer), left on disk, not part of the table.

| MC version | Mode | Jar used | Verdict | Checks | Results folder |
|---|---|---|---|---|---|
| 1.21 | server | `dist\unusualachievements-1.0+1.21-1.21.1.jar` | PASS | 12/12 | `results\1.21\unusualachievements\20260927-171716-460\` |
| 1.21 | singleplayer | `dist\unusualachievements-1.0+1.21-1.21.1.jar` | PASS | 39/39 | `results\1.21\unusualachievements\20260927-171733-965\` |
| 1.21.2 | server | `dist\unusualachievements-1.0+1.21.2-1.21.3.jar` | PASS | 12/12 | `results\1.21.2\unusualachievements\20260927-171833-615\` |
| 1.21.2 | singleplayer | `dist\unusualachievements-1.0+1.21.2-1.21.3.jar` | PASS | 39/39 | `results\1.21.2\unusualachievements\20260927-171851-282\` |
| 1.21.4 | server | `dist\unusualachievements-1.0+1.21.4.jar` | PASS | 12/12 | `results\1.21.4\unusualachievements\20260927-171950-665\` |
| 1.21.4 | singleplayer | `dist\unusualachievements-1.0+1.21.4.jar` | PASS | 39/39 | `results\1.21.4\unusualachievements\20260927-172008-342\` |
| 1.21.5 | server | `dist\unusualachievements-1.0+1.21.5.jar` | PASS | 12/12 | `results\1.21.5\unusualachievements\20260927-172108-422\` |
| 1.21.5 | singleplayer | `dist\unusualachievements-1.0+1.21.5.jar` | PASS | 39/39 | `results\1.21.5\unusualachievements\20260927-172126-514\` |
| 1.21.6 | server | `dist\unusualachievements-1.0+1.21.6-1.21.8.jar` | PASS | 12/12 | `results\1.21.6\unusualachievements\20260927-172227-983\` |
| 1.21.6 | singleplayer | `dist\unusualachievements-1.0+1.21.6-1.21.8.jar` | PASS | 39/39 | `results\1.21.6\unusualachievements\20260927-172246-112\` |
| 1.21.9 | server | `dist\unusualachievements-1.0+1.21.9-1.21.10.jar` | PASS | 12/12 | `results\1.21.9\unusualachievements\20260927-172347-365\` |
| 1.21.9 | singleplayer | `dist\unusualachievements-1.0+1.21.9-1.21.10.jar` | PASS | 39/39 | `results\1.21.9\unusualachievements\20260927-172404-682\` |
| 1.21.11 | server | `dist\unusualachievements-1.0+1.21.11.jar` | PASS | 12/12 | `results\1.21.11\unusualachievements\20260927-172507-372\` |
| 1.21.11 | singleplayer | `dist\unusualachievements-1.0+1.21.11.jar` | PASS | 39/39 | `results\1.21.11\unusualachievements\20260927-172525-326\` |
| 26.2 | server | `dist\unusualachievements-1.0+26.2.jar` (ported) | PASS | 12/12 | `results\26.2\unusualachievements\20260927-205255-441\` |
| 26.2 | singleplayer | `dist\unusualachievements-1.0+26.2.jar` (ported) | PASS | 39/39 | `results\26.2\unusualachievements\20260927-205326-029\` |

**16/16 PASS.** No mod-side failures in either mode on any of the 8 lowest-per-jar versions.

## Status note (2026-09-27, end of this session)

An Opus agent has separately taken on fixing the `own_tnt_death`-blocking bug documented under
Task 2 (the null `DamageSource.getWeaponItem()` in `recordKillForTripleKill`) and will rebuild the
dist jars; the full extra-scenario matrix should be re-run once that lands, in a later session — not
done here per instruction. Tasks 3 and 4 above are otherwise complete for this session.
