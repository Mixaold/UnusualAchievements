package dev.semisaint.unusualachievements.fabric.listener.custom;

import dev.semisaint.unusualachievements.core.RollingEventLog;
import dev.semisaint.unusualachievements.core.TimedFlag;
import dev.semisaint.unusualachievements.fabric.listener.LavaStandPoller;
import dev.semisaint.unusualachievements.fabric.listener.UnlockDispatcher;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.util.Guard;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.warden.Warden;
// Entity subpackage nesting (bee/chicken/cow/equine/golem/zombie/villager) lands at the 1.21.11
// node, not at 26.2 - confirmed via jar listing: 1.21.11's minecraft-common.jar already has the
// nested layout, matching 26.2 exactly; every node through 1.21.10 has the flat layout.
//? if >=1.21.11 {
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
//? } else {
/*import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
*///? }
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Every achievement whose trigger is "an entity died" or "an entity took damage", clustered here
 * because they all hang off the same net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
 * class (AFTER_DEATH / AFTER_DAMAGE / ALLOW_DAMAGE), plus mooshroom_lightning's bolt watch. pyromancers_handshake lives here too - it is
 * the original, already-shipped custom achievement, just relocated out of the single do-everything
 * CustomAchievementListener this cluster replaces.
 */
public final class CombatDeathAchievements {
	private static final long MIN_LAVA_TICKS = 60;
	private static final long FRIENDLY_FIRE_WINDOW_TICKS = 100; // 5s
	private static final long SNOWBALL_ASSASSIN_WINDOW_TICKS = 60; // 3s
	private static final long TRIPLE_KILL_WINDOW_TICKS = 200; // 10s
	private static final int TRIPLE_KILL_DISTINCT_WEAPONS = 3;
	private static final long BEE_GAUNTLET_WINDOW_TICKS = 100; // 5s
	private static final int BEE_GAUNTLET_DISTINCT_BEES = 3;
	private static final long HAIRS_BREADTH_WINDOW_TICKS = 20; // 1s - same-tick in practice, small buffer
	private static final float HALF_HEART = 1f;
	private static final double LIGHTNING_FARMER_RANGE_SQ = 16.0 * 16.0;
	private static final double FALLING_STAR_MIN_FALL_DISTANCE = 4.0;

	private static final Guard.Site DEATH_SITE = new Guard.Site("combat death listener");
	private static final Guard.Site DAMAGE_SITE = new Guard.Site("combat damage listener");
	private static final Guard.Site ALLOW_DAMAGE_SITE = new Guard.Site("combat allow-damage listener");
	private static final Guard.Site LIGHTNING_LOAD_SITE = new Guard.Site("lightning bolt load listener");
	private static final Guard.Site LIGHTNING_POLL_SITE = new Guard.Site("mooshroom lightning poll tick");
	private static final Guard.Site ELYTRA_POLL_SITE = new Guard.Site("elytra deploy poll tick");
	private static final Guard.Site DISCONNECT_SITE = new Guard.Site("combat disconnect cleanup");

	/** Once every 30s: these windows are 1-10s long, so anything swept is long dead. */
	private static final int HOUSEKEEPING_INTERVAL_TICKS = 600;

	// Marked when a player hits an iron golem / a snowball hits a mob / a villager trade completes
	// (the latter marked from InteractionAchievements) - each is a short window during which a
	// specific follow-up death completes the achievement.
	private record GolemHit(UUID golem, UUID player) {
	}

	private static final TimedFlag<GolemHit> FRIENDLY_FIRE_ARMED = new TimedFlag<>();
	private static final TimedFlag<UUID> SNOWBALLED = new TimedFlag<>();
	private static final TimedFlag<UUID> HAIRS_BREADTH_ARMED = new TimedFlag<>();
	static final TimedFlag<UUID> TRADE_BETRAYAL_ARMED = new TimedFlag<>();
	// Armed by BlockBreakAchievements when a player breaks the block directly under an anvil -
	// keyed by player, not by anvil, since the anvil entity that eventually lands the hit is a
	// different object from the block that started falling.
	static final TimedFlag<UUID> ANVIL_ARMED = new TimedFlag<>();

	// warden_ghost doesn't fit any of the shared primitives: it needs "which wardens have ever hit
	// this player", not a single sustained/timed flag - a dedicated one-off map, as the plan calls for.
	private static final Map<UUID, Set<UUID>> WARDENS_THAT_HIT_PLAYER = new HashMap<>();
	// snowball_assassin: fall damage has no attacker entity, so the credited player can't be read
	// off the fatal DamageSource - it has to be looked up from who threw the snowball earlier.
	private static final Map<UUID, UUID> SNOWBALL_THROWER = new HashMap<>();
	// elytra_denial: per-tick isFallFlying() transition tracking - no confirmed Fabric event fires
	// on elytra deployment, so this is a poll like everything else here without one.
	private static final Map<UUID, Boolean> WAS_FALL_FLYING = new HashMap<>();
	private static final TimedFlag<UUID> ELYTRA_JUST_DEPLOYED = new TimedFlag<>();
	private static final long ELYTRA_DENIAL_WINDOW_TICKS = 40; // 2s

	// mooshroom_lightning: a bolt flips a mooshroom's variant in place (MushroomCow.thunderHit ->
	// setVariant, no conversion), so every freshly spawned bolt snapshots the mooshrooms it can reach
	// and the next ticks look for one whose variant changed. Lives for a second at most; bolts hit
	// within their first ticks.
	private record MooshroomSnapshot(MushroomCow cow, Object variant) {
	}

	private record BoltWatch(ServerLevel level, long expiresAtTick, List<MooshroomSnapshot> mooshrooms) {
	}

	private static final List<BoltWatch> BOLT_WATCHES = new ArrayList<>();
	private static final long BOLT_WATCH_TICKS = 20;

	private static final RollingEventLog<UUID, Object> KILL_WEAPON_LOG = new RollingEventLog<>();
	private static final RollingEventLog<UUID, UUID> BEE_STING_LOG = new RollingEventLog<>();

	private CombatDeathAchievements() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> Guard.run(DEATH_SITE, () ->
			onDeath(entity, damageSource)));
		// Fabric API never shipped AFTER_DAMAGE for the fabric-api floor this node compiles against
		// (0.102.0+1.21 - the lowest in the 1.21.1 node's >=1.21 <=1.21.1 range; later 1.21.1 builds
		// such as 0.116.17+1.21.1 do have it, but requiring them would raise this node's Fabric API
		// floor). LivingEntityDamageMixin reproduces it for this node only - see docs/port-notes.md
		// and the mixin's own javadoc (same gap, same fix BetterMobParticles already used).
		//? if >=1.21.2 {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> Guard.run(DAMAGE_SITE, () ->
			onDamage(entity, source)));
		//? }
		// mooshroom_lightning used to hang off MOB_CONVERSION, which lightning never fires for a
		// mooshroom (its variant flips in place) while shearing one - a mooshroom -> cow conversion -
		// does, so the achievement went to whoever stood near a pair of shears instead (bug in the
		// original 26.2 release too; docs/review-1.md). Now watched from the bolt's side.
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> Guard.run(LIGHTNING_LOAD_SITE, () -> {
			if (entity instanceof LightningBolt bolt) {
				watchBolt(bolt, world);
			}
		}));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> Guard.run(LIGHTNING_POLL_SITE, () ->
			pollBoltWatches(server.getTickCount())));

		// hairs_breadth_duel needs each combatant's health *before* the blow that might kill them -
		// AFTER_DAMAGE/AFTER_DEATH already reflect post-hit (possibly clamped-to-zero) health, so this
		// has to be a pre-check. Always returns true: it only observes, never blocks the hit.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			Guard.run(ALLOW_DAMAGE_SITE, () -> checkHairsBreadthDuel(entity, source));
			return true;
		});

		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> Guard.run(ELYTRA_POLL_SITE, () -> {
			long currentTick = server.getTickCount();
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				boolean flyingNow = player.isFallFlying();
				boolean flyingBefore = WAS_FALL_FLYING.getOrDefault(player.getUUID(), false);
				if (flyingNow && !flyingBefore) {
					ELYTRA_JUST_DEPLOYED.mark(player.getUUID(), currentTick, ELYTRA_DENIAL_WINDOW_TICKS);
				}
				WAS_FALL_FLYING.put(player.getUUID(), flyingNow);
			}
			if (currentTick % HOUSEKEEPING_INTERVAL_TICKS == 0) {
				pruneExpired(currentTick);
			}
		}));

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Guard.run(DISCONNECT_SITE, () -> {
			ServerPlayer player = handler.getPlayer();
			if (player == null) {
				return;
			}
			UUID id = player.getUUID();
			WAS_FALL_FLYING.remove(id);
			WARDENS_THAT_HIT_PLAYER.remove(id);
			ELYTRA_JUST_DEPLOYED.clear(id);
			HAIRS_BREADTH_ARMED.clear(id);
			KILL_WEAPON_LOG.clear(id);
			BEE_STING_LOG.clear(id);
		}));
	}

	/**
	 * The entity-keyed windows are the ones that matter here: SNOWBALLED and SNOWBALL_THROWER gain a
	 * key for every mob any thrown projectile clips, FRIENDLY_FIRE_ARMED for every punched iron golem,
	 * TRADE_BETRAYAL_ARMED for every completed trade - and nothing removes them, because the entity
	 * they name is usually dead or unloaded long before anyone would look the key up again.
	 */
	private static void pruneExpired(long currentTick) {
		FRIENDLY_FIRE_ARMED.pruneExpired(currentTick);
		SNOWBALLED.pruneExpired(currentTick);
		HAIRS_BREADTH_ARMED.pruneExpired(currentTick);
		TRADE_BETRAYAL_ARMED.pruneExpired(currentTick);
		ANVIL_ARMED.pruneExpired(currentTick);
		ELYTRA_JUST_DEPLOYED.pruneExpired(currentTick);
		// Paired with SNOWBALLED - the thrower lookup is only meaningful while that flag is live.
		SNOWBALL_THROWER.keySet().removeIf(victimId -> !SNOWBALLED.isActive(victimId, currentTick));
		KILL_WEAPON_LOG.pruneExpired(currentTick, TRIPLE_KILL_WINDOW_TICKS);
		BEE_STING_LOG.pruneExpired(currentTick, BEE_GAUNTLET_WINDOW_TICKS);
	}

	/**
	 * Every window here is measured against MinecraftServer.getTickCount(), which restarts at 0 with
	 * each world. Carried across, an "expires at tick 500 000" left over from the previous world reads
	 * as active for the whole first seven hours of the next one - so the first death in a fresh world
	 * would hand out insurance_speedrun, own_tnt_death and friends for free. LavaStandPoller already
	 * documented and handled this for its own tracker; the rest of the state needs the same treatment.
	 */
	public static void reset() {
		FRIENDLY_FIRE_ARMED.clearAll();
		SNOWBALLED.clearAll();
		HAIRS_BREADTH_ARMED.clearAll();
		TRADE_BETRAYAL_ARMED.clearAll();
		ANVIL_ARMED.clearAll();
		ELYTRA_JUST_DEPLOYED.clearAll();
		BOLT_WATCHES.clear();
		WARDENS_THAT_HIT_PLAYER.clear();
		SNOWBALL_THROWER.clear();
		WAS_FALL_FLYING.clear();
		KILL_WEAPON_LOG.clearAll();
		BEE_STING_LOG.clearAll();
	}

	private static void checkHairsBreadthDuel(LivingEntity entity, DamageSource source) {
		if (!(entity instanceof ServerPlayer victim) || !(source.getEntity() instanceof ServerPlayer attacker)) {
			return;
		}
		// Hurting yourself at half a heart is not a duel. Arming on it also let ANY other player who
		// finished this one off within the window get the achievement without their own health being
		// checked (docs/fix-2.md).
		if (attacker == victim) {
			return;
		}
		if (!(victim.level() instanceof ServerLevel level)) {
			return;
		}
		if (victim.getHealth() <= HALF_HEART && attacker.getHealth() <= HALF_HEART) {
			HAIRS_BREADTH_ARMED.mark(victim.getUUID(), level.getServer().getTickCount(), HAIRS_BREADTH_WINDOW_TICKS);
		}
	}

	//? if <1.21.2 {
	/*public static void mixinAfterDamage(LivingEntity victim, DamageSource source) {
		// Entry point for the 1.21.1 node's LivingEntityDamageMixin (see docs/port-notes.md) - the
		// same Guard.Site every other node's AFTER_DAMAGE listener already runs through, so a
		// throwing achievement condition degrades identically (max 5 logs, then silenced) whether
		// the hook came from Fabric API or from this mixin fallback.
		Guard.run(DAMAGE_SITE, () -> onDamage(victim, source));
	}
	*///? }

	private static void onDamage(LivingEntity victim, DamageSource source) {
		if (!(victim.level() instanceof ServerLevel level)) {
			return;
		}
		long currentTick = level.getServer().getTickCount();

		// One Guard per check, same reasoning as onDeath: the checks are independent, so one that
		// throws must not cost the others this hit.

		// friendly_fire_apology, direction 1: player hit the golem - arm the return-swing window for
		// exactly this golem and this player (direction 2 is in onDeath).
		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof IronGolem golem && source.getEntity() instanceof ServerPlayer hitter) {
				FRIENDLY_FIRE_ARMED.mark(new GolemHit(golem.getUUID(), hitter.getUUID()), currentTick, FRIENDLY_FIRE_WINDOW_TICKS);
			}
		});

		// snowball_assassin: vanilla still runs a zero-damage hurt() for projectile knockback, so a
		// thrown-projectile hit shows up here even against a target the snowball can't truly harm.
		Guard.run(DAMAGE_SITE, () -> {
			if (source.is(DamageTypes.THROWN) && source.getEntity() instanceof ServerPlayer thrower && victim instanceof Mob) {
				SNOWBALLED.mark(victim.getUUID(), currentTick, SNOWBALL_ASSASSIN_WINDOW_TICKS);
				SNOWBALL_THROWER.put(victim.getUUID(), thrower.getUUID());
			}
		});

		// warden_ghost bookkeeping: remember every warden that has ever landed a hit on this player.
		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof ServerPlayer player && source.getEntity() instanceof Warden warden) {
				WARDENS_THAT_HIT_PLAYER.computeIfAbsent(player.getUUID(), id -> new HashSet<>()).add(warden.getUUID());
			}
		});

		// buried_alive_escape: no extra state needed - AFTER_DAMAGE already fires post-application,
		// so the entity's current health already reflects this hit.
		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof ServerPlayer player && source.is(DamageTypes.IN_WALL)
				&& player.getHealth() > 0f && player.getHealth() < 4f) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.BURIED_ALIVE_ESCAPE);
			}
		});

		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof ServerPlayer stungPlayer && source.is(DamageTypes.STING) && source.getEntity() instanceof Bee bee) {
				int distinctBees = BEE_STING_LOG.recordAndCountDistinct(stungPlayer.getUUID(), bee.getUUID(), currentTick, BEE_GAUNTLET_WINDOW_TICKS);
				if (distinctBees >= BEE_GAUNTLET_DISTINCT_BEES && stungPlayer.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
					UnlockDispatcher.unlock(stungPlayer, AchievementDefinitions.BEE_GAUNTLET);
				}
			}
		});
	}

	/**
	 * A bolt strikes every living entity in AABB(x-3, y-3, z-3, x+3, y+9, z+3) (LightningBolt.tick) -
	 * the snapshot box is one block wider so a mooshroom stepping in before the strike still counts.
	 * Visual-only bolts strike nothing, so they can never flip a variant and never grant anything.
	 */
	private static void watchBolt(LightningBolt bolt, ServerLevel level) {
		AABB reach = new AABB(bolt.getX() - 4, bolt.getY() - 4, bolt.getZ() - 4, bolt.getX() + 4, bolt.getY() + 10, bolt.getZ() + 4);
		List<MooshroomSnapshot> mooshrooms = new ArrayList<>();
		for (MushroomCow cow : level.getEntitiesOfClass(MushroomCow.class, reach)) {
			mooshrooms.add(new MooshroomSnapshot(cow, cow.getVariant()));
		}
		if (!mooshrooms.isEmpty()) {
			BOLT_WATCHES.add(new BoltWatch(level, level.getServer().getTickCount() + BOLT_WATCH_TICKS, mooshrooms));
		}
	}

	private static void pollBoltWatches(long currentTick) {
		if (BOLT_WATCHES.isEmpty()) {
			return;
		}
		var watches = BOLT_WATCHES.iterator();
		while (watches.hasNext()) {
			BoltWatch watch = watches.next();
			var snapshots = watch.mooshrooms().iterator();
			while (snapshots.hasNext()) {
				MooshroomSnapshot snapshot = snapshots.next();
				MushroomCow cow = snapshot.cow();
				if (cow.isRemoved()) {
					snapshots.remove();
				} else if (cow.getVariant() != snapshot.variant()) {
					snapshots.remove();
					onMooshroomStruck(watch.level(), cow);
				}
			}
			if (watch.mooshrooms().isEmpty() || currentTick >= watch.expiresAtTick()) {
				watches.remove();
			}
		}
	}

	/** mooshroom_lightning: everyone within 8 blocks of the mooshroom whose variant the bolt flipped. */
	private static void onMooshroomStruck(ServerLevel level, MushroomCow cow) {
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			if (player.level() == level && player.distanceToSqr(cow) <= 64.0) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.MOOSHROOM_LIGHTNING);
			}
		}
	}

	private static void onDeath(LivingEntity victim, DamageSource damageSource) {
		if (!(victim.level() instanceof ServerLevel level)) {
			return;
		}
		ServerPlayer creditedPlayer = damageSource.getEntity() instanceof ServerPlayer p ? p : null;
		// The attacker. A player credited with their OWN death (own arrow falling back, own TNT, a
		// crystal they hit) killed nothing: every attacker-side achievement reads "kill a mob / a
		// villager / the Warden / the Wither / the Dragon / another player", and none is meant to
		// include yourself. The original counted it anyway (docs/fix-2.md). The victim-side checks
		// never read this variable.
		ServerPlayer player = creditedPlayer != victim ? creditedPlayer : null;
		long currentTick = level.getServer().getTickCount();

		// Every check below runs in its own Guard (same site, so the same 5-log budget). They are
		// independent of each other, and with one Guard around the whole method a single throwing check
		// silently cancelled every check after it for that death: triple_kill's tracker threw on every
		// player-credited explosion, so own_tnt_death and the whole attacker block never ran for those
		// (docs/fix-2.md). The Guard around onDeath in register() now only covers the lines above.
		if (player != null) {
			Guard.run(DEATH_SITE, () -> recordKillForTripleKill(player, damageSource, currentTick));
		}

		if (victim instanceof Creeper creeper) {
			Guard.run(DEATH_SITE, () -> handlePyromancersHandshake(creeper, damageSource, level, currentTick));
		}
		// last_words has no attacker requirement at all - falling, drowning, a zombie, anything
		// qualifies as long as the death follows the chat message closely enough.
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer lastWordsVictim && SocialAchievements.LAST_WORDS_ARMED.isActive(lastWordsVictim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(lastWordsVictim, AchievementDefinitions.LAST_WORDS);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer insuredVictim && InteractionAchievements.INSURANCE_ARMED.isActive(insuredVictim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(insuredVictim, AchievementDefinitions.INSURANCE_SPEEDRUN);
			}
		});
		// snowball_assassin: fall damage carries no attacker, so this must be resolved independently
		// of the `player` (attacker) variable, via whoever threw the snowball earlier.
		Guard.run(DEATH_SITE, () -> {
			if (damageSource.is(DamageTypes.FALL) && SNOWBALLED.isActive(victim.getUUID(), currentTick)) {
				UUID throwerId = SNOWBALL_THROWER.get(victim.getUUID());
				ServerPlayer thrower = throwerId != null ? level.getServer().getPlayerList().getPlayer(throwerId) : null;
				if (thrower != null) {
					UnlockDispatcher.unlock(thrower, AchievementDefinitions.SNOWBALL_ASSASSIN);
				}
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer elytraVictim && damageSource.is(DamageTypes.FALL)
				&& ELYTRA_JUST_DEPLOYED.isActive(elytraVictim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(elytraVictim, AchievementDefinitions.ELYTRA_DENIAL);
			}
		});
		Guard.run(DEATH_SITE, () -> handleLightningFarmer(victim, damageSource, level));
		// The three "... then die to it" achievements below are about the VICTIM, so they must not sit
		// behind the attacker check further down. In the original 26.2 release they did (docs/review-1.md):
		// anvil_of_regret could never unlock (a falling anvil's DamageSource names the FallingBlockEntity,
		// never a player), friendly_fire_apology went to whoever KILLED a golem they had just hit, and
		// own_tnt_death to anyone whose TNT killed anything, themselves or a passing cow.
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer anvilVictim && damageSource.is(DamageTypes.FALLING_ANVIL)
				&& ANVIL_ARMED.isActive(anvilVictim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(anvilVictim, AchievementDefinitions.ANVIL_OF_REGRET);
			}
		});
		// friendly_fire_apology, direction 2: the golem this player hit kills them inside the window.
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer golemVictim && damageSource.getEntity() instanceof IronGolem golem
				&& FRIENDLY_FIRE_ARMED.isActive(new GolemHit(golem.getUUID(), golemVictim.getUUID()), currentTick)) {
				UnlockDispatcher.unlock(golemVictim, AchievementDefinitions.FRIENDLY_FIRE_APOLOGY);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer tntVictim && isExplosion(damageSource)
				&& InteractionAchievements.OWN_TNT_ARMED.isActive(tntVictim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(tntVictim, AchievementDefinitions.OWN_TNT_DEATH);
			}
		});
		if (player == null) {
			// A self-kill still ends that player's life: keep the warden-encounter reset at the end of
			// this method running for it, as it did before self-kills were excluded above.
			Guard.run(DEATH_SITE, () -> forgetWardensIfDead(creditedPlayer));
			return;
		}
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof Zombie zombie && zombie.isBaby() && zombie.getVehicle() instanceof Chicken
				&& player.getVehicle() instanceof Horse) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.CAVALRY_DUEL);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (damageSource.is(DamageTypes.ARROW) && player.hasEffect(MobEffects.BLINDNESS)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.BLIND_MARKSMAN);
			}
		});
		// Plain onGround()==false fired off routine jump-attacks (a single hop is airborne too) -
		// requiring a real fall in progress makes this an actual trick shot, not incidental combat.
		Guard.run(DEATH_SITE, () -> {
			if (!player.onGround() && player.fallDistance >= FALLING_STAR_MIN_FALL_DISTANCE) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.FALLING_STAR);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof Villager villager && TRADE_BETRAYAL_ARMED.isActive(villager.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.TRADE_BETRAYAL);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof Warden warden) {
				Set<UUID> hitBy = WARDENS_THAT_HIT_PLAYER.get(player.getUUID());
				if (hitBy == null || !hitBy.contains(warden.getUUID())) {
					UnlockDispatcher.unlock(player, AchievementDefinitions.WARDEN_GHOST);
				}
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof EnderDragon && player.getHealth() <= 1f
				&& !player.getInventory().contains(stack -> stack.is(Items.TOTEM_OF_UNDYING))) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.DRAGON_NO_TOTEM);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof WitherBoss && isBareOfArmor(player)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.NAKED_KING);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer victimPlayer && HAIRS_BREADTH_ARMED.isActive(victimPlayer.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.HAIRS_BREADTH_DUEL);
			}
		});

		Guard.run(DEATH_SITE, () -> forgetWardensIfDead(player));
	}

	private static void forgetWardensIfDead(ServerPlayer player) {
		if (player != null && (player.isDeadOrDying() || player.getHealth() <= 0f)) {
			WARDENS_THAT_HIT_PLAYER.remove(player.getUUID());
		}
	}

	private static void handlePyromancersHandshake(Creeper creeper, DamageSource damageSource, ServerLevel level, long currentTick) {
		if (!(damageSource.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		if (!player.getMainHandItem().isEmpty()) {
			return;
		}
		if (!level.isThundering()) {
			return;
		}
		if (!LavaStandPoller.hasStoodInLavaFor(player.getUUID(), currentTick, MIN_LAVA_TICKS)) {
			return;
		}
		UnlockDispatcher.unlock(player, AchievementDefinitions.PYROMANCERS_HANDSHAKE);
	}

	/**
	 * lightning_farmer: vanilla's LightningBolt doesn't record who summoned it, so the credited
	 * player is approximated as "the nearby player who could plausibly have caused this" - holding a
	 * Channeling trident, standing on gold, during the same thunderstorm the bolt required anyway.
	 * Documented approximation, same category as snowball_assassin's thrower lookup.
	 */
	private static void handleLightningFarmer(LivingEntity victim, DamageSource damageSource, ServerLevel level) {
		if (!damageSource.is(DamageTypes.LIGHTNING_BOLT) || !level.isThundering()) {
			return;
		}
		for (ServerPlayer candidate : level.getServer().getPlayerList().getPlayers()) {
			// "Kill a mob with lightning": the bolt that killed you was not your kill, even if you were
			// standing on gold holding the trident. Another candidate nearby may still be the summoner.
			if (candidate == victim) {
				continue;
			}
			if (candidate.level() != level || candidate.distanceToSqr(victim) > LIGHTNING_FARMER_RANGE_SQ) {
				continue;
			}
			if (!hasChannelingTrident(candidate)) {
				continue;
			}
			if (!level.getBlockState(candidate.blockPosition().below()).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)) {
				continue;
			}
			UnlockDispatcher.unlock(candidate, AchievementDefinitions.LIGHTNING_FARMER);
			return;
		}
	}

	private static boolean hasChannelingTrident(ServerPlayer player) {
		ItemStack mainHand = player.getMainHandItem();
		if (!mainHand.is(Items.TRIDENT)) {
			return false;
		}
		var registry = player.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		var channeling = registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.CHANNELING);
		return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(channeling, mainHand) > 0;
	}

	private static void recordKillForTripleKill(ServerPlayer player, DamageSource damageSource, long currentTick) {
		Object category = killWeaponCategory(damageSource);
		if (category == null) {
			return;
		}
		int distinct = KILL_WEAPON_LOG.recordAndCountDistinct(player.getUUID(), category, currentTick, TRIPLE_KILL_WINDOW_TICKS);
		if (distinct >= TRIPLE_KILL_DISTINCT_WEAPONS) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.TRIPLE_KILL);
		}
	}

	/**
	 * triple_kill's "weapon type" for one kill, or null if nothing can be named.
	 *
	 * <p>DamageSource.getWeaponItem() is the DIRECT entity's weapon: the held item for a melee hit
	 * (empty stack = fists, counted as "hand"), the bow or crossbow that fired an arrow, the trident
	 * itself. It returns null - not an empty stack - when there is no direct entity, and when the
	 * direct entity is not something that wields an item: base Entity.getWeaponItem() returns null
	 * (javap on 1.21.1, 1.21.5, 1.21.11 and 26.2; only LivingEntity, Player, AbstractArrow and
	 * ThrownTrident override it, and AbstractArrow's firedFromWeapon can itself be null). So a
	 * player's primed TNT, deflected fireball, snowball, splash potion, firework rocket or end
	 * crystal all give null here. The original code called isEmpty() on it and threw
	 * (docs/fix-2.md).
	 *
	 * <p>Such a kill still counts: the thing that delivered the blow IS the weapon type, and a TNT kill
	 * is as different from a sword kill as a punch is. So it is categorised by the direct entity's
	 * type, which can never collide with an Item or with "hand". Several mobs killed by one blast
	 * share that category and count once, as intended.
	 */
	private static Object killWeaponCategory(DamageSource damageSource) {
		ItemStack weapon = damageSource.getWeaponItem();
		if (weapon != null) {
			return weapon.isEmpty() ? "hand" : weapon.getItem();
		}
		Entity direct = damageSource.getDirectEntity();
		return direct != null ? direct.getType() : null;
	}

	private static boolean isExplosion(DamageSource source) {
		return source.is(DamageTypes.EXPLOSION) || source.is(DamageTypes.PLAYER_EXPLOSION);
	}

	private static boolean isBareOfArmor(ServerPlayer player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
			&& player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
			&& player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
			&& player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
	}
}
