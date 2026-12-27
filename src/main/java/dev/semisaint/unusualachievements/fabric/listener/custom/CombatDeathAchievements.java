package dev.semisaint.unusualachievements.fabric.listener.custom;

import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.RollingEventLog;
import dev.semisaint.unusualachievements.core.TimedFlag;
import dev.semisaint.unusualachievements.fabric.listener.LavaStandPoller;
import dev.semisaint.unusualachievements.fabric.listener.UnlockDispatcher;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
//? if >=1.19.2 {
import net.minecraft.world.entity.monster.warden.Warden;
//? } else {
/*import net.minecraft.world.entity.monster.ElderGuardian;
*///? }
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class CombatDeathAchievements {
	private static final long MIN_LAVA_TICKS = 60;
	private static final long FRIENDLY_FIRE_WINDOW_TICKS = 100; // 5s
	private static final long SNOWBALL_ASSASSIN_WINDOW_TICKS = 60; // 3s
	private static final long TRIPLE_KILL_WINDOW_TICKS = 200; // 10s
	private static final int TRIPLE_KILL_DISTINCT_WEAPONS = 3;
	private static final long BEE_GAUNTLET_WINDOW_TICKS = 100; // 5s
	private static final int BEE_GAUNTLET_DISTINCT_BEES = 3;
	private static final long HAIRS_BREADTH_WINDOW_TICKS = 20;
	private static final float HALF_HEART = 1f;
	private static final double LIGHTNING_FARMER_RANGE_SQ = 16.0 * 16.0;
	private static final double FALLING_STAR_MIN_FALL_DISTANCE = 4.0;
	private static final int HOUSEKEEPING_INTERVAL_TICKS = 600;

	private static final Guard.Site DEATH_SITE = new Guard.Site("combat death listener");
	private static final Guard.Site DAMAGE_SITE = new Guard.Site("combat damage listener");
	private static final Guard.Site ALLOW_DAMAGE_SITE = new Guard.Site("combat allow-damage listener");
	private static final Guard.Site LIGHTNING_LOAD_SITE = new Guard.Site("lightning bolt load listener");
	private static final Guard.Site LIGHTNING_POLL_SITE = new Guard.Site("mooshroom lightning poll tick");
	private static final Guard.Site ELYTRA_POLL_SITE = new Guard.Site("elytra deploy poll tick");
	private static final Guard.Site DISCONNECT_SITE = new Guard.Site("combat disconnect cleanup");

	private static final class GolemHit {
		final UUID golem;
		final UUID player;
		GolemHit(UUID golem, UUID player) {
			this.golem = golem;
			this.player = player;
		}
		@Override public boolean equals(Object o) {
			if (this == o) return true;
			if (!(o instanceof GolemHit)) return false;
			GolemHit that = (GolemHit) o;
			return Objects.equals(golem, that.golem) && Objects.equals(player, that.player);
		}
		@Override public int hashCode() { return Objects.hash(golem, player); }
	}

	private static final class MooshroomSnapshot {
		final MushroomCow cow;
		final Object variant;
		MooshroomSnapshot(MushroomCow cow, Object variant) {
			this.cow = cow;
			this.variant = variant;
		}
	}

	private static final class BoltWatch {
		final ServerLevel level;
		final long expiresAtTick;
		final List<MooshroomSnapshot> mooshrooms;
		BoltWatch(ServerLevel level, long expiresAtTick, List<MooshroomSnapshot> mooshrooms) {
			this.level = level;
			this.expiresAtTick = expiresAtTick;
			this.mooshrooms = mooshrooms;
		}
	}

	private static final TimedFlag<GolemHit> FRIENDLY_FIRE_ARMED = new TimedFlag<>();
	private static final TimedFlag<UUID> SNOWBALLED = new TimedFlag<>();
	private static final TimedFlag<UUID> HAIRS_BREADTH_ARMED = new TimedFlag<>();
	static final TimedFlag<UUID> TRADE_BETRAYAL_ARMED = new TimedFlag<>();
	static final TimedFlag<UUID> ANVIL_ARMED = new TimedFlag<>();

	private static final Map<UUID, Set<UUID>> WARDENS_THAT_HIT_PLAYER = new HashMap<>();
	private static final Map<UUID, UUID> SNOWBALL_THROWER = new HashMap<>();
	private static final Map<UUID, Boolean> WAS_FALL_FLYING = new HashMap<>();
	private static final TimedFlag<UUID> ELYTRA_JUST_DEPLOYED = new TimedFlag<>();
	private static final long ELYTRA_DENIAL_WINDOW_TICKS = 40;

	private static final List<BoltWatch> BOLT_WATCHES = new ArrayList<>();
	private static final long BOLT_WATCH_TICKS = 20;

	private static final RollingEventLog<UUID, Object> KILL_WEAPON_LOG = new RollingEventLog<>();
	private static final RollingEventLog<UUID, UUID> BEE_STING_LOG = new RollingEventLog<>();

	private CombatDeathAchievements() {
	}

	public static void register() {
		PlatformEvents.onLivingDeath((entity, damageSource) -> Guard.run(DEATH_SITE, () ->
			onDeath(entity, damageSource)));
		PlatformEvents.onLivingAfterDamage((entity, source) -> Guard.run(DAMAGE_SITE, () ->
			onDamage(entity, source)));
		PlatformEvents.onLivingAllowDamage((entity, source) -> Guard.run(ALLOW_DAMAGE_SITE, () ->
			checkHairsBreadthDuel(entity, source)));

		PlatformEvents.onEntityLoad((entity, world) -> Guard.run(LIGHTNING_LOAD_SITE, () -> {
			if (entity instanceof LightningBolt) {
				watchBolt((LightningBolt) entity, world);
			}
		}));
		PlatformEvents.onServerTick(server -> Guard.run(LIGHTNING_POLL_SITE, () ->
			pollBoltWatches(server.getTickCount())));

		PlatformEvents.onServerTick(server -> Guard.run(ELYTRA_POLL_SITE, () -> {
			long currentTick = server.getTickCount();
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				boolean flyingNow = player.isFallFlying();
				boolean flyingBefore = WAS_FALL_FLYING.getOrDefault(player.getUUID(), Boolean.FALSE);
				if (flyingNow && !flyingBefore) {
					ELYTRA_JUST_DEPLOYED.mark(player.getUUID(), currentTick, ELYTRA_DENIAL_WINDOW_TICKS);
				}
				WAS_FALL_FLYING.put(player.getUUID(), flyingNow);
			}
			if (currentTick % HOUSEKEEPING_INTERVAL_TICKS == 0) {
				pruneExpired(currentTick);
			}
		}));

		PlatformEvents.onPlayerDisconnect(player -> Guard.run(DISCONNECT_SITE, () -> {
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

	private static void pruneExpired(long currentTick) {
		FRIENDLY_FIRE_ARMED.pruneExpired(currentTick);
		SNOWBALLED.pruneExpired(currentTick);
		HAIRS_BREADTH_ARMED.pruneExpired(currentTick);
		TRADE_BETRAYAL_ARMED.pruneExpired(currentTick);
		ANVIL_ARMED.pruneExpired(currentTick);
		ELYTRA_JUST_DEPLOYED.pruneExpired(currentTick);
		SNOWBALL_THROWER.keySet().removeIf(victimId -> !SNOWBALLED.isActive(victimId, currentTick));
		KILL_WEAPON_LOG.pruneExpired(currentTick, TRIPLE_KILL_WINDOW_TICKS);
		BEE_STING_LOG.pruneExpired(currentTick, BEE_GAUNTLET_WINDOW_TICKS);
	}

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
		if (!(entity instanceof ServerPlayer) || !(source.getEntity() instanceof ServerPlayer)) {
			return;
		}
		ServerPlayer victim = (ServerPlayer) entity;
		ServerPlayer attacker = (ServerPlayer) source.getEntity();
		if (attacker == victim) {
			return;
		}
		if (!(Compat.level(victim) instanceof ServerLevel)) {
			return;
		}
		ServerLevel level = (ServerLevel) Compat.level(victim);
		if (victim.getHealth() <= HALF_HEART && attacker.getHealth() <= HALF_HEART) {
			HAIRS_BREADTH_ARMED.mark(victim.getUUID(), level.getServer().getTickCount(), HAIRS_BREADTH_WINDOW_TICKS);
		}
	}

	private static boolean isGhostBoss(Object entity) {
		//? if >=1.19.2 {
		return entity instanceof Warden;
		//? } else {
		/*return entity instanceof ElderGuardian;
		*///? }
	}

	private static void onDamage(LivingEntity victim, DamageSource source) {
		if (!(Compat.level(victim) instanceof ServerLevel)) {
			return;
		}
		ServerLevel level = (ServerLevel) Compat.level(victim);
		long currentTick = level.getServer().getTickCount();

		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof IronGolem && source.getEntity() instanceof ServerPlayer) {
				FRIENDLY_FIRE_ARMED.mark(new GolemHit(victim.getUUID(), source.getEntity().getUUID()), currentTick, FRIENDLY_FIRE_WINDOW_TICKS);
			}
		});

		Guard.run(DAMAGE_SITE, () -> {
			if (Compat.isThrown(source) && source.getEntity() instanceof ServerPlayer && victim instanceof Mob) {
				SNOWBALLED.mark(victim.getUUID(), currentTick, SNOWBALL_ASSASSIN_WINDOW_TICKS);
				SNOWBALL_THROWER.put(victim.getUUID(), source.getEntity().getUUID());
			}
		});

		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof ServerPlayer && isGhostBoss(source.getEntity())) {
				WARDENS_THAT_HIT_PLAYER.computeIfAbsent(victim.getUUID(), id -> new HashSet<UUID>()).add(source.getEntity().getUUID());
			}
		});

		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof ServerPlayer && Compat.isInWall(source)) {
				ServerPlayer player = (ServerPlayer) victim;
				if (player.getHealth() > 0f && player.getHealth() < 4f) {
					UnlockDispatcher.unlock(player, AchievementDefinitions.BURIED_ALIVE_ESCAPE);
				}
			}
		});

		Guard.run(DAMAGE_SITE, () -> {
			if (victim instanceof ServerPlayer && Compat.isSting(source) && source.getEntity() instanceof Bee) {
				ServerPlayer stungPlayer = (ServerPlayer) victim;
				int distinctBees = BEE_STING_LOG.recordAndCountDistinct(
					stungPlayer.getUUID(), source.getEntity().getUUID(), currentTick, BEE_GAUNTLET_WINDOW_TICKS);
				if (distinctBees >= BEE_GAUNTLET_DISTINCT_BEES && stungPlayer.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
					UnlockDispatcher.unlock(stungPlayer, AchievementDefinitions.BEE_GAUNTLET);
				}
			}
		});
	}

	private static void watchBolt(LightningBolt bolt, ServerLevel level) {
		AABB reach = new AABB(bolt.getX() - 4, bolt.getY() - 4, bolt.getZ() - 4, bolt.getX() + 4, bolt.getY() + 10, bolt.getZ() + 4);
		List<MooshroomSnapshot> mooshrooms = new ArrayList<>();
		for (MushroomCow cow : level.getEntitiesOfClass(MushroomCow.class, reach)) {
			mooshrooms.add(new MooshroomSnapshot(cow, Compat.mooshroomVariant(cow)));
		}
		if (!mooshrooms.isEmpty()) {
			BOLT_WATCHES.add(new BoltWatch(level, level.getServer().getTickCount() + BOLT_WATCH_TICKS, mooshrooms));
		}
	}

	private static void pollBoltWatches(long currentTick) {
		if (BOLT_WATCHES.isEmpty()) {
			return;
		}
		Iterator<BoltWatch> watches = BOLT_WATCHES.iterator();
		while (watches.hasNext()) {
			BoltWatch watch = watches.next();
			Iterator<MooshroomSnapshot> snapshots = watch.mooshrooms.iterator();
			while (snapshots.hasNext()) {
				MooshroomSnapshot snapshot = snapshots.next();
				MushroomCow cow = snapshot.cow;
				if (Compat.isRemoved(cow)) {
					snapshots.remove();
				} else if (Compat.mooshroomVariant(cow) != snapshot.variant) {
					snapshots.remove();
					onMooshroomStruck(watch.level, cow);
				}
			}
			if (watch.mooshrooms.isEmpty() || currentTick >= watch.expiresAtTick) {
				watches.remove();
			}
		}
	}

	private static void onMooshroomStruck(ServerLevel level, MushroomCow cow) {
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			if (Compat.level(player) == level && player.distanceToSqr(cow) <= 64.0) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.MOOSHROOM_LIGHTNING);
			}
		}
	}

	private static void onDeath(LivingEntity victim, DamageSource damageSource) {
		if (!(Compat.level(victim) instanceof ServerLevel)) {
			return;
		}
		ServerLevel level = (ServerLevel) Compat.level(victim);
		ServerPlayer creditedPlayer = damageSource.getEntity() instanceof ServerPlayer ? (ServerPlayer) damageSource.getEntity() : null;
		ServerPlayer player = creditedPlayer != victim ? creditedPlayer : null;
		long currentTick = level.getServer().getTickCount();

		if (player != null) {
			Guard.run(DEATH_SITE, () -> recordKillForTripleKill(player, damageSource, currentTick));
		}

		if (victim instanceof Creeper) {
			Guard.run(DEATH_SITE, () -> handlePyromancersHandshake((Creeper) victim, damageSource, level, currentTick));
		}
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && SocialAchievements.LAST_WORDS_ARMED.isActive(victim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock((ServerPlayer) victim, AchievementDefinitions.LAST_WORDS);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && InteractionAchievements.INSURANCE_ARMED.isActive(victim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock((ServerPlayer) victim, AchievementDefinitions.INSURANCE_SPEEDRUN);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (Compat.isFall(damageSource) && SNOWBALLED.isActive(victim.getUUID(), currentTick)) {
				UUID throwerId = SNOWBALL_THROWER.get(victim.getUUID());
				ServerPlayer thrower = throwerId != null ? level.getServer().getPlayerList().getPlayer(throwerId) : null;
				if (thrower != null) {
					UnlockDispatcher.unlock(thrower, AchievementDefinitions.SNOWBALL_ASSASSIN);
				}
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && Compat.isFall(damageSource)
				&& ELYTRA_JUST_DEPLOYED.isActive(victim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock((ServerPlayer) victim, AchievementDefinitions.ELYTRA_DENIAL);
			}
		});
		Guard.run(DEATH_SITE, () -> handleLightningFarmer(victim, damageSource, level));
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && Compat.isFallingAnvil(damageSource)
				&& ANVIL_ARMED.isActive(victim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock((ServerPlayer) victim, AchievementDefinitions.ANVIL_OF_REGRET);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && damageSource.getEntity() instanceof IronGolem
				&& FRIENDLY_FIRE_ARMED.isActive(new GolemHit(damageSource.getEntity().getUUID(), victim.getUUID()), currentTick)) {
				UnlockDispatcher.unlock((ServerPlayer) victim, AchievementDefinitions.FRIENDLY_FIRE_APOLOGY);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && Compat.isExplosion(damageSource)
				&& InteractionAchievements.OWN_TNT_ARMED.isActive(victim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock((ServerPlayer) victim, AchievementDefinitions.OWN_TNT_DEATH);
			}
		});
		if (player == null) {
			Guard.run(DEATH_SITE, () -> forgetWardensIfDead(creditedPlayer));
			return;
		}
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof Zombie && ((Zombie) victim).isBaby() && victim.getVehicle() instanceof Chicken
				&& player.getVehicle() instanceof Horse) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.CAVALRY_DUEL);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (Compat.isArrow(damageSource) && player.hasEffect(MobEffects.BLINDNESS)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.BLIND_MARKSMAN);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (!Compat.isOnGround(player) && player.fallDistance >= FALLING_STAR_MIN_FALL_DISTANCE) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.FALLING_STAR);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof Villager && TRADE_BETRAYAL_ARMED.isActive(victim.getUUID(), currentTick)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.TRADE_BETRAYAL);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (isGhostBoss(victim)) {
				Set<UUID> hitBy = WARDENS_THAT_HIT_PLAYER.get(player.getUUID());
				if (hitBy == null || !hitBy.contains(victim.getUUID())) {
					UnlockDispatcher.unlock(player, AchievementDefinitions.WARDEN_GHOST);
				}
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof EnderDragon && player.getHealth() <= 1f && !Compat.hasItem(player, Items.TOTEM_OF_UNDYING)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.DRAGON_NO_TOTEM);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof WitherBoss && isBareOfArmor(player)) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.NAKED_KING);
			}
		});
		Guard.run(DEATH_SITE, () -> {
			if (victim instanceof ServerPlayer && HAIRS_BREADTH_ARMED.isActive(victim.getUUID(), currentTick)) {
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
		if (!(damageSource.getEntity() instanceof ServerPlayer)) {
			return;
		}
		ServerPlayer player = (ServerPlayer) damageSource.getEntity();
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

	private static void handleLightningFarmer(LivingEntity victim, DamageSource damageSource, ServerLevel level) {
		if (!Compat.isLightning(damageSource) || !level.isThundering()) {
			return;
		}
		for (ServerPlayer candidate : level.getServer().getPlayerList().getPlayers()) {
			if (candidate == victim) {
				continue;
			}
			if (Compat.level(candidate) != level || candidate.distanceToSqr(victim) > LIGHTNING_FARMER_RANGE_SQ) {
				continue;
			}
			if (!Compat.hasChannelingTrident(candidate)) {
				continue;
			}
			if (!Compat.isBlockOf(level.getBlockState(candidate.blockPosition().below()), Blocks.GOLD_BLOCK)) {
				continue;
			}
			UnlockDispatcher.unlock(candidate, AchievementDefinitions.LIGHTNING_FARMER);
			return;
		}
	}

	private static void recordKillForTripleKill(ServerPlayer player, DamageSource damageSource, long currentTick) {
		Object category = Compat.killWeaponCategory(damageSource);
		if (category == null) {
			return;
		}
		int distinct = KILL_WEAPON_LOG.recordAndCountDistinct(player.getUUID(), category, currentTick, TRIPLE_KILL_WINDOW_TICKS);
		if (distinct >= TRIPLE_KILL_DISTINCT_WEAPONS) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.TRIPLE_KILL);
		}
	}

	private static boolean isBareOfArmor(ServerPlayer player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
			&& player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
			&& player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
			&& player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
	}
}
