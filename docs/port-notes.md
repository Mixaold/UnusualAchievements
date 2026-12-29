# Port notes — Unusual Achievements, 1.21 … 1.21.11 + 26.2

> Historical Fabric port. For current loader support and build targets, see the [README](../README.md) and [version matrix](../stonecutter.properties.toml).

Stonecutter multiversion port from the single-version 26.2 codebase. All 8 nodes build clean,
individually and together (`.\gradlew.bat :1.21.1:build :1.21.3:build :1.21.4:build :1.21.5:build
:1.21.8:build :1.21.10:build :1.21.11:build :26.2:build --console=plain`). This document is the
record required by `MINECRAFT - TestRig\docs\porting-playbook.md` step 5: node → range, every
version condition (file:line, what differs, verified how), version gaps, and open questions.

Same method as `MINECRAFT - BetterMobParticles` (BMP): Stonecutter + `loom-back-compat`, one
`Compat`/`ClientCompat` pair of small helper classes, everything else verified per-node via `javap`
against the real Loom-resolved jar (never trusted from memory - training data predates 1.21.6+/26.x).
BMP's own `docs/port-notes.md` and `docs/review-1.md` were read first and used to avoid two mistakes
that mod already made and fixed (a double-firing AFTER_DAMAGE mixin, and an always-present-but-empty
mixin config on nodes that don't need one) - see "The one mixin" below.

## Nodes → Minecraft range

| Stonecutter node | Minecraft range | Fabric API (compiled against, lowest of range) | Java |
|---|---|---|---|
| `1.21.1` | `>=1.21 <=1.21.1` | `0.102.0+1.21` | 21 |
| `1.21.3` | `>=1.21.2 <=1.21.3` | `0.106.1+1.21.2` | 21 |
| `1.21.4` | `1.21.4` | `0.119.4+1.21.4` | 21 |
| `1.21.5` | `1.21.5` | `0.128.2+1.21.5` | 21 |
| `1.21.8` | `>=1.21.6 <=1.21.8` | `0.128.2+1.21.6` | 21 |
| `1.21.10` | `>=1.21.9 <=1.21.10` | `0.134.1+1.21.9` | 21 |
| `1.21.11` | `1.21.11` | `0.141.6+1.21.11` | 21 |
| `26.2` (vcsVersion / active) | `~26.2` (as the original) | `0.158.0+26.2` (the original release's own floor) | 25 |

Review 1 (`docs/review-1.md`) made the single-version ranges exact: Fabric Loader 0.19.3 reads
`~1.21.4` as `>=1.21.4 <1.22`, so the 1.21.4 / 1.21.5 jars were accepted on 1.21.5+ / 1.21.6+,
where they do not link. It also moved 26.2 back to the original's Fabric API floor (0.158.0).

This mod has no Cloth Config / Mod Menu dependency (confirmed by the original README and
`fabric.mod.json`), so the dependency table's Cloth Config / Mod Menu columns don't apply here -
only the Fabric API floor per node matters, per the playbook.

Jar naming (`versions/<node>/build/libs/`), all produced by one build:
`unusualachievements-1.0+1.21-1.21.1.jar`, `unusualachievements-1.0+1.21.2-1.21.3.jar`,
`unusualachievements-1.0+1.21.4.jar`, `unusualachievements-1.0+1.21.5.jar`,
`unusualachievements-1.0+1.21.6-1.21.8.jar`, `unusualachievements-1.0+1.21.9-1.21.10.jar`,
`unusualachievements-1.0+1.21.11.jar`, `unusualachievements-1.0+26.2.jar`.

## Milestone A

The `26.2` node's jar entries match `MINECRAFT - TestRig\baseline\26.2\unusualachievements.entries.txt`
exactly except for:
- `dev/semisaint/unusualachievements/compat/Compat.class` and
  `dev/semisaint/unusualachievements/client/compat/ClientCompat.class` added (required by the port,
  behavior-neutral on 26.2 - both are `synchronized`-free static-method holders whose `>=26.2` branch
  is the same code the original file had inline).
- `dev/semisaint/unusualachievements/fabric/network/UnusualAchievementsPayloads.class` removed - its
  one method (`id(String)`) was folded into `Compat.id(namespace, path)`, called directly from each
  payload record instead of through a mod-local wrapper; no behavior change.
- No mixin-related entries on 26.2 (`unusualachievements.mixins.json` is excluded from
  `processResources` output and the `"mixins"` key is templated to an empty string on every node
  except `1.21.1` - see "The one mixin").
- One line of the baseline capture (`﻿META-INF/`) carries a UTF-8 BOM that isn't a real jar entry
  difference, just an artifact of how the baseline `.txt` was originally captured (`jar tf | Out-File`
  style redirection prepending a BOM) - confirmed by byte-comparing: both jars have 126 (main jar,
  pre-mixin-changes) / 129 (main jar, current) entries, one `META-INF/` each.

Verified with `jar tf` (and, for the two later checks, `System.IO.Compression.ZipFile` since the
`unzip`/`jar` CLI intermittently vanished from this session's Bash tool `PATH` partway through the
port - see "Environment hiccups" below) + `Compare-Object`.

## Version conditions / compat helpers

Every boundary below was found by the compiler first (a real "cannot find symbol"/"does not
override" from `javac`, never assumed from memory per the playbook's rule 3) and then pinned down
precisely with `javap` (and, for a few, `javap -c` bytecode disassembly) against each node's actual
mapped Minecraft/Fabric API jar under `%USERPROFILE%\.gradle\caches\fabric-loom\` and
`%USERPROFILE%\.gradle\caches\modules-2\...\fabric-api\...\META-INF\jars\`.

### Common/server (`dev.semisaint.unusualachievements.compat.Compat`)

| # | File:line | What differs | Which versions | How verified |
|---|---|---|---|---|
| 1 | `compat/Compat.java:33-41` (`Compat.id`) | `net.minecraft.resources.ResourceLocation` renamed to `Identifier` | `>=1.21.11` (incl. 26.2) use `Identifier`; `1.21.1`-`1.21.10` use `ResourceLocation` | `javap` on every node's `minecraft-common.jar` - same boundary BetterMobParticles found |
| 2 | `compat/Compat.java:48-56` (`Compat.dayTime`) | `Level.getDayTime()` renamed `ServerLevel.getOverworldClockTime()` | `>=26.2` only (every 1.21.x node still has `getDayTime()`) | `javap` on all 7 obfuscated nodes' `minecraft-common.jar` plus 26.2's - `getDayTime()` present everywhere except 26.2 |
| 3 | `compat/Compat.java:67-75` (`Compat.isGamemaster`) | `Player.hasPermissions(int)` (int operator-level scale) replaced by `Player.permissions().hasPermission(Permission)` (capability-set) | `>=1.21.11` use `permissions()`; `1.21.1`-`1.21.10` use `hasPermissions(int)` | `javap` on all 8 nodes' `Player`/`ServerPlayer` classes; `Commands.LEVEL_GAMEMASTERS`(=2) confirmed to be the same tier as `PermissionLevel.GAMEMASTERS` (same ordinal position in both enums, `javap` on `PermissionLevel`) |
| 4 | `compat/Compat.java:87-103` (`registerServerbound`/`registerClientbound`) | `PayloadTypeRegistry.serverboundPlay()/clientboundPlay()` renamed from `playC2S()/playS2C()` | `>=26.2` uses the new names; every 1.21.x node's own Fabric API floor (`0.102.0+1.21` through `0.141.6+1.21.11`) uses the old ones | Extracted `fabric-networking-api-v1` from each node's fabric-api aggregate jar (`META-INF/jars/`) and ran `javap` - `playC2S/playS2C` present in every 1.21.x build tested, `serverboundPlay/clientboundPlay` only in 26.2's `0.161.0` (fabric-networking-api-v1 6.3.x) |

Call sites: `NetworkingInit.java` (permissions check `:84`, network registration `registerCommon()`),
`fabric/network/{CardRequestPayload,CardResponsePayload,DevForceUnlockPayload,SelectThemePayload,
UnlockNotifyPayload}.java` (`Compat.id(...)` in each payload's `TYPE` field, replacing the deleted
`UnusualAchievementsPayloads.id`), `fabric/listener/custom/{InteractionAchievements,
SleepAchievements}.java` (`Compat.dayTime(level)`, 5 call sites total), `fabric/listener/
StatThresholdEvaluator.java:49` (uses `var` for the `Identifier`/`ResourceLocation`-typed local
instead of naming the type, since `AchievementDefinitions.vanillaCustomStatId`'s own return type is
already conditional - see next table), `client/DevCommands.java:23` (`Compat.isGamemaster`).

### Entity subpackage nesting + `Identifier`/`ResourceLocation` field types

| # | File:line | What differs | Which versions | How verified |
|---|---|---|---|---|
| 5 | `fabric/registry/AchievementDefinitions.java:9-15,82-95` (`VANILLA_CUSTOM_STAT_IDS` map + `vanillaCustomStatId`) | Field/return type must match whatever type `Stats.EAT_CAKE_SLICE` etc. actually are (identity-keyed lookup - the parity doc's own warning) | `Identifier` `>=1.21.11`, `ResourceLocation` else | Same boundary as #1 |
| 6 | `fabric/registry/RarityBasis.java:6-11,42-52` (`stat` field + constructor param) | Same reason as #5 (`Stats.MOB_KILLS` etc. passed straight into the enum constants) | Same as #5 | Same as #1 |
| 7 | `fabric/listener/custom/CombatDeathAchievements.java:19-38` (imports of `Bee`, `Chicken`, `Cow`/`MushroomCow`, `Horse`, `IronGolem`, `Zombie`, `Villager`) | 26.x nests these under topic subpackages (`animal.bee.Bee`, `animal.cow.{Cow,MushroomCow}`, `animal.equine.Horse`, `animal.golem.IronGolem`, `monster.zombie.Zombie`, `npc.villager.Villager`); every 1.21.x node has the flat layout (`animal.Bee`, `animal.Cow`, `animal.horse.Horse`, `animal.IronGolem`, `monster.Zombie`, `npc.Villager`) | **Lands at the 1.21.11 node, not at 26.2** - 1.21.11 already has the nested layout (first attempt used `>=26.2` and it broke 1.21.11's build; fixed once jar listings on 1.21.11's own `minecraft-common.jar` showed the nested paths already present there) | `jar`/zip listing on all 8 nodes' `minecraft-common.jar` for each class's actual path. `Warden`, `Piglin`, `EnderDragon`, `WitherBoss`, `Creeper` were already nested identically on every node (no condition needed) |
| 8 | `fabric/listener/custom/InteractionAchievements.java:20-40` (imports of `Cow`/`MushroomCow`, `TraderLlama`, `Villager`, `AbstractMinecart`) | Same nesting, plus `vehicle.minecart.AbstractMinecart` vs `vehicle.AbstractMinecart` | Same boundary as #7 (`>=1.21.11`) | Same as #7 |

### Permissions / daytime already covered above (`Compat`); keybind category, HUD, input events, network callback

| # | File:line | What differs | Which versions | How verified |
|---|---|---|---|---|
| 9 | `client/keybind/ModKeyBindings.java:24-45` (`CATEGORY` field + `OPEN_CARD` construction) | `KeyMapping.Category` (a real class, `Category.register(Identifier)`) vs a plain `String` category (vanilla's controls screen groups by using the string itself as a translation key - hence the extra `key.categories.unusualachievements.main` **plural** lang entry added alongside the existing singular one, since JSON can't carry a Stonecutter condition) | `KeyMapping.Category` class exists from the `1.21.10` node onward (incl. 26.2); `1.21.1`-`1.21.8` have only the `String` overload | `javap` on `KeyMapping` across all 8 nodes - constructor's 3rd param type flips exactly between the `1.21.8` and `1.21.10` nodes |
| 10 | `client/keybind/ModKeyBindings.java` (`register()`) | Registration helper: `net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(KeyMapping)` on every 1.21.x node, `net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(KeyMapping)` on 26.2; the keybind itself is a plain `new KeyMapping(name, GLFW_KEY_J, CATEGORY)` everywhere | `KeyBindingHelper`: `1.21.1`-`1.21.11`; `KeyMappingHelper`: `26.2` only (module renamed to `fabric-key-mapping-api-v1`) | Jar listing of every floor's `META-INF/jars/`: `fabric-key-binding-api-v1` is present in 0.102.0+1.21, 0.106.1+1.21.2, 0.119.4+1.21.4 and 0.128.2+1.21.5 as well as 1.21.6+. The original port used the deprecated v0 `FabricKeyBinding` builder on 1.21.1-1.21.5 on the mistaken belief that v1 only arrived with 1.21.6; review 1 replaced it |
| 11 | `client/UnusualAchievementsClient.java:20-33` (HUD registration) | `net.fabricmc.fabric.api.client.rendering.v1.hud.{HudElement,HudElementRegistry}` (ordered layers) vs the older, unordered `net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback` | `HudElementRegistry` exists on Fabric API from `0.128.2+1.21.6` onward (the `1.21.8`, `1.21.10`, `1.21.11`, `26.2` floors); `1.21.1`-`1.21.5`'s floors have neither class, only `HudRenderCallback` | `jar` listing of `fabric-rendering-v1` module across all 8 nodes' fabric-api - `hud/` subpackage first appears at `0.128.2+1.21.6` |
| 12 | `client/screen/{AchievementCardScreen,ThemePickerScreen}.java`, `client/screen/DevAchievementListScreen.java` (`EntryList.Row`) | Input events: `net.minecraft.client.input.{KeyEvent,MouseButtonEvent,CharacterEvent}` object params vs raw `int`/`double` params on `Screen.keyPressed`/`mouseClicked`, `GuiEventListener.mouseClicked`/`mouseDragged`, and `KeyMapping.matches` | `>=1.21.9` uses the event-object overloads; `1.21.1`-`1.21.8` use the raw-primitive overloads | `javap` on `GuiEventListener`/`KeyMapping` across `1.21.8` vs `1.21.10` - the whole family of methods flips together at that exact boundary |
| 13 | `fabric/network/NetworkingInit.java` (unchanged - listed for completeness) | `ServerPlayNetworking`/`ServerPlayConnectionEvents`/`PayloadTypeRegistry` (besides #4) compiled identically across all 8 nodes | n/a | Confirmed by every node building clean with no condition needed here |

### The "extract render state" rename + 2D matrix stack (client GUI, the big one)

All of `AboutScreen.java`, `AchievementCardScreen.java`, `AchievementEntryListWidget.java`,
`CardThemeArt.java`, `DevAchievementListScreen.java`, `PlayerAvatarWidget.java`,
`ThemePickerScreen.java`, `UnlockDotHudElement.java` (every client rendering class) carry the same
two-axis split, routed through `ClientCompat` wherever the difference is a call shape and duplicated
inline (via `//? if`) wherever it's a method **signature** (`@Override` target names/params can't be
hidden behind a helper).

| # | File:line (representative) | What differs | Which versions | How verified |
|---|---|---|---|---|
| 14 | `client/compat/ClientCompat.java:10-33` (whole import block) + every screen's own `GuiGraphicsExtractor`/`GuiGraphics` import | 26.2 renamed the whole GUI split: `GuiGraphics`→`GuiGraphicsExtractor`, `render`→`extractRenderState`, `renderWidget`→`extractWidgetRenderState`, `renderContent`→`extractContent`, `renderBackground`→`extractBackground`, `drawString`→`text`, `drawCenteredString`→`centeredText`, `PlayerFaceRenderer`→`PlayerFaceExtractor` | **26.2 only.** Every 1.21.x node (1.21.1 through 1.21.11) uses the older direct names and plain `GuiGraphics` - confirmed via `javap`, no "extract"-named method exists anywhere pre-26.2, including on 1.21.11 | `javap` on `Screen`, `AbstractWidget`, `HudElement`, `PlayerFaceRenderer`/`PlayerFaceExtractor` on 1.21.1 and 1.21.11 vs 26.2 |
| 15 | `client/compat/ClientCompat.java:47-51,183-252` (`pose()`, `pushTranslate`/`pushTransform`) | `GuiGraphics.pose()` returns a 3D `PoseStack` (`pushPose()`/`translate(x,y,z)`/`popPose()`, rotation via `com.mojang.math.Axis.ZP.rotation(float)` → `Quaternionf` → `mulPose`) vs a 2D `Matrix3x2fStack` (`pushMatrix()`/`translate(x,y)`/`popMatrix()`/`rotate(float)`/`scale(x,y)`) | **Lands at 1.21.6**, independent of the 26.2 rename above: `1.21.1`,`1.21.3`,`1.21.4`,`1.21.5` have `PoseStack`; `1.21.8`,`1.21.10`,`1.21.11` already have `Matrix3x2fStack` (before the 26.2 rename), and so does 26.2 | `javap` on `GuiGraphics.pose()`'s return type across all 8 nodes; `javap` on `com.mojang.math.Axis` (in `minecraft-common.jar`, not `-clientonly`) confirming `ZP.rotation(float): Quaternionf` on 1.21.1 |
| 16 | `client/compat/ClientCompat.java:145-181` (`blitTinted`, 4-way `if/elif/elif/elif/else`) | `GuiGraphics.blit()` went through **three** pre-pipeline generations, not two: 1.21.1 has plain `ResourceLocation`-first overloads (10-arg form `blit(id,x,y,width,height,u,v,uWidth,vHeight,texWidth,texHeight)`, no pipeline, no tint); 1.21.3/1.21.4/1.21.5 require a `Function<ResourceLocation,RenderType>` first argument instead (`RenderType.guiTextured(ResourceLocation)` is the matching factory) and still have no tint param; 1.21.6+ (1.21.8, 1.21.10, 1.21.11, 26.2) use the `RenderPipeline`-based 12/13-arg overloads with a real tint parameter | See above - 4 distinct branches: `>=26.2`, `elif >=1.21.11`, `elif >=1.21.6`, `elif >=1.21.3`, `else` (1.21.1 only) | `javap` on `GuiGraphics.blit` across 1.21.1/1.21.3/1.21.4/1.21.5/1.21.8/1.21.10/1.21.11/26.2 individually - three distinct overload families found. **Corrected by review 1:** 1.21.2-1.21.5 DO have a colour parameter (`blit(Function, id, x, y, u, v, w, h, uW, vH, texW, texH, int color)`, written into every vertex) and their blits are batched, so the original shader-colour trick never reached the quad; that branch now passes the tint natively. Only 1.21.1 has no colour parameter; its blit is immediate, so the shader colour works there, with blending switched on around it (off otherwise, which dropped the alpha of every fade) |
| 17 | `client/compat/ClientCompat.java:265-283` (`drawPlayerFace`) | `PlayerFaceRenderer.draw(GuiGraphics, PlayerSkin, x, y, size[, tint])`: the 6-arg tint overload is missing entirely on the `1.21.1` node (only the 5-arg no-tint form exists there); present from `1.21.3` onward. `PlayerSkin`'s own package also moves `client.resources`→`world.entity.player` at the `1.21.10` node, but since this file never names `PlayerSkin` directly (passed through as `Object`, cast internally), that move needed no condition of its own | Tint overload: missing only on `1.21.1`. Class rename (`PlayerFaceRenderer`→`PlayerFaceExtractor`): 26.2 only (axis #14) | `javap` on `PlayerFaceRenderer`/`PlayerFaceExtractor` across all 8 nodes. Review 1: blending is enabled around that shader-colour draw on 1.21.1 (otherwise the alpha of the fade-in was ignored) |
| 18 | `client/screen/AchievementEntryListWidget.java` (whole class javadoc + `Entry`), `client/screen/DevAchievementListScreen.java` (`EntryList`/`EntryList.Row`) | `ObjectSelectionList`/`AbstractSelectionList.Entry` row-height model: `1.21.10`/`1.21.11`/`26.2` support a per-entry height (`addEntry(entry, height)`) and content-relative accessors (`getX()`/`getY()`/`getContentX()`/`getContentY()`, bytecode-confirmed `getContentX()=getX()+2`, `getContentY()=getY()+2`); `1.21.1`-`1.21.8` only have `addEntry(entry)` - **one fixed `itemHeight` for the whole list**, and the old positional `render(graphics, index, top, left, width, height, mouseX, mouseY, hovered, partialTick)` instead of `renderContent`/`extractContent` | Row-height model boundary at the `1.21.10` node (same as axis #12, input events) | `javap` + `javap -c` (bytecode) on `AbstractSelectionList`/`AbstractSelectionList.Entry` on 1.21.1, 1.21.5, 1.21.8, 1.21.10, 1.21.11: confirmed `getRowTop(index) = getY()+4-scroll+index*itemHeight` (fixed-height, no per-row override point exists pre-1.21.10) and, per Guard G6, that the SAME `itemHeight` field also drives wheel-scroll distance (`scrollAmount -= delta*itemHeight/2`) - so `itemHeight=0` reproduces G6's exact bug on the old API too |
| 19 | `client/screen/AchievementEntryListWidget.java` / `DevAchievementListScreen.java` `getRowWidth()` | `AbstractScrollArea.scrollbarWidth()` (an **instance method**) vs the constant `SCROLLBAR_WIDTH` (`protected` on 1.21.1, `public` from ~1.21.8 - no 1.21.x node has the instance method) | `scrollbarWidth()` method: 26.2 only | `javap` on `AbstractScrollArea`/`AbstractSelectionList` across 1.21.1, 1.21.8, 1.21.11, 26.2 |

### `/uadev` client command builder + G22 (item-use hook)

| # | File:line | What differs | Which versions | How verified |
|---|---|---|---|---|
| 20 | `client/compat/ClientCompat.java:82-88` (`literal`), `client/DevCommands.java:15` | `net.fabricmc.fabric.api.client.command.v2.ClientCommandManager` renamed `ClientCommands` | `>=26.2` only | `javap`/jar listing on `fabric-command-api-v2` across 1.21.11's and 26.2's fabric-api - identical API, class renamed |
| 21 | `fabric/listener/custom/InteractionAchievements.java:99-119,240-289` (registration + `onUseItem`, **G22-critical**) | `net.fabricmc.fabric.api.event.player.ItemEvents.USE` (a `@WrapOperation`-style hook: `null` = "didn't handle it, run vanilla"; any real `InteractionResult` including `PASS` short-circuits and replaces vanilla entirely - the original G22 regression was returning `PASS` here) does not exist before the `1.21.11` node's fabric-api. Every earlier node falls back to `UseItemCallback`, an **array-style** callback (same family as `UseBlockCallback`/`UseEntityCallback`, both already used in this file) where `PASS` (or its equivalent) IS the correct "didn't handle it" value - the exact opposite convention. Getting this backwards on either side is a total, mod-wide right-click break (see G22) | `ItemEvents` class itself: only `>=1.21.11`'s fabric-api (`4.1.1+3b89ecf63e`; the `1.21.10` node's `4.0.35` has no such class). `UseItemCallback.interact`'s **return type** is a further 2-way split within the fallback: `InteractionResult` on `>=1.21.2` (every node from `1.21.3` onward), but `InteractionResultHolder<ItemStack>` on the `1.21.1` node specifically (its `interact(Player,Level,InteractionHand)` differs in both param order - swapped vs `ItemEvents.USE` - and return type) | Jar-listed `fabric-events-interaction-v0` across 1.21.10's and 1.21.11's fabric-api (real `ItemEvents.class` with nested `UseCallback`/`UseOnCallback` only from 1.21.11's `4.1.1`). `javap` on `UseItemCallback.interact`'s return type on 1.21.1 (`0.102.0+1.21`) vs 1.21.2 through 1.21.9's builds - confirmed `InteractionResultHolder<ItemStack>` only on the very first one. `InteractionResultHolder.pass(T)` confirmed via `javap` as the matching "didn't handle it" static factory for that shape **Review 1:** the fallback also applies vanilla's spectator + item-cooldown gates (`isOnCooldown(Item)` on 1.21.1, `isOnCooldown(ItemStack)` from 1.21.2), because `UseItemCallback` fires at the HEAD of `ServerPlayerGameMode.useItem`, before them, while `ItemEvents.USE` wraps `Item.use()`, after them. |

## The one mixin (`LivingEntityDamageMixin`, `1.21.1` node only)

This mod otherwise has **zero mixins** (parity doc: "no injection conflicts by construction" -
confirmed by every other node building without one). The `1.21.1` node needs exactly one, for the
same reason BMP's port needed one: the node is compiled against, and declares, the Fabric API floor
for Minecraft 1.21 - `0.102.0+1.21` - and that build has no `ServerLivingEntityEvents.AFTER_DAMAGE`.
(Later 1.21.1 builds, e.g. `0.116.17+1.21.1`, do have it and also run on 1.21, but requiring them
would raise the node's floor; the original port notes wrongly said Fabric API never shipped it for
1.21/1.21.1.) `AFTER_DEATH` (the killing-blow path) is unaffected - it IS present in 0.102.0.
Review 1 compared the mixin with Fabric's own implementation in `fabric-entity-events-v1-0.116.17`:
same target (`LivingEntity.hurt`, intermediary `method_5643`), same `@At("TAIL")`, same
`!isDeadOrDying()` (`method_29504`) guard; Fabric additionally captures the damage amounts, which this
mod never reads. TAIL is the final `ireturn` at offset 868 of `hurt` on both 1.21 and 1.21.1 (identical
bytecode); `die()` runs at offset 685, so a killing blow reaches TAIL already dead and is skipped.

**Design mirrors BMP's own port exactly, including its post-review fixes** (`docs/review-1.md` in
that repo was read before writing this one, specifically to avoid repeating two mistakes found
there):

- **Injection point.** `@Inject(method = "hurt", at = @At("TAIL"))` on `LivingEntity` (target
  confirmed via `javap` on the `1.21.1` node: `public boolean hurt(DamageSource, float)`). `TAIL`
  (not `RETURN`, which fires at every return statement in the method) matters specifically because
  BMP's *first* attempt at this exact mixin used an injection point that also fired on the killing
  blow, double-spawning its effect alongside `AFTER_DEATH` (already registered on every node) - `TAIL`
  only reaches the method's actual final return, which vanilla's own early `return false` exits
  (invulnerable, client side, already dead, fire resistance, a weaker hit during invulnerability
  frames) never reach.
- **Dead/dying guard.** `if (self.isDeadOrDying()) return;` before dispatching - the second half of
  the same fix: `AFTER_DEATH` owns the killing blow, so this mixin has to back off exactly like
  Fabric's own real `AFTER_DAMAGE` implementation does.
- **No captured locals.** BMP's mixin needed `LocalCapture.CAPTURE_FAILHARD` to grab `hurt()`'s
  internal `baseDamageTaken`/`blocked` locals, because its particle effect needs the exact
  pre-armor damage amount and shield-block state Fabric's own event passes. This mod's
  `CombatDeathAchievements.onDamage(LivingEntity, DamageSource)` only reads the victim and the
  `DamageSource` - both already true method parameters of `hurt(DamageSource, float)` - so no local
  capture is needed at all, which also means there's no analogous "wrong locals" risk to guard
  against.
- **Bridge method.** `CombatDeathAchievements.mixinAfterDamage(LivingEntity, DamageSource)`
  (`fabric/listener/custom/CombatDeathAchievements.java`, gated `//? if <1.21.2`) routes through the
  same `Guard.Site DAMAGE_SITE` every other node's `AFTER_DAMAGE` listener uses, so a throwing
  achievement condition degrades identically (max 5 logs, then silenced) regardless of which hook
  fired it.
- **Config surface.** Following BMP's own post-review fix (its finding 5: an always-present, empty
  mixin config was "harmless... but avoidable surface area"), `unusualachievements.mixins.json` is
  entirely **excluded** from `processResources` on every node except `1.21.1`
  (`build.gradle.kts`'s `hasMixins`), and the `"mixins"` key in `fabric.mod.json` is a templated
  `${mixins_entry}` placeholder that expands to nothing on those nodes - so 26.2's jar (and every
  1.21.x node except 1.21.1) has **zero** mixin-related files or keys, identical to the original,
  unported mod. Verified directly: 26.2's built jar has no entry matching `*mixin*`.

**Verified**: the mixin target (`hurt(DamageSource, float)`) exists with the expected signature on
the `1.21.1` node (`javap`); the node compiles with the mixin included, and the mixin class +
templated config are present in the built jar (checked by opening `versions/1.21.1/build/libs/
unusualachievements-1.0+1.21-1.21.1.jar` and reading `fabric.mod.json` back out of it - the
`"mixins": ["unusualachievements.mixins.json"]` key is there, `26.2`'s equivalent jar has neither the
key nor the file).

**Not verified (flagged for the rig, exactly like BMP flagged the same gap):** runtime behavior on a
real game boot. No Minecraft was launched from this session (out of scope per the task). The rig
should specifically exercise, on the `1.21.1` node: a non-lethal hit (must still fire the same
achievements the `AFTER_DAMAGE`-based nodes fire - `friendly_fire_apology` arming,
`snowball_assassin` arming, `warden_ghost` bookkeeping, `buried_alive_escape`, bee-sting tracking for
`bee_gauntlet`), and a killing blow (must NOT double-process - i.e. must still unlock whatever
`AFTER_DEATH`-driven achievements it should, without any sign of the mixin firing a second time for
the same hit). `log_absent` on `InvalidInjectionException`/mixin apply errors during boot.

## Version gaps

Per the playbook: "If vanilla genuinely lacks something on an old version... gate it with a version
condition and write it here - a reviewer must approve every gap." The parity doc states all 50
achievements use only "classic content" (nothing post-1.21), and that held throughout the port - no
achievement, theme, or vanilla-content reference had to be dropped, stubbed, or narrowed on any node.
The only two genuine API/library gaps found, both already covered in detail above:

1. **`ServerLivingEntityEvents.AFTER_DAMAGE`** (`CombatDeathAchievements.java`) - missing from Fabric
   API's `0.102.0+1.21` (the `1.21.1` node's floor). Resolved with `LivingEntityDamageMixin` - see
   "The one mixin" above. This is a Fabric API gap, not a vanilla-content gap; nothing about the
   achievements themselves is affected once the mixin is in place.
2. **`net.fabricmc.fabric.api.event.player.ItemEvents`** (`InteractionAchievements.java`) - missing
   before the `1.21.11` node's fabric-api. Resolved by falling back to `UseItemCallback` (present on
   every node, including `1.21.1`) with the opposite PASS/`null` semantics correctly applied per
   G22 - see item 21 above (Fabric's invoker and its `ServerPlayerGameMode.useItem` HEAD inject treat
   PASS as "fall through to vanilla" on 0.102.0 and 0.106.1+, checked with javap). One firing-point
   difference remains by construction and is compensated: `UseItemCallback` runs before vanilla's
   spectator and item-cooldown checks, `ItemEvents.USE` only after them (it wraps `Item.use()`), so
   the fallback applies the same two checks before evaluating chorus fruit / poisonous potato /
   golden apple (review 1).

No vanilla block, item, entity, or stat referenced by any achievement or theme was found missing on
any node - confirmed by the fact that every entity subpackage import (item 7/8 above) needed only a
*package* change, never a missing-class error, and every `Stats`/`Blocks`/`Items` constant used
compiled identically across all 8 nodes.

## GUI areas rewritten per version group - need runtime screenshots

Per the task: screens are only verifiable at runtime, and every rewritten GUI area should be flagged
explicitly. In priority order (most version-divergent first):

1. **`AchievementEntryListWidget` (the achievement card's own list) and `DevAchievementListScreen`'s
   `/uadev` list** - the row-height model genuinely differs on `1.21.1`/`1.21.3`/`1.21.4`/`1.21.5`/
   `1.21.8` (item 18): every row is padded out to the tallest entry's height instead of hugging its
   own content, so a card with achievements of very different text lengths will show visibly more
   blank space under the shorter ones on those 5 nodes than on `1.21.10`/`1.21.11`/`26.2`. **Screenshot
   target:** open a card with at least 3-4 unlocked achievements of noticeably different text length
   (a short one, one with flavor text, one with a long rarity line) on both an old-list-API node
   (e.g. `1.21.8`) and a new-list-API node (`1.21.10`+), compare row spacing. Review 1 mapped the
   old `render(index, top, left, width, height, ...)` arguments onto the new Entry geometry
   (`left - 2`, `top - 2`, `height + 4` for the card rows; `left`, `top` for the /uadev rows; javap on
   `getRowLeft`/`getRowTop`/`getFirstEntryY`), so plates and text sit on the same pixels; only the
   uniform row pitch remains. **Fix 2 update:** neither list has it any more. Runtime test 1's
   screenshots showed an empty line under entries without a rarity line on 1.21–1.21.8. On ≤1.21.8
   both lists now extend `VariableHeightSelectionList`, which exists only on those nodes; its file is
   commented out by Stonecutter on 1.21.10+, and the lists get it through a conditional `extends`.
   They pass `SCROLL_RATE_BASIS` as `itemHeight`, and the base class overrides every place vanilla
   uses it: `getRowTop`/`getRowBottom`, `getMaxPosition` (1.21.1/1.21.3) / `contentHeight` (1.21.4+),
   `renderListItems`, `ensureVisible`, `getHovered`, and the click hit-test (`mouseClicked` on
   1.21.1/1.21.3, `getChildAt` on 1.21.4+). All of them use each row's own height with 1.21.10's
   geometry (`docs/fix-2.md`, P1/P2). On 1.21.1/1.21.3 a click on a row never reaches vanilla's
   fixed-pitch dispatch, because a `/uadev` row click force-unlocks.
2. **HUD unlock indicator (`UnlockDotHudElement`)** - the gold-dot-to-red-`!` animation's rotation is
   implemented via genuinely different math per era (`Matrix3x2fStack.rotate(float)` vs
   `com.mojang.math.Axis.ZP.rotation(float)` fed through a 3D `PoseStack`, item 15) - both SHOULD
   produce the same visible rotation, but this is the one place the port had to convert between a 2D
   and a 3D rotation representation rather than just renaming a call, so it's the least mechanically
   certain of the ports. **Screenshot/recording target:** trigger an achievement on `1.21.1` (or any
   `<1.21.6` node) and on `26.2`/`1.21.11`, compare the spin-in and coin-flip-morph animations frame
   for frame if possible.
3. **Tinted texture draws (`CardThemeArt`'s theme backgrounds/frames, the theme picker's locked-tile
   greying, the card's fade-in)** - after review 1: `1.21.2`-`1.21.5` pass the tint as the blit's own
   vertex colour (the 13-arg `Function<ResourceLocation,RenderType>` overload), the same mechanism as
   1.21.6+/26.2; only `1.21.1` still uses `RenderSystem.setShaderColor` (its blit is immediate-mode and
   has no colour argument), now with blending switched on around it. **Screenshot target:** theme
   picker with a locked theme on `1.21.1` and `1.21.5`: the locked tile must be greyed, the padlock and
   label after it normal-coloured; card fade-in: the theme art must fade, not pop.
4. **Avatar face tint on the card (`PlayerAvatarWidget`)** - `1.21.1` has no tint-capable
   `PlayerFaceRenderer.draw` (item 17): shader colour + blending around the 5-arg `draw`. **Screenshot
   target:** open your own card on `1.21.1` and grab a frame ~100 ms in: the face must be half-faded.
5. **Screen background order (review 1)** - on `1.21.1`-`1.21.5` `Screen.render()` itself starts with
   `renderBackground()` (blur + dim); the card, theme picker and about screens now draw it first and
   no-op the second call. **Screenshot target:** card, themes, about on `1.21.1` and `1.21.5`: panel
   crisp and undimmed over a blurred world, exactly like `1.21.8`/`26.2`.
6. **Text fade (review 1)** - `1.21.1`-`1.21.5` render text with alpha 0-3 fully opaque
   (`Font.adjustColor`); `ClientCompat.text` skips such draws there. **Screenshot target:** close
   the theme picker / about screen and capture the last frames: no text flash.
7. **Keybind category label in Options → Controls** (item 9) - `1.21.1`-`1.21.8` show the category
   heading via a raw string translation key (`key.categories.unusualachievements.main`, plural,
   newly added to both lang files specifically for this); `1.21.10`+ use the `KeyMapping.Category`
   class with the singular `key.category...` key (Guard G11's exact format). **Screenshot target:**
   Options → Controls on an old node and a new node, confirm both show "Unusual Achievements" (or the
   Russian equivalent) as the category heading, not a raw untranslated key string - this is precisely
   the failure mode G11 already shipped once.

## Open questions / anything uncertain

- **Everything in "GUI areas... need runtime screenshots" above** is the main honest uncertainty in
  this port - none of it was exercised in-game (out of scope for this session, per the task and the
  playbook's "don't launch Minecraft yourself" rule). All of it compiles and, by construction, calls
  the verified-present API for its node, but visual correctness (exact pixel positions, animation
  smoothness, the 1.21.1 shader-colour tint) is unproven. Review 1 re-checked linkage and override
  binding of every jar against every Minecraft version in its range (see docs/review-1.md).
- **`LivingEntityDamageMixin` runtime behavior** (see "The one mixin" → "Not verified") is the single
  highest-value thing for a reviewer or the rig to check first, since a mixin is the one category of
  change in this port that the compiler cannot fully validate (per the playbook's rule 4 - "compiler
  is the oracle, runtime is the judge" applies most sharply here, and BMP's own history shows this
  specific fix pattern gets subtly wrong on a first attempt if not checked against real bytecode).
- **`AchievementEntryListWidget`/`DevAchievementListScreen` row-height fallback (item 18)** is a
  deliberate, documented visual simplification (uniform row height on old nodes) rather than a
  faithful per-row layout - flagged in the class's own javadoc as well as here. It is *not* a
  regression of any parity-doc feature (scrolling, clicking, and content all still work correctly),
  just a visual difference from the newer nodes' tightly-fitted rows.
- **Node-merge opportunities** noted as unproven in `dependency-table.md` Q5 were not attempted here -
  the task specified this 8-node set explicitly, and several of the boundaries found during this port
  (items 7/8's entity-subpackage move at 1.21.11, item 12/18's input-event and list-API move at
  1.21.10, item 15's matrix-stack move at 1.21.6) are real, compiler-verified API differences that
  land at exactly the existing node boundaries or just inside them - further evidence against
  merging, not for it, consistent with what BMP's own port found.
- **Environment hiccups (not code):** partway through this session the Bash tool's `PATH` stopped
  resolving standard Unix coreutils (`grep`, `find`, `unzip`, even `ls`) inside this repo's working
  directory for reasons unrelated to the mod (a separate foreground application on this machine,
  `Eden` - a Nintendo Switch emulator, unrelated to this task - was also independently observed
  consuming a large, fluctuating amount of committed memory during the same stretch, twice crashing
  the Gradle daemon with the exact native-allocation-failure pattern documented in this machine's own
  "test machine constraints" notes; a small, permanent mitigation - capping forked `JavaCompile`
  workers at 256m - was added to `build.gradle.kts` because of it). Neither issue reflects a problem
  with the mod or the port; both builds and verifications were simply redone in PowerShell (via
  `System.IO.Compression.ZipFile` for jar inspection) once the coreutils weren't available, and the
  Gradle builds were retried once free system memory recovered.

## Bugs of the 26.2 original fixed on every node (review 1, fix 2)

- **`mooshroom_lightning`** (and the Mushroom Island theme behind it) was wired to
  `ServerLivingEntityEvents.MOB_CONVERSION`. Lightning never converts a mooshroom - `MushroomCow.thunderHit`
  flips its variant in place (`setVariant`, javap on 1.21.1/1.21.5/1.21.11/26.2) - while shearing one is a
  mooshroom -> cow `convertTo`, so the achievement was granted to everyone within 8 blocks of a sheared
  mooshroom and never for lightning. Now `ServerEntityEvents.ENTITY_LOAD` snapshots the mooshrooms within
  reach of every new `LightningBolt` and an `END_SERVER_TICK` poll (empty-list early return) grants the
  achievement to players within 8 blocks of a mooshroom whose variant changed within 20 ticks. The
  `MOB_CONVERSION` listener is gone. The /uadev condition text says what it now checks.
- **`anvil_of_regret`** could never unlock: the check sat behind `damageSource.getEntity() instanceof
  ServerPlayer`, but a falling anvil's source is `DamageSources.anvil(fallingBlockEntity)` (javap, 26.2),
  so the attacker is never a player. Now keyed on the victim.
- **`friendly_fire_apology`** ("hit an iron golem and die to its retaliation") was granted to a player who
  KILLED a golem within 5 s of hitting it. Now: the victim is the player, the killer is the golem that
  player hit within 5 s (armed per golem + player pair).
- **`own_tnt_death`** ("light TNT and die to its blast") was granted whenever the igniter's TNT killed
  anything within 5 s, a passing cow included. Now the victim has to be the player who lit it.
- **Death listener NPE on player kills without a weapon item** (fix 2, found by runtime test 1 on all 13
  pairs). The `triple_kill` tracker ran first in `onDeath` and called `damageSource.getWeaponItem().isEmpty()`.
  `getWeaponItem()` is `null` when the direct entity is neither living nor an arrow/trident (javap, same
  on all 8 nodes: `Entity.getWeaponItem()` returns null). So a player's own TNT, an end crystal, a
  hit-back fireball, a snowball, a potion or a firework threw an NPE, and the single Guard around
  `onDeath` skipped every later check for that death. `own_tnt_death` could never unlock, and the
  attacker checks never ran for such kills. Now a null weapon counts as the direct entity's type, and
  every check in `onDeath`/`onDamage` has its own Guard (same site). Details: `docs/fix-2.md`.
- **Self-kills counted as kills** (fix 2, E2). A player killed by their own arrow, TNT or crystal was
  the "attacker" of their own death. So `falling_star`, `blind_marksman` and `hairs_breadth_duel`
  could fire for it, and it counted toward `triple_kill`. Self-damage at half a heart also armed
  `hairs_breadth_duel`, and `lightning_farmer` could credit the bolt's own victim. Every attacker-side
  text is about killing something else. The attacker is now null when it is the victim; the
  `hairs_breadth_duel` arming and the `lightning_farmer` candidate loop skip the victim. Victim-side
  checks are unchanged.
