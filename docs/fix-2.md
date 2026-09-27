# Fix 2 — Unusual Achievements multiversion port (1.21 … 1.21.11 + 26.2)

Defects found by runtime test 1 (`docs/runtime-test-1.md`), plus two follow-ups found while fixing
them, are fixed here on branch `multiversion`. E and E2 are bugs of the 26.2 original, fixed on every
node and listed separately as the user asked. P1 and P2 are port bugs on the 1.21–1.21.8 jars.
Nothing was launched. The evidence is `javap` on the Loom-mapped Minecraft jars in
`.gradle\loom-cache` (plus the 26.2 sources jar), and the rig logs and screenshots of runtime test 1.
The fixes are verified by an 8-node build and the static link checker (see the end of this file).
**The rig re-run is still pending.**

| # | Sev | Kind | Finding | Status |
|---|---|---|---|---|
| E | High | 26.2 original | A player-credited kill whose blow was not dealt by a held item or a fired arrow/trident (TNT, end crystal, fireball, snowball, potion, firework…) threw an NPE in the death listener. Every later check for that death was skipped, so `own_tnt_death` could never unlock | fixed |
| E2 | Low | 26.2 original | A player killed by their own arrow, TNT etc. was treated as having killed someone: the attacker-side checks ran with the victim as the attacker (`falling_star`, `hairs_breadth_duel`, `triple_kill`, …), and `lightning_farmer` could go to the lightning's own victim | fixed |
| P1 | Low | port | 1.21–1.21.8: every card-list row was as tall as the tallest entry, which left an empty line under entries without a rarity line | fixed |
| P2 | Low | port | 1.21–1.21.8: the same in the `/uadev` developer list | fixed |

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
**Split per check:** `onDeath` (18 achievement checks, plus the warden-map cleanup, which since E2
also has its own guarded call on the self-kill path) and `onDamage` (5 checks). **Left as they are:**
the other listeners.

The death and damage listeners are the ones whose input is an arbitrary `DamageSource`, from vanilla
or from any other mod. Its shape cannot be listed in advance, and this is where the real failure
happened. Their checks are independent of each other, and in `onDeath` one exception in the first
check cost all 17 achievement checks after it.

Each check gets its own `Guard.run` with the **same** site (`combat death listener` /
`combat damage listener`). So a failure is still logged at most 5 times per site per session, and the
log line is unchanged. The outer `Guard.run` in `register()` stays; it now only covers the few
lines before the first check. The prelude and the `if (player == null) return;` gate stay outside
the guards, because a `return` inside a lambda would only leave that lambda.

The other multi-check listeners read only the player's own state and vanilla values that are never
null, and the audit found no unchecked nullable read in them. Splitting them would be churn without
a demonstrated failure. They are the next candidates if a failure ever shows up there.

## E2 (Low, 26.2 original) — dying by your own hand counted as a kill

**What.** `onDeath` took the credited entity as the attacker even when it was the victim itself. A
player killed by their own arrow falling back, their own TNT or a crystal they hit was therefore
treated as having killed someone:
- The self-kill was logged toward `triple_kill`.
- The attacker block ran with attacker == victim. Three of its checks don't restrict what the victim
  is, so they could fire for your own death: `falling_star` (dying while falling ≥ 4 blocks),
  `blind_marksman` (an arrow while blind) and `hairs_breadth_duel`.
- `hairs_breadth_duel` had a second hole on the damage side. `ALLOW_DAMAGE` armed it when the
  "attacker" and the victim were the same player at half a heart. The self-kill then granted it to
  yourself. Also, any other player who finished you off within the window got it without their own
  health ever being checked.
- `lightning_farmer` credits a nearby player on gold with a Channeling trident, because vanilla
  doesn't record who summoned a bolt. Its candidate loop did not skip the victim, so being killed by
  that lightning yourself could grant it.

Before fix E the TNT path died in the NPE, but a self-shot arrow already reached all of this. Fix E
makes it reachable through TNT and crystals too.

**Achievement texts checked** (en_us; ru_ru says the same). Every attacker-side achievement is about
killing something other than yourself:

| Achievement | Text |
|---|---|
| `cavalry_duel` | "Kill a chicken jockey…" |
| `blind_marksman` | "Kill a mob with a bow or crossbow shot…" |
| `falling_star` | "Kill a mob mid-air…" |
| `trade_betrayal` | "Kill a villager…" |
| `warden_ghost` | "Deal the killing blow to a Warden…" |
| `dragon_no_totem` | "Land the finishing blow on the Ender Dragon…" |
| `naked_king` | "Kill the Wither…" |
| `hairs_breadth_duel` | "Kill another player…" |
| `triple_kill` | "Kill three mobs…" |
| `lightning_farmer` | "…kill a mob with lightning…" |
| `pyromancers_handshake` | "Punch a Creeper to death…" |

None is meant to include yourself, so none was kept.

**Fix** (`CombatDeathAchievements.java`, no version conditions):
- **`onDeath`:** the attacker variable is now null when the credited player is the victim. So the
  `triple_kill` tracker and the whole attacker block skip self-kills.
  - The victim-side checks never read that variable and are unchanged: `own_tnt_death`,
    `last_words`, `insurance_speedrun`, `anvil_of_regret`, `friendly_fire_apology`,
    `elytra_denial`, `snowball_assassin`.
  - The checks whose victim must be a creeper, zombie, villager, warden, dragon or wither could never
    see a self-kill anyway, so nothing changes for them.
  - The warden-encounter reset at the end of `onDeath` forgets which wardens hit a player once that
    player is dead. It used to run for self-kills, and it still does (`forgetWardensIfDead` on the
    credited player in the self-kill branch), so `warden_ghost`'s state behaves as before.
- **`ALLOW_DAMAGE`** (`hairs_breadth_duel` arming): skipped when attacker == victim.
- **`lightning_farmer`:** the victim is skipped as a candidate. Another nearby candidate can still
  get it.
- **`onDamage`:** no such pattern. Its player-attacker checks already require an iron golem or a
  `Mob` as the victim, and a player is neither.

**Versions.** All 8 nodes.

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

**Fix** (only on the old nodes; 1.21.10+ and 26.2 are unchanged). The code lives in
`VariableHeightSelectionList.java`. That is a package-private base class which exists only on the
≤1.21.8 nodes; its whole file is commented out by Stonecutter on 1.21.10+. `AchievementEntryListWidget`
extends it there through a conditional `extends`, and supplies each row's height. The `/uadev` list
(P2) uses the same class.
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
  - Hit-testing: `getHovered` (narration) and the click path. On 1.21.1/1.21.3, vanilla's
    `mouseClicked` picks the row itself, by the fixed pitch (javap). So whenever either lookup (vanilla's
    or ours) finds a row, the click is handled in the override with vanilla's own steps for that
    branch: scrollbar state, the row's `mouseClicked`, focus handoff, drag. Everything else (the
    scrollbar, outside the list, below the rows) goes to vanilla untouched. On 1.21.4–1.21.8 the only
    row lookup on the click path is `getChildAt` (javap: `AbstractContainerWidget.mouseClicked` →
    `updateScrolling` → `ContainerEventHandler.mouseClicked` → `getChildAt`), which answers from the
    same lookup.

    The first version of this (commit `f666d8e`) let vanilla dispatch first and then moved focus to
    the right row. That was harmless on the card, whose rows only take focus. But on `/uadev` a row
    click sends a force-unlock, so the wrong achievement would have been unlocked. It was replaced in
    the P2 pass.
- Every overridden signature was checked with javap on all 5 old nodes. `getMaxPosition` exists only
  on 1.21.1/1.21.3 and `contentHeight` from 1.21.4 on; `getScrollAmount` becomes `scrollAmount` at
  1.21.4; `getRowTop`/`getRowBottom` are protected on 1.21.1 and public later (overridden as public).
  `Entry.maxHeight` is gone.

**Versions.** Nodes 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 (Minecraft 1.21 … 1.21.8).

## P2 (Low, port) — `/uadev` list rows padded to the tallest entry, 1.21–1.21.8

**What.** The developer list (`DevAchievementListScreen.EntryList`, opened with `/uadev`) had the same
model as P1 on the old nodes: `super(..., Row.maxHeight(...))`, so every row was as tall as the tallest
one. It is a developer screen, but each row is also the force-unlock button.

**Fix.** The list extends `VariableHeightSelectionList` on the old nodes, like the card (P1), passes
`SCROLL_RATE_BASIS` instead of the tallest row, and supplies each row's height. `Row.maxHeight` is
gone. Two things differ from the card:
- **Clicks have a side effect.** A row click sends `DevForceUnlockPayload` from the row's own
  `mouseClicked`. That is why the 1.21.1/1.21.3 click override never lets vanilla dispatch a
  row click by the fixed pitch (see P1). On 1.21.4–1.21.8, `getChildAt` returns the row actually under
  the cursor.
- **Hover colour.** The row's title turns white on hover. On the old API the `hovered` argument comes
  from vanilla's fixed-pitch lookup (`renderWidget` → the final `getEntryAtPosition`). So the old-node
  `render` asks the list's own `getHovered()` instead, the same lookup that clicks use.

**Versions.** Nodes 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 (Minecraft 1.21 … 1.21.8). 1.21.10+ and
26.2 are unchanged.

## Build and link check
- **Commits:**
  - E + P1 source: `f666d8e`; its `dist/` jars and docs: `1e5898f`.
  - E2 + P2 source (plus the P1 click change): `c4bd203`; its `dist/` jars and these docs: the commit
    after it.
- **Build:** one Gradle invocation per pass, all 8 nodes (`:1.21.1:build … :26.2:build --console=plain`,
  `-Xmx2G` from `gradle.properties`, JDK 25) → `BUILD SUCCESSFUL` both times. The "Failed to parse
  fabric.mod.json" lines at configuration time were already in the earlier build log
  (`build_review.log`), and are not new.
- **javap on every jar of the second build:**
  - All 8 jars: `killWeaponCategory` is present, `forgetWardensIfDead` is present, and the new
    attacker == victim reference checks are there (`checkHairsBreadthDuel`, `handleLightningFarmer`).
  - `Entry.maxHeight` and `Row.maxHeight` are gone everywhere.
  - Only the five old-API jars (1.21-1.21.1 … 1.21.6-1.21.8) contain `VariableHeightSelectionList`.
    There, both lists extend it, and the `/uadev` row's old `render` asks the list's `getHovered()`.
    Its overrides were remapped to the intermediary names of the vanilla methods they replace:
    - `getRowTop`/`getRowBottom`: `method_25337`/`method_25319`.
    - `renderListItems`: `method_25311`.
    - `getMaxPosition`: `method_25317` (1.21.1/1.21.3). `contentHeight`: `method_44395` (1.21.4+).
    - `mouseClicked`: `method_25402` (1.21.1/1.21.3). `getChildAt`: `method_19355` (1.21.4+).
    - `getHovered` and `ensureVisible` override through javac bridges (`method_37019`,
      `method_25328`) that call the generic methods.
  - The 1.21.9-1.21.10, 1.21.11 and 26.2 jars have no such class. Their lists still extend
    `ObjectSelectionList` directly.
- **Link checker** (`MINECRAFT - TestRig\tools\linkcheck\linkcheck.ps1`), every jar against every
  Minecraft version in its range, 13 pairs, on the second build:
  - 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8: **1 error** each.
  - 1.21.9, 1.21.10: **2 errors** each.
  - 1.21.11, 26.2: **0 errors**.
  - No warnings on any pair.

  Every error is the documented, harmless annotation-only `MISSING_CLASS
  org/jetbrains/annotations/Nullable`. javac copies it onto the `getFocused` covariant bridge
  (`method_25399`). On the old jars that bridge now exists once, in the shared base class, instead of
  once in each list, which is why the count went from 2 to 1 there. There is no other finding. The
  first build had 2/2/0 on the same pairs, with the same only cause.
- **Still to do:** the rig re-run.
  - `unusualachievements-extra`: `own_tnt_death` positive and negative. The negative now proves the
    check ran and returned false. `own_tnt_death` is victim-side, so E2 does not touch it.
  - The base scenario's `card-five-unlocks.png` on 1.21, 1.21.5 and 1.21.6: "Bell Ringer" should be
    back at y≈383, as on the 26.2 reference.
  - `/uadev` (P2) cannot be driven by the rig (`runtime-test-1`, "Not automatable"). It needs a manual
    look on an old-API version: rows hug their text, the hover colour follows the cursor, and a
    click unlocks the row under the cursor.
