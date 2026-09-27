# Review 1 — Unusual Achievements multiversion port (1.21 … 1.21.11 + 26.2)

Reviewed: branch `multiversion`, `e9300be..c854809` (the port), against
`MINECRAFT - TestRig\docs\porting-playbook.md` and `docs\parity\unusualachievements.md`.
Nothing was launched. The evidence comes from `javap` on the jars Loom, Gradle and the rig had
already downloaded, Fabric Loader's own `VersionPredicate`, and a scratch link checker (details
under "Checked and OK"). The fixes are in `6a45661` and `0a6dc74`, and this file was added after
them.

**Verdict: ready for the rig.** After the fixes, every jar links against every Minecraft version in
its range, using both its Fabric API floor and the newest Fabric API for that version. The 1.21.1
mixin and the G22 fallback both match what Fabric API itself does. Two groups of problems were
fixed:

- **Screen rendering on 1.21–1.21.5.** On the oldest five versions, all three mod screens rendered
  wrong.
- **Bugs in the 26.2 original.** Four achievements in the original 26.2 release didn't work as
  their text says. They are fixed on every node and listed separately below, as the user asked.

The rest can only be proven in-game. See "What the rig must test".

Severity scale:
- **Critical:** a crash, or the jar won't load on a supported setup.
- **High:** visibly wrong behaviour on a common path.
- **Medium:** wrong only in specific situations, or a feature silently broken.
- **Low:** cosmetic, metadata or docs.

## Findings — port

| # | Sev | Finding | Status |
|---|---|---|---|
| 1 | High | 1.21–1.21.5: the vanilla blur and dim were drawn **on top of** the card, theme picker and about panels | fixed |
| 2 | Medium | 1.21.2–1.21.5: the theme tint (locked-tile grey, fade-in) never reached the texture and landed on the previous draw batch | fixed |
| 3 | Medium | `~1.21.4` / `~1.21.5` let Fabric Loader load those jars on 1.21.5+ / 1.21.6+, where they don't link | fixed (also exact `1.21.11`) |
| 4 | Low | 1.21–1.21.1: the tint alpha was ignored (blending off), so the theme art and avatar didn't fade | fixed |
| 5 | Low | 1.21–1.21.5: text with alpha 0–3 is drawn **opaque**, so text flashed at the end of every fade-out | fixed |
| 6 | Low | G22 fallback: `UseItemCallback` fires before vanilla's spectator/cooldown gates; `ItemEvents.USE` fires after them | fixed |
| 7 | Low | The U+2009 thin-space thousands separator became a normal space. This was the port's only behaviour change on 26.2 | fixed |
| 8 | Low | 26.2 Fabric API floor raised from 0.158.0 (original) to 0.161.0 | fixed |
| 9 | Low | Old list API (≤1.21.8): row plate 4 px short, text shifted 2–5 px; uniform row pitch | geometry fixed; pitch fixed in fix 2 (both lists) |
| 10 | Low | 1.21–1.21.5 used the deprecated v0 `FabricKeyBinding`, based on the false claim that v1 only arrived with 1.21.6 | replaced |
| 11 | Info | port-notes claims corrected: "AFTER_DAMAGE never shipped for 1.21/1.21.1", "no tint param before 1.21.6", keybinding modules | fixed (docs) |
| 12 | Info | HUD dot on 1.21–1.21.5 is drawn via `HudRenderCallback` (TAIL of `Gui.render`); F1 (hide GUI) behaviour not proven equal to `HudElementRegistry.addLast` | rig item |

## Findings — bugs of the 26.2 original (fixed on every node)

| # | Sev | Achievement | What it really did | Status |
|---|---|---|---|---|
| A | High | `mooshroom_lightning` (unlocks the Mushroom Island theme) | Granted to everyone within 8 blocks of a **sheared** mooshroom, and never for lightning | fixed |
| B | Medium | `anvil_of_regret` | Could never unlock | fixed |
| C | Medium | `friendly_fire_apology` | Granted for **killing** a golem you had just hit, not for being killed by it | fixed |
| D | Medium | `own_tnt_death` | Granted whenever your TNT killed anything (a cow will do), even if you survived | fixed |
| E | High | `own_tnt_death`, plus every later death check for such kills | A player-credited kill dealt by something other than a held item or fired arrow/trident (own TNT, end crystal, hit-back fireball, snowball, potion, firework) threw an NPE in the `triple_kill` tracker. The one Guard around the death listener then skipped every later check for that death, so `own_tnt_death` could never unlock | fixed in fix 2 |

| E2 | Low | attacker-side kill achievements (`falling_star`, `blind_marksman`, `hairs_breadth_duel`, `triple_kill`, `lightning_farmer`) | A player killed by their own arrow, TNT or crystal was treated as the killer of their own death. The attacker checks ran with the victim as the attacker, self-damage at half a heart armed `hairs_breadth_duel`, and `lightning_farmer` could credit the lightning's own victim | fixed in fix 2 |

E was found after this review, by runtime test 1 (13/13 pairs). E2 was found while fixing E. Both are
fixed and documented in `docs/fix-2.md`, together with two port bugs from the same passes: the
row pitch of the card list and of the `/uadev` list on 1.21–1.21.8 (item 9 below).

### 1 (High) — background drawn over the mod's screens, 1.21–1.21.5
**Evidence.** `javap -c Screen.render` shows that on 1.21.1 and 1.21.5 the first call (offset 6) is
`renderBackground`. That call runs `renderBlurredBackground` (`GameRenderer.processBlurEffect`) and
then `renderMenuBackground`. On 1.21.8 the call moved to `renderWithTooltip`, and `render` no longer
draws the background.

`AchievementCardScreen`, `ThemePickerScreen` and `AboutScreen` draw their panel, theme art and title
first and call `super.render()` afterwards. The 26.2 order is right for 26.2, where the background
has its own stratum. On the old nodes, the blur and dim therefore landed on the whole card and on
the picker grid. `DevAchievementListScreen` calls super first, so it was fine.

**Fix.** On `<1.21.6` only, each of the three screens overrides `renderBackground` as a no-op and
calls `super.renderBackground(...)` at the top of `render()`. The result is the 26.2 layering. On
1.21.6+ nothing changes.

### 2 (Medium) — tint lost on 1.21.2–1.21.5
**Evidence.**
- 1.21.3's `GuiGraphics.innerBlit` only appends vertices to `bufferSource`, with `setColor(int)` per
  vertex. There is no flush.
- The port wrapped the 12-arg blit (colour `-1`) in `RenderSystem.setShaderColor`/reset. The quad is
  drawn later, with white. Worse, the render-type switch inside that blit flushes the **previous**
  shared batch while the tint is set.
- There is a 13-arg overload `blit(Function, id, x, y, u, v, w, h, uW, vH, texW, texH, int color)`
  on 1.21.3, 1.21.4 and 1.21.5 (javap -p; bytecode forwards the colour to `innerBlit`). The port
  notes claimed it didn't exist.

**Effect.** Locked theme tiles showed in full colour, so F21's "dimmed" state was lost. The card's
theme art popped in instead of fading, and random panel fills picked up the tint.

**Fix.** On these nodes the tint is passed through the colour argument.

### 3 (Medium) — tilde ranges
**Evidence.** Fabric Loader 0.19.3's `VersionPredicate` (scratch `Pred.java`) gives:
- `~1.21.4` matches 1.21.4 through 1.21.11;
- `~1.21.5` matches 1.21.5 through 1.21.11;
- `~1.21.11` matches only 1.21.11 today (it would also match any later 1.21.x);
- `~26.2` matches 26.2 and 26.2.1.

The link checker shows the damage:
- the 1.21.4 jar on 1.21.5 is missing `Entity.fallDistance:F` (it became a double) and
  `PoseStack.mulPose(Quaternionf)`;
- the 1.21.5 jar on 1.21.6 is missing the v0 keybinding classes and `RenderSystem.setShaderColor`,
  among 14 missing references;
- the 1.21.4 jar on 1.21.10 is missing 30 references, including abstract list-entry methods.

That means a `NoSuchFieldError` in combat code and a client crash at init.

**Fix.** `mod.mc_compat` is now `1.21.4`, `1.21.5` and `1.21.11` (exact). 26.2 keeps the original's
`~26.2`.

### 4 (Low) — tint alpha ignored, 1.21–1.21.1
**Evidence.**
- The 1.21.1 blit is immediate (`BufferUploader.drawWithShader`, POSITION_TEX shader), so the shader
  colour does apply to it.
- Nothing enables blending. `PlayerFaceRenderer.draw` enables it only for the hat layer.
- After the preceding fill or text batch, blending is off.

So the RGB part (grey) worked, but no fade did.

**Fix.** `enableBlend` + `defaultBlendFunc` around the tinted blit and the 5-arg face draw, then
`disableBlend`. This is vanilla's own pattern.

### 5 (Low) — opaque text at alpha 0–3, 1.21–1.21.5
**Evidence.**
- 1.21.1 and 1.21.5: `Font.adjustColor` does `(c & 0xFC000000) == 0 ? c | 0xFF000000 : c`, so near-zero
  alpha becomes fully opaque.
- 1.21.8, 1.21.11 and 26.2: `drawString`/`text` return early when `ARGB.alpha(c) == 0`.

The theme picker and about screen clamp alpha to 0 at the end of the close fade and switch screens
on the next tick. On old nodes, all their text therefore flashed back at full brightness for up to
50 ms. The card's first fade-in frame did the same.

**Fix.** `ClientCompat.text/centeredText` skip such draws on `<1.21.6`. They are invisible on 26.2
anyway.

### 6 (Low) — G22 fallback firing point
**Evidence.**
- **The G22 contract itself is right on every shape.**
  - 0.102.0: the invoker returns the first holder whose `getResult() != PASS`. The server-side
    `interactItem` HEAD inject cancels only for non-PASS. The fallback returns
    `InteractionResultHolder.pass(stack)`.
  - 0.106.1 through 0.134.1: identity `!= InteractionResult.PASS` in both places. The fallback
    returns `InteractionResult.PASS`.
  - 0.141.6 (1.21.11): `ItemEvents.USE` is a `@WrapOperation` on `Item.use()` inside
    `ItemStack.use`, and the handler returns `null`.
- **The one real difference is where they fire.** `UseItemCallback` runs at the HEAD of
  `ServerPlayerGameMode.useItem`. That is before `GameType.SPECTATOR` and
  `getCooldowns().isOnCooldown(...)` (javap on 1.21.1/1.21.3/1.21.10/1.21.11). `Item.use` is only
  reached after both checks. A right-click on a chorus fruit still on its teleport cooldown, at full
  hunger, would have granted `no_reason` without eating.

**Fix.** The fallback applies both gates: `isOnCooldown(Item)` on 1.21.1 and `isOnCooldown(ItemStack)`
from 1.21.2.

### 7 (Low) — thin space
**Evidence.** Original `formatCount` used `' '` (bytes E2 80 89). The port had `' '`. The
javap diff against the baseline 26.2 jar showed `sipush 8201` changed to `bipush 32`.

**Fix.** Character restored. The 26.2 bytecode now matches the baseline there.

### 8 (Low) — 26.2 Fabric API floor
**Evidence.** The baseline was built against `0.158.0+26.2` and declares `"fabric-api": "*"`. The
port compiled against 0.161.0 and declared `>=0.161.0`.

**Fix.** Compiled against `0.158.0+26.2`, declares `>=0.158.0`. This matches the BMP review.

### 9, 10, 11 — smaller items
- **9, row geometry.** Old API (javap 1.21.1/1.21.8): `render(..., top, left, width, height)` has
  `left = getRowLeft()`, which is the new `Entry.getX() + 2`. `top` is the new `getY() + 2`
  (`getFirstEntryY() = getY() + 2`), and `height = itemHeight - 4`. The branches now draw at
  `left - 2, top - 2, height + 4` (card rows) and `left, top` (/uadev rows), so plates and text sit on
  the 1.21.10+/26.2 pixels. The uniform row pitch (tallest entry) is a real API limit on ≤1.21.8,
  because `getEntryAtPosition` is final and pitch is hard-wired to `itemHeight`. **Accepted gap**:
  it is cosmetic, nothing is lost, and scrolling and clicking work.
  **Superseded by fix 2** (`docs/fix-2.md`, P1/P2). The rig screenshots showed the empty line under
  entries without a rarity line. Every caller of the final method can be overridden. So on ≤1.21.8
  both the card list and the `/uadev` list now lay rows out by their own heights, through a shared
  `VariableHeightSelectionList` that exists only on those nodes.
- **10, keybinding.** `fabric-key-binding-api-v1` is in every floor jar (0.102.0, 0.106.1, 0.119.4,
  0.128.2+1.21.5). v0 `FabricKeyBinding` produced the same `key.unusualachievements.open_card`, but
  it is deprecated and was an extra layer. All 1.21.x nodes now use
  `new KeyMapping(...)` + `KeyBindingHelper`.
- **11, docs.** `0.116.17+1.21.1` ships AFTER_DAMAGE. The mixin exists because the node's floor is
  0.102.0.

### A (High, 26.2 original) — mooshroom_lightning
**Evidence.**
- `MushroomCow.thunderHit` flips the variant **in place** (`setVariant`, no `convertTo`). This is
  javap on 1.21.1, 1.21.5, 1.21.11 and 26.2.
- `MushroomCow.shear` calls `convertTo(EntityType, ...)`, which is what fires `MOB_CONVERSION`.
- The listener only checked `original instanceof MushroomCow`.

**Fix.**
- On `ServerEntityEvents.ENTITY_LOAD` of a `LightningBolt`, snapshot the variants of mooshrooms in
  the bolt's strike box. The box is `AABB(x±3, y-3..y+9, z±3)` in `LightningBolt.tick`; the snapshot
  uses ±4 / y-4..y+10.
- Poll them in `END_SERVER_TICK` for 20 ticks. When a variant changes, grant the achievement to
  players within 8 blocks.
- The poll returns early when nothing is pending, so it costs nothing per tick otherwise. The
  pending list is cleared on `SERVER_STOPPED` (G1).
- `MOB_CONVERSION` is no longer used. The /uadev condition text was updated.

### B/C/D (Medium, 26.2 original) — victim-side death achievements behind the attacker check
**Evidence.** `onDeath` sets `player = damageSource.getEntity() as ServerPlayer`, and the three
checks sat after `if (player == null) return`.
- **anvil_of_regret:** `AnvilBlock.getFallDamageSource` → `DamageSources.anvil(fallingBlockEntity)`.
  The attacker is a `FallingBlockEntity` and never a player, so it could never unlock.
- **friendly_fire_apology:** the check `victim instanceof IronGolem && armed(golem)` credited the
  **killer of the golem**. The achievement text is "die to its retaliation".
- **own_tnt_death:** the primed TNT's explosion names its owner. Any death in the blast within 5 s of
  lighting it credited the igniter.

**Fix.** The three checks now run on the victim, before the attacker gate:
- the anvil is armed for this victim;
- the killer is an `IronGolem` that this victim hit within 5 s (`TimedFlag<GolemHit(golem, player)>`);
- the victim is the player who lit TNT within 5 s, and the death is an explosion.

## Checked and OK (no change needed)

**Link checker** (`RefCheck.java`, JDK 25 `java.lang.classfile`, in the review scratchpad). It
resolves every class, field and method reference, every lambda SAM and every inherited abstract
method of the remapped jar against the rig's `client-intermediary.jar` for a Minecraft version plus a
Fabric API aggregate. It also lists which vanilla/Fabric method each mod method overrides.

After the fixes there are **0 problems** in these 16 combinations:

| Node | Minecraft + Fabric API checked |
|---|---|
| 1.21.1 | 1.21 + 0.102.0; 1.21.1 + 0.102.0 and 0.116.17 |
| 1.21.3 | 1.21.2 + 0.106.1; 1.21.3 + 0.106.1 and 0.114.1 |
| 1.21.4 | 1.21.4 + 0.119.4 |
| 1.21.5 | 1.21.5 + 0.128.2 |
| 1.21.8 | 1.21.6 + 0.128.2+1.21.6; 1.21.7 + 0.129.0; 1.21.8 + 0.128.2 and 0.136.1 |
| 1.21.10 | 1.21.9 + 0.134.1; 1.21.10 + 0.134.1 and 0.138.4 |
| 1.21.11 | 1.21.11 + 0.141.6 |

- **Override sets.** They are identical across each node's range. So `render`, `renderBackground`,
  `keyPressed(KeyEvent)`, `mouseClicked(MouseButtonEvent, boolean)`, `renderContent` and the old
  10-arg entry `render` still override on 1.21, 1.21.2, 1.21.6, 1.21.7 and 1.21.9. None is silently
  orphaned.
- **Dedicated server.** Common classes (the client package removed) link against the
  `server-intermediary.jar` of 1.21, 1.21.2, 1.21.4, 1.21.5, 1.21.6, 1.21.9 and 1.21.11. `src/main`
  references no client class.

**Boundaries.** All of these land inside the ranges as described in port-notes, and the checker
confirms it:
- three blit generations: 1.21.2 already uses the Function form, 1.21.6 already uses pipelines;
- the list API at 1.21.9;
- input events at 1.21.9;
- `KeyMapping.Category` at 1.21.9. Its label key is `key.category` singular on 1.21.9–1.21.11 (javap
  `ldc`), so G11 holds;
- `HudElementRegistry` in 0.128.2+1.21.6, the floor for 1.21.6–1.21.8;
- `hasPermissions(int)` and `getDayTime()` on 1.21–1.21.10.

**The 1.21.1 mixin against Fabric's own AFTER_DAMAGE** (`fabric-entity-events-v1` in
0.116.17+1.21.1, javap -v):

| | Fabric's implementation | Our mixin |
|---|---|---|
| Target | `method_5643` (`hurt`) | `method_5643` (`hurt`) |
| Injection point | `@At("TAIL")` | `@At("TAIL")` |
| Guard | `if (!method_29504())` (isDeadOrDying) | `if (!isDeadOrDying())` |
| Locals | captures `dealt`, `blocked` | none; this mod never reads them |

- In the built jar Loom rewrote the annotation to `method_5643`, so no refmap is needed.
- The `hurt` bytecode is identical on 1.21 and 1.21.1. It has 6 `ireturn`s, and TAIL is the last one
  (offset 868). `die()` is called at 685, so killing blows are skipped. Early `return false` exits
  never reach TAIL.
- AFTER_DAMAGE is not registered on this node, so with Fabric API 0.116.x installed nothing fires
  twice.

**Metadata** (read from each `dist\` jar):
- `java >=21` on every 1.21.x jar, `>=25` on 26.2. Class major version is 65 on 1.21.x and 69 on
  26.2.
- The Fabric API floor equals the compile floor on every node.
- Only the 1.21.1 jar has `"mixins"` and `unusualachievements.mixins.json` (`JAVA_21`,
  `required`, `defaultRequire 1`).

**26.2 against the baseline.**
- **Entries:** the baseline, plus `Compat` and `ClientCompat`, plus three small records
  (`BoltWatch`, `MooshroomSnapshot`, `GolemHit`), minus `UnusualAchievementsPayloads`.
- **javap -c diff of every class:**
  - The port's delegations are behaviour-neutral:
    - `ClientCompat.text/setScreen/blit/pushTransform`;
    - `Compat.id/dayTime/isGamemaster/registerServerbound`;
    - the list entry draws with explicit x/y, because 26.2 `getContentX()` is `getX() + 2` (javap);
    - `ThemePickerScreen` reads `event.x()/y()` before `Guard.run`;
    - `CardThemeArt` dropped its id cache, so it builds a small id per draw.
  - The intended behaviour changes are the four original-bug fixes A–D and the /uadev condition text.
- `ServerLevel.getOverworldClockTime()` (26.2) reads the overworld clock from any level.
  `DerivedLevelData.getDayTime()` (1.21.x) delegates to the overworld's data, so noon, night and
  sleep checks match in every dimension.

**Parity.**
- No achievement, threshold, constant, lang key or guard was deleted or stubbed. Lang files gained
  one key: the plural category for ≤1.21.8.
- Storage is unchanged (Gson JSON at `<world>/unusualachievements/<uuid>.json`, no Minecraft types
  in it), so a save moves freely between nodes.
- `goth_phase`: `DyedItemColor.getOrDefault` and `DyeColor.textureDiffuseColor` are both `opaque(...)`
  on 1.21.1, 1.21.5 and 26.2, so the equality works everywhere.
- Codecs are unchanged and symmetric.
- All state is touched only on the server or render thread, as before.
- The new per-tick work is an empty-list check.

**Parity-doc notes for its owner.** `MOB_CONVERSION` is replaced by
`ServerEntityEvents.ENTITY_LOAD` + a poll. The F-table "trigger" text for A–D now matches the code.
Lang keys are 49, not 48.

## What the rig must test

Conventions:
- Scenario base: `scenarios\unusualachievements.json`. Its existing steps stay: two stat unlocks in
  one poll, HUD screenshots, card and about screens, golden apple, block place, chest, shears on a
  cow, and polite_to_monsters.
- **Unlock assertions need `-Mode singleplayer`.** The integrated server shares the client JVM, so
  probe `static_field` class `dev.semisaint.unusualachievements.fabric.ServerLifecycleHooks`, field
  `rarityTracker().unlockCounts`, with expect `contains <achievement_id>`. It holds per-id unlock
  counts. For "must NOT unlock", use `matches ^(?!.*<id>).*$`. If the rig's reflection can't read
  private fields, that needs a rig option; the alternative is to read
  `<run>\...\unusualachievements\<RigBot-uuid>.json` after the run, since it is written on stop.
- Survival steps need `gamemode survival RigBot` and, for deaths, immediate respawn:
  - up to 1.21.10: `gamerule doImmediateRespawn true`;
  - on 1.21.11+: that rule was renamed. Look up the new name from the same place the rig's own
    1.21.11 renames (`spawn_mobs`, …) come from.

  Restore creative afterwards.

### Every version group (run each on the lowest and highest version of the node)
1. **Boot:** `server` mode, then `join`. `log_absent "NoSuchMethodError|NoSuchFieldError|NoClassDefFoundError|AbstractMethodError|InvalidInjectionException"`.
2. **G22 right-click sanity, survival.** Every step must still do its vanilla thing:
   - **Eat:** `clear RigBot` → `give RigBot minecraft:golden_apple 1` →
     `press_key key.use holdTicks 40` → `cmd clear RigBot minecraft:golden_apple 0` with
     `expectResult == 0` (eaten).
   - **Bucket** (pure `Item.use` path): `give RigBot minecraft:water_bucket` → `tp RigBot ~ ~ ~ 0 90`
     → `press_key key.use` → `cmd clear RigBot minecraft:bucket 0` with `expectResult == 1`.
   - **Bow:** `give` bow + arrow → `press_key key.use holdTicks 25` →
     `cmd execute if entity @e[type=arrow]` with `expectResult >= 1`.
   - **Place a block and open a chest:** the existing steps.
   - **Chorus fruit:** `give chorus_fruit` → `press_key key.use holdTicks 40` →
     `cmd clear RigBot minecraft:chorus_fruit 0` with `== 0`. At full hunger this is also
     `no_reason`; probe it.
3. **mooshroom_lightning** (fix A, singleplayer).
   - **Negative first:** `summon mooshroom ~ ~ ~3 {NoAI:1b,Tags:["m1"]}` → shears →
     `press_key key.use` (shears it into a cow) → probe `^(?!.*mooshroom_lightning).*$`.
   - **Then:** `summon mooshroom ~ ~ ~5 {NoAI:1b}` → `summon lightning_bolt ~ ~ ~5` → `wait_ticks 5`
     → probe `contains mooshroom_lightning`, then screenshot.
4. **B/C/D, survival + immediate respawn, singleplayer.**
   - **friendly_fire_apology:**
     1. `summon iron_golem ~ ~ ~3 {NoAI:1b,Tags:["g"]}`
     2. `damage @e[tag=g,limit=1] 1 minecraft:player_attack by RigBot`. This arms it through
        AFTER_DAMAGE, or through the mixin on 1.21.1.
     3. `damage RigBot 100 minecraft:mob_attack by @e[tag=g,limit=1]`
     4. Probe `contains friendly_fire_apology`.
     5. Negative: a new golem, hit it, then `kill` it as RigBot. Must not unlock (old behaviour).
   - **own_tnt_death:**
     1. `setblock ~ ~ ~2 tnt` → flint_and_steel → `press_key key.use`.
     2. `damage RigBot 19 minecraft:generic`. Stay in blast range and `wait_ticks 90`.
     3. Probe `contains own_tnt_death`.
     4. Negative run: light it, `tp` 20 blocks away, with a cow next to the TNT. Must not unlock.
   - **anvil_of_regret:**
     1. RigBot in a 1×1 shaft; `setblock ~ ~2 ~ dirt`, `setblock ~ ~3 ~ anvil`.
     2. `damage RigBot 19 minecraft:generic`.
     3. Look up and `press_key key.attack holdTicks 30` to break the dirt.
     4. The anvil falls on RigBot. Probe `contains anvil_of_regret`.
5. **HUD indicator** after an unlock: the existing `hud-unlock-*` screenshots.
   - 1.21–1.21.5 draw it through `HudRenderCallback`: compare its size and position with 1.21.8/26.2.
   - Finding 12 (F1 / hide GUI) needs a rig feature, see below.
6. **Screens.** Card and about via the existing steps.
   - On 1.21, 1.21.1 and 1.21.5 (finding 1) the panel must be crisp and undimmed over a blurred
     world. Compare with the 1.21.8 and 26.2 screenshots.
   - Take one screenshot 2–3 ticks after `close_screen` of the about screen (finding 5): no bright
     text.
7. **Persistence.** After a join run, the server run dir must contain
   `world\unusualachievements\<uuid>.json` with the unlocked ids and `"selectedTheme": "none"`.
   Copy one written by the 1.21.1 jar into a 26.2 run's world before boot and open the card: the
   same unlocks must be listed. This needs a rig "seed world file" option; otherwise, check by hand
   once.

### Node 1.21.1 only (the mixin) — on MC **1.21** (Fabric API 0.102.0) and **1.21.1** (0.116.17)
8. **`buried_alive_escape` through the mixin:**
   1. Survival, full health.
   2. `damage RigBot 17 minecraft:in_wall`.
   3. Probe `contains buried_alive_escape`.
9. **Killing blow:**
   1. `damage RigBot 30 minecraft:in_wall` must not unlock `buried_alive_escape` (health ≤ 0).
   2. `log_absent "LivingEntityDamageMixin"` for errors.
   3. On 1.21.1 with 0.116.17, repeat step 8 once: exactly one HUD animation (`static_call
      UnlockOverlayState.elapsedMs` returns `>= 0` once, then `-1` after about 6 s).
10. **`bee_gauntlet` smoke:**
    1. Three `summon bee ... {AngerTime:600,AngryAt:<RigBot uuid>}`, or
       `damage RigBot 1 minecraft:sting by @e[type=bee,limit=1,sort=nearest]` ×3 with 3 different
       bees.
    2. No helmet.
    3. Probe `contains bee_gauntlet`. This proves AFTER_DAMAGE attribution via the mixin.

### Needs a rig feature (cannot be scripted today)
- **Theme picker** (F21–F24, findings 2 and 4). The screen has no static factory. A `click_widget`
  step by label ("Themes"/"Темы") would allow:
  - on 1.21.1, 1.21.5 and 1.21.8: screenshot the locked tiles (grey, padlock, label normal-coloured);
  - select an unlocked theme (unlock `paperwork_demon` first → `enchant` theme): flourish screenshot;
  - reopen the card: theme art drawn and faded in.
- **Controls screen** (G11). Open Options → Controls → Key Binds and screenshot the "Unusual
  Achievements" heading on 1.21.8 (plural key) and 1.21.9 (singular key). Needs an `open_screen
  controls` step, or a `translate key.categories.unusualachievements.main` probe in rigagent.
- **`/uadev`** (G23, F34). It is a client command; the rig's `cmd` runs on the server dispatcher. Two
  tests need a `client_cmd` step:
  - as op, `/uadev` must open `DevAchievementListScreen` (probe
    `screen_class contains DevAchievementListScreen`) and show 50 rows;
  - `deop RigBot` + `/uadev` must fail.
- **HUD with F1** (finding 12). F1 is not a KeyMapping, so `press_key` can't toggle it. Needs a
  raw-key or option-set step. With the GUI hidden during an unlock animation, the dot must be shown or
  hidden exactly as on 1.21.8/26.2.
- **Chat triggers** (`single_question`, `last_words` / G5). They need a `chat` step: the client sends
  "?" and then "farewell", and `last_words` needs a death within 30 s.
- **Another player's card, nothing_to_see, "held by N of M", hairs_breadth_duel.** These need a
  second player. The practical route is Fabric Carpet (`-Mods` carpet for the version),
  `player Bob spawn`, then `tp RigBot` to face Bob at 10 blocks and `press_key
  key.unusualachievements.open_card`. The card must show Bob's name, "No achievements yet." and
  unlock `nothing_to_see`. A wall between them must open RigBot's own card instead (F7).
