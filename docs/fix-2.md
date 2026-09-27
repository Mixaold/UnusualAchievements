# Fix 2 — Unusual Achievements multiversion port (1.21 … 1.21.11 + 26.2)

Two defects found by runtime test 1 (`docs/runtime-test-1.md`) are fixed here, on branch
`multiversion`. One is a bug of the 26.2 original, fixed on every node and listed separately as the
user asked. The other is a port bug on the 1.21–1.21.8 jars. Nothing was launched. The evidence is
`javap` on the Loom-mapped Minecraft jars in `.gradle\loom-cache` (plus the 26.2 sources jar), and the
rig logs and screenshots of runtime test 1. The fix is verified by one 8-node build and the static
link checker (see the end of this file). **The rig re-run is still pending.**

| # | Sev | Kind | Finding | Status |
|---|---|---|---|---|
| E | High | 26.2 original | A player-credited kill whose blow was not dealt by a held item or a fired arrow/trident (TNT, end crystal, fireball, snowball, potion, firework…) threw an NPE in the death listener. Every later check for that death was skipped, so `own_tnt_death` could never unlock | fixed |
| P1 | Low | port | 1.21–1.21.8: every card-list row was as tall as the tallest entry, which left an empty line under entries without a rarity line | fixed |

## E (High, 26.2 original) — death listener threw on kills without a weapon item

**What.** `CombatDeathAchievements.onDeath` sets `player = damageSource.getEntity() as ServerPlayer`.
When that is non-null, it first calls `recordKillForTripleKill`, the `triple_kill` weapon tracker. The
tracker did `damageSource.getWeaponItem().isEmpty()`. `getWeaponItem()` returns `null`, not an empty
stack, for many player-credited deaths. The resulting `NullPointerException` was caught by the one
`Guard.run` around the whole `onDeath`. It was logged (5 times per session, then silenced), and every
check after the tracker was skipped for that death.

**Evidence.**
- Rig: the same ERROR on all 13 (jar, version) pairs, `own_tnt_death` positive probe:
  `NullPointerException: Cannot invoke "...method_7960()" because "weapon" is null` at
  `recordKillForTripleKill` ← `onDeath` ← `Guard.run` (runtime-test-1, "own_tnt_death — confirmed MOD
  bug"; e.g. `results\26.2\unusualachievements-extra\20260927-171426-122\`).
- `javap -c DamageSource.getWeaponItem` is the same on all 8 nodes (1.21.1, 1.21.3, 1.21.4, 1.21.5,
  1.21.8, 1.21.10, 1.21.11, 26.2): `directEntity != null ? directEntity.getWeaponItem() : null`.
- `Entity.getWeaponItem()` is `return null` (javap 1.21.1, 1.21.5, 1.21.11, 26.2). The only
  overrides are `LivingEntity` (main-hand stack), `Player` (spin-attack stack, else main hand),
  `AbstractArrow` (`firedFromWeapon`, a nullable field) and `ThrownTrident` (its pickup stack). The
  method exists with the same shape on every node.
- 26.2 sources: primed TNT explodes with `explosion(primedTnt, owner)`, an end crystal with
  `explosion(crystal, attacker)`, and a fireball hits with `fireball(fireball, owner)`. In each case the
  direct entity is not a `LivingEntity`, so the weapon is `null` while the credited entity is the player.

**Who was affected.** Any death credited to a player whose blow came from something the player did
not hold or fire as an arrow or trident: the player's own primed TNT or TNT minecart, an end crystal
they hit, a ghast fireball they hit back, a snowball or egg, a splash or lingering potion, a wind
charge, a firework rocket. For those deaths these checks never ran:
- `own_tnt_death` — always, because this path is the only way to trigger it. That is how the rig
  found the bug. Its negative probe passed only because the check never ran.
- `last_words` and `insurance_speedrun` — when the dying player was killed by such a blow.
- the whole attacker block: `cavalry_duel`, `falling_star`, `trade_betrayal`, `warden_ghost`,
  `dragon_no_totem`, `naked_king`, `hairs_breadth_duel` (and `blind_marksman` for an arrow without a
  firing weapon).
- `pyromancers_handshake` — the creeper check also came after the tracker.

Not affected: deaths without a player attacker (falls, anvils, golems, lightning, drowning, mobs). This
corrects one guess in runtime-test-1: bed and respawn-anchor explosions are **not** affected. Their
source is `DamageSources.badRespawnPointExplosion(pos)`, which carries no entity (26.2 sources,
`BedBlock`). So `player` is null and the tracker never runs.

**Fix** (`CombatDeathAchievements.java`, no version conditions, identical on every node):
1. **`triple_kill` weapon type for a null weapon.** The achievement reads "Kill three mobs within 10
   seconds, using a different weapon type each time", and the original code already counts bare fists
   as a type (`"hand"`). A TNT or snowball kill is also a kill with a distinct weapon, and the thing
   that delivered the blow is that weapon. So when `getWeaponItem()` is null the category is now the
   direct entity's `EntityType` (primed TNT, snowball, fireball, …). It cannot collide with an `Item`
   or with `"hand"`. Several mobs killed by one blast share it and count once. Treating null as
   `"hand"` would merge explosions with fists, and skipping the kill would make TNT not count as a
   weapon while a fist does. If there is no direct entity either (vanilla never builds such a source
   with a player attacker), the kill is not recorded.
2. **Containment.** Every independent check in `onDeath` and `onDamage` now runs in its own
   `Guard.run`, with the same `Guard.Site` as before. See "Containment decision" below.

Normal path unchanged: when nothing throws, the same checks run in the same order with the same
conditions. The only new behaviour is that player-credited kills without a weapon item now count
toward `triple_kill` (by their direct entity's type) and no longer cancel the other checks.

**Versions.** All 8 nodes, i.e. Minecraft 1.21 … 1.21.11 and 26.2. The code has no Stonecutter
condition.

### Audit — same class of bug
- `getWeaponItem()`: that single call was the only use in the mod (client and server). It is fixed.
- Other nullable vanilla reads in the death/damage listeners, all safe:
  - `DamageSource.getEntity()`: 8 uses, all behind `instanceof`.
  - `Entity.getVehicle()`: behind `instanceof`.
  - `PlayerList.getPlayer(uuid)`, `SNOWBALL_THROWER.get`, `WARDENS_THAT_HIT_PLAYER.get`: null-checked.
  - `ServerLevel.getServer()`: never null.
- One call that can throw was left as is: `hasChannelingTrident` → `registry.getOrThrow(CHANNELING)`
  throws if a datapack removes Channeling. With the per-check guards, that can now only cost
  `lightning_farmer`, and without Channeling it could not be earned anyway.
- The other listeners were read too: interaction (use block / entity / item, trades, bedtime bomb),
  sleep, chat, block break, and the sustained-condition, lava and elytra polls. None reads a nullable
  vanilla value without a check.

### Containment decision
**Split per check:** `onDeath` (19 checks: 18 achievement checks plus the warden-map cleanup) and
`onDamage` (5 checks). **Left as they are:** the other
listeners.

The death and damage listeners are the ones whose input is an arbitrary `DamageSource`, from vanilla
or from any other mod. Its shape cannot be listed in advance, and this is where the real failure
happened. Their checks are independent of each other, and `onDeath` is where one exception in the first check cost
all 17 achievement checks after it.

Each check gets its own `Guard.run` with the **same** site (`combat death listener` /
`combat damage listener`). So a failure is still logged at most 5 times per site per session, and the
log line is unchanged. The outer `Guard.run` in `register()` stays; it now only covers the three
lines before the first check. The prelude and the `if (player == null) return;` gate are unchanged,
because a `return` inside a lambda would only leave that lambda.

The other multi-check listeners read only the player's own state and vanilla values that are never
null, and the audit found no unchecked nullable read in them. Splitting them would be churn without
a demonstrated failure. They are the next candidates if a failure ever shows up there.

### Not changed (separate, for a later decision)
**Self-kills reach the attacker checks.** When the credited attacker is the victim, `player == victim`
and the attacker block runs anyway. Two ways to get there: your own arrow falling back on you, and now
also your own TNT, which used to die in the NPE. So `falling_star`, or `hairs_breadth_duel` at half a
heart (ALLOW_DAMAGE arms it when "both" players are the same one), can be granted for killing
yourself. The self-kill also counts toward `triple_kill`.

This comes from the 26.2 original and was already reachable with a self-shot arrow. It is a separate
behaviour change and was not asked for here, so it is left alone. The rig's `own_tnt_death` scenario
(standing on the ground, full health) meets none of those conditions.

## P1 (Low, port) — card list rows padded to the tallest entry, 1.21–1.21.8

**What.** On the jars for Minecraft 1.21 … 1.21.8 (nodes 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8), every
row of the achievement card's list was as tall as the tallest entry. An entry without a rarity line
(e.g. "Bad Timing") therefore had an empty text line under it. Every row below was pushed down, by
about 18 px at GUI scale 2 per short entry above it. 1.21.9+ and 26.2 fit each row to its own text.

**Evidence.**
- Rig screenshots `card-five-unlocks.png`: 1.21 (`results\1.21\unusualachievements\20260927-155226-595`),
  1.21.5 (`…\20260927-155754-713`) and 1.21.6 (`…\20260927-155859-541`) show "Bell Ringer" at y≈401
  instead of y≈383. Compared with the 26.2 reference (`results\26.2\unusualachievements\20260924-172551-352`)
  and with 1.21.9 / 1.21.11 / 26.2 ported, which match exactly. "Bell Ringer" itself, which has a
  rarity line, has the same height everywhere.
- Source: the `<1.21.10` constructor passed `Entry.maxHeight(...)` (the tallest entry) as the list's
  `itemHeight`. On ≤1.21.8 `AbstractSelectionList` uses that one value for everything (javap on all 5
  old nodes):
  - row position: `getRowTop(i) = getY() + 4 - scroll + i*itemHeight + headerHeight`
  - content height: `getMaxPosition` on 1.21.1/1.21.3, `contentHeight` on 1.21.4–1.21.8
  - rendering: `renderListItems` passes `itemHeight - 4`
  - hit-testing: `getEntryAtPosition`, which is `final`
  - scroll-into-view: `ensureVisible`
  - wheel step: `itemHeight / 2`

  1.21.10 introduced per-entry heights (`addEntry(e, h)`).
- Review 1 (item 9) had accepted this as an API limit, because `getEntryAtPosition` is final. It is
  only an API limit if the callers of that method stay as they are. They can all be overridden.

**Fix** (`AchievementEntryListWidget.java`, only under `//? if <1.21.10`; 1.21.10+ and 26.2 are
unchanged):
- The old nodes now pass `SCROLL_RATE_BASIS` (24) as `itemHeight`, the same value 1.21.10+ passes as
  `defaultEntryHeight`. The wheel now moves 12 px per notch on every node; before, the old nodes
  moved half the tallest row.
- Overrides that use each row's own height, with 1.21.10's geometry (javap 1.21.10:
  `getFirstEntryY() = getY() + 2`, `repositionEntries`, `contentHeight() = sum + 4`, `scrollToEntry`):
  - `getRowTop` / `getRowBottom`: cumulative heights.
  - `getMaxPosition` (1.21.1/1.21.3) / `contentHeight` (1.21.4–1.21.8): sum of heights + 4, which
    gives the same maximum scroll as 1.21.10.
  - `renderListItems`: vanilla's loop, passing each row's own height.
  - `ensureVisible`: 1.21.10's `scrollToEntry`.
  - Hit-testing: `getHovered` (narration) and the click path. On 1.21.1/1.21.3 `mouseClicked` runs
    vanilla first (it also owns the scrollbar drag), then moves focus to the row that is really under
    the cursor. On 1.21.4–1.21.8 `getChildAt` answers from the same lookup.
- Every overridden signature was checked with javap on all 5 old nodes. `getMaxPosition` exists only
  on 1.21.1/1.21.3 and `contentHeight` from 1.21.4 on; `getScrollAmount` becomes `scrollAmount` at
  1.21.4; `getRowTop`/`getRowBottom` are protected on 1.21.1 and public later (overridden as public).
  `Entry.maxHeight` is gone.

**Versions.** Nodes 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 (Minecraft 1.21 … 1.21.8).

**Not changed.** The `/uadev` developer list (`DevAchievementListScreen.EntryList`) still uses the
tallest-row pitch on the old nodes. It is a developer screen, not part of the card, and was not part
of this finding.

## Build and link check
- **Commits:** source in `f666d8e`; `dist/` jars and these docs in the commit after it.
- **Build:** one Gradle invocation, all 8 nodes (`:1.21.1:build … :26.2:build --console=plain`,
  `-Xmx2G` from `gradle.properties`, JDK 25) → `BUILD SUCCESSFUL`. The "Failed to parse
  fabric.mod.json" lines at configuration time were already in the previous build's log
  (`build_review.log`), and are not new.
- **javap on every new jar:** `killWeaponCategory` is present on all 8 jars. There are 31
  `Guard.run` call sites in `CombatDeathAchievements` on every jar. `Entry.maxHeight` is gone.
- **Old-list-API jars (1.21-1.21.1 … 1.21.6-1.21.8):** the list overrides were remapped to the
  intermediary names of the vanilla methods they replace:
  - `getRowTop`/`getRowBottom`: `method_25337`/`method_25319`.
  - `renderListItems`: `method_25311`.
  - `getMaxPosition`: `method_25317` (1.21.1/1.21.3). `contentHeight`: `method_44395` (1.21.4+).
  - `mouseClicked`: `method_25402` (1.21.1/1.21.3). `getChildAt`: `method_19355` (1.21.4+).
  - `getHovered` and `ensureVisible` override through javac bridges (`method_37019`, `method_25328`)
    that call the specialised methods. The bridges carry no annotations.

  The 1.21.9-1.21.10, 1.21.11 and 26.2 jars contain none of this.
- **Link checker** (`MINECRAFT - TestRig\tools\linkcheck\linkcheck.ps1`), every jar against every
  Minecraft version in its range, 13 pairs:
  - 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10: 2 errors each.
    Both are the documented, harmless annotation-only `MISSING_CLASS org/jetbrains/annotations/Nullable`
    on the existing `getFocused` bridges of `AchievementEntryListWidget` and
    `DevAchievementListScreen$EntryList`.
  - 1.21.11 and 26.2: 0 errors.
  - No warnings on any pair, and no other finding.
- **Still to do:** the rig re-run.
  - `unusualachievements-extra`: `own_tnt_death` positive and negative. The negative now proves the
    check ran and returned false.
  - The base scenario's `card-five-unlocks.png` on 1.21, 1.21.5 and 1.21.6: "Bell Ringer" should be
    back at y≈383, as on the 26.2 reference.
