package dev.semisaint.unusualachievements.forge116;

import dev.semisaint.unusualachievements.core.*;
import dev.semisaint.unusualachievements.storage.AchievementDataManager;
import dev.semisaint.unusualachievements.storage.AchievementStorage;
import dev.semisaint.unusualachievements.storage.PlayerAchievementData;
import dev.semisaint.unusualachievements.util.Guard;
import dev.semisaint.unusualachievements.util.ModLog;
import net.minecraft.block.*;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.effect.LightningBoltEntity;
import net.minecraft.entity.item.minecart.AbstractMinecartEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.monster.piglin.PiglinEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.passive.horse.HorseEntity;
import net.minecraft.entity.passive.horse.TraderLlamaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.MerchantContainer;
import net.minecraft.item.*;
import net.minecraft.item.MerchantOffer;
import net.minecraft.potion.Effects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.Stats;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.raid.Raid;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.FolderName;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@Mod("unusualachievements")
public class UnusualAchievementsForge116 {
	public static final String MOD_ID = "unusualachievements";

	private static final Guard.Site SITE = new Guard.Site("forge116 listener");
	private static volatile AchievementDataManager dataManager;
	private static volatile Map<AchievementId, Integer> rarityCounts = new HashMap<>();
	private static volatile int totalPlayers;

	private static final Map<UUID, Integer> ownCardOpenCounts = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> lastCardRequestTick = new ConcurrentHashMap<>();

	private static final SustainedStateTracker<UUID> LAVA_TRACKER = new SustainedStateTracker<>();
	private static final SustainedStateTracker<UUID> STARING_TRACKER = new SustainedStateTracker<>();
	private static final SustainedStateTracker<UUID> MINECART_TRACKER = new SustainedStateTracker<>();
	private static final SustainedStateTracker<UUID> TRUCE_TRACKER = new SustainedStateTracker<>();
	private static final SustainedStateTracker<UUID> STATUE_TRACKER = new SustainedStateTracker<>();

	private static final TimedFlag<String> FRIENDLY_FIRE = new TimedFlag<>();
	private static final TimedFlag<UUID> SNOWBALLED = new TimedFlag<>();
	private static final Map<UUID, UUID> SNOWBALL_THROWER = new HashMap<>();
	private static final TimedFlag<UUID> HAIRS_BREADTH = new TimedFlag<>();
	private static final TimedFlag<UUID> TRADE_BETRAYAL = new TimedFlag<>();
	private static final TimedFlag<UUID> ANVIL_ARMED = new TimedFlag<>();
	private static final TimedFlag<UUID> OWN_TNT = new TimedFlag<>();
	private static final TimedFlag<UUID> INSURANCE = new TimedFlag<>();
	private static final TimedFlag<UUID> LAST_WORDS = new TimedFlag<>();
	private static final TimedFlag<UUID> ELYTRA_DEPLOYED = new TimedFlag<>();
	private static final TimedFlag<UUID> TRADE_PARTNER_TTL = new TimedFlag<>();
	private static final Map<UUID, UUID> TRADE_PARTNER = new HashMap<>();
	private static final Map<UUID, Object[]> TRADE_WATCH = new HashMap<>();
	private static final Map<UUID, Long> BEDTIME_BOMB = new HashMap<>();
	private static final Map<UUID, Boolean> WAS_FLYING = new HashMap<>();
	private static final Map<UUID, Set<UUID>> GUARDIANS_HIT = new HashMap<>();
	private static final Map<UUID, BlockPos> SLEEPING_POS = new HashMap<>();
	private static final Map<UUID, long[]> SLEEP_SESSION = new HashMap<>();
	private static final Map<UUID, Object[]> GROUNDHOG = new HashMap<>();
	private static final Map<UUID, Object[]> RAID_WATCH = new HashMap<>();
	private static final Map<UUID, Object[]> LAST_POSE = new HashMap<>();
	private static final RollingEventLog<UUID, Object> KILL_WEAPONS = new RollingEventLog<>();
	private static final RollingEventLog<UUID, UUID> BEE_STINGS = new RollingEventLog<>();
	private static final RollingEventLog<UUID, Block> SHULKERS = new RollingEventLog<>();
	private static final List<Object[]> BOLT_WATCHES = new ArrayList<>();

	private static final String[] FAREWELL = {"\u043f\u0440\u043e\u0449\u0430\u0439\u0442\u0435", "farewell", "goodbye"};

	private enum RarityBasis116 {
		MOB_KILLS(Stats.MOB_KILLS, "mob_kills", 1, true),
		PLAYER_KILLS(Stats.PLAYER_KILLS, "player_kills", 1, true),
		DEATHS(Stats.DEATHS, "deaths", 1, true),
		PLAY_TIME(Stats.PLAY_ONE_MINUTE, "play_time", 72000, false),
		CAKE(Stats.EAT_CAKE_SLICE, "cake", 1, true),
		ENCHANTS(Stats.ENCHANT_ITEM, "enchants", 1, true),
		BELL_RINGS(Stats.BELL_RING, "bell_rings", 1, true),
		NOTES(Stats.PLAY_NOTEBLOCK, "notes", 1, true),
		SHULKERS(Stats.OPEN_SHULKER_BOX, "shulkers", 1, true),
		TRADES(Stats.TRADED_WITH_VILLAGER, "trades", 1, true),
		VILLAGER_TALKS(Stats.TALKED_TO_VILLAGER, "villager_talks", 1, true),
		NIGHTS(Stats.SLEEP_IN_BED, "nights", 1, true),
		RAIDS_WON(Stats.RAID_WIN, "raids_won", 1, true),
		MINECART_METRES(Stats.MINECART_ONE_CM, "minecart_metres", 100, false);

		final ResourceLocation stat;
		final String key;
		final int divisor;
		final boolean percentable;
		RarityBasis116(ResourceLocation s, String k, int d, boolean p) { stat = s; key = k; divisor = d; percentable = p; }
		long valueFor(ServerPlayerEntity p) { return (long) p.getStats().getValue(Stats.CUSTOM.get(stat)) / divisor; }
	}

	private static final Map<AchievementId, RarityBasis116> RARITY_MAP = new HashMap<>();
	private static void mapR(RarityBasis116 b, String... ps) { for (String p : ps) RARITY_MAP.put(new AchievementId(p), b); }
	static {
		mapR(RarityBasis116.MOB_KILLS, "pyromancers_handshake", "falling_star", "blind_marksman", "cavalry_duel",
			"triple_kill", "snowball_assassin", "warden_ghost", "dragon_no_totem", "naked_king",
			"lightning_farmer", "staring_contest", "mooshroom_lightning");
		mapR(RarityBasis116.PLAYER_KILLS, "hairs_breadth_duel");
		mapR(RarityBasis116.DEATHS, "anvil_of_regret", "friendly_fire_apology", "own_tnt_death", "insurance_speedrun",
			"last_words", "elytra_denial");
		mapR(RarityBasis116.CAKE, "cake_addict");
		mapR(RarityBasis116.ENCHANTS, "paperwork_demon");
		mapR(RarityBasis116.BELL_RINGS, "bell_ringer");
		mapR(RarityBasis116.NOTES, "noise_complaint");
		mapR(RarityBasis116.SHULKERS, "shulker_collector");
		mapR(RarityBasis116.TRADES, "noon_deal", "trade_betrayal");
		mapR(RarityBasis116.VILLAGER_TALKS, "wrong_target");
		mapR(RarityBasis116.NIGHTS, "honest_sleep", "groundhog_day", "wrong_time", "slept_through_the_raid", "bedtime_bomb");
		mapR(RarityBasis116.RAIDS_WON, "raid_diplomat");
		mapR(RarityBasis116.MINECART_METRES, "minecart_kidnapping");
		mapR(RarityBasis116.PLAY_TIME, "no_reason", "bad_food_critic", "just_because", "truce", "fourth_wall",
			"nothing_to_see", "single_question", "polite_to_monsters", "wrong_animal", "rain_fire",
			"goth_phase", "statue", "world_bottom", "buried_alive_escape", "bee_gauntlet", "last_ingot_gamble");
	}

	public UnusualAchievementsForge116() {
		AchievementDefinitions116.registerAll();
		CardTheme.verifyPairings();
		Network116.register();
		wireEvents();
		if (FMLEnvironment.dist == Dist.CLIENT) {
			Client116.init();
		}
		ModLog.info("Unusual Achievements initialized (Forge 1.16.5)");
	}

	private static void wireEvents() {
		MinecraftForge.EVENT_BUS.addListener((FMLServerStartedEvent e) -> Guard.run(SITE, () -> {
			Path dir = e.getServer().getWorldPath(FolderName.ROOT).resolve(MOD_ID);
			dataManager = new AchievementDataManager(dir);
			rarityCounts = new HashMap<>();
			totalPlayers = 0;
			if (Files.isDirectory(dir)) {
				try (Stream<Path> files = Files.list(dir)) {
					files.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(f -> {
						PlayerAchievementData d = AchievementStorage.load(f);
						totalPlayers++;
						for (PlayerAchievementData.UnlockedEntry u : d.unlocked) {
							rarityCounts.merge(new AchievementId(u.id), 1, Integer::sum);
						}
					});
				} catch (IOException ignored) {}
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((FMLServerStoppingEvent e) -> Guard.run(SITE, () -> {
			if (dataManager != null) dataManager.flushAllDirty();
		}));
		MinecraftForge.EVENT_BUS.addListener((FMLServerStoppedEvent e) -> {
			dataManager = null;
			rarityCounts = new HashMap<>();
			totalPlayers = 0;
			resetAll();
		});
		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> Guard.run(SITE, () -> {
			if (dataManager == null || !(e.getPlayer() instanceof ServerPlayerEntity)) return;
			UUID id = e.getPlayer().getUUID();
			boolean isNew = !dataManager.isKnownPlayer(id);
			dataManager.loadOrCreate(id);
			if (isNew) {
				dataManager.markDirty(id);
				dataManager.flushOne(id);
				totalPlayers++;
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Guard.run(SITE, () -> {
			if (!(e.getPlayer() instanceof ServerPlayerEntity)) return;
			UUID id = e.getPlayer().getUUID();
			if (dataManager != null) dataManager.unload(id);
			ownCardOpenCounts.remove(id); lastCardRequestTick.remove(id);
			LAVA_TRACKER.clear(id); STARING_TRACKER.clear(id); MINECART_TRACKER.clear(id);
			TRUCE_TRACKER.clear(id); STATUE_TRACKER.clear(id);
			WAS_FLYING.remove(id); GUARDIANS_HIT.remove(id); SLEEPING_POS.remove(id);
			SLEEP_SESSION.remove(id); RAID_WATCH.remove(id); LAST_POSE.remove(id);
			TRADE_PARTNER.remove(id); TRADE_WATCH.remove(id); BEDTIME_BOMB.remove(id);
			ELYTRA_DEPLOYED.clear(id); HAIRS_BREADTH.clear(id); OWN_TNT.clear(id);
			INSURANCE.clear(id); TRADE_PARTNER_TTL.clear(id);
			KILL_WEAPONS.clear(id); BEE_STINGS.clear(id); SHULKERS.clear(id);
		}));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
			if (e.phase != TickEvent.Phase.END) return;
			MinecraftServer srv = ServerLifecycleHooks.getCurrentServer();
			if (srv == null) return;
			Guard.run(SITE, () -> onServerTick(srv));
		});
		MinecraftForge.EVENT_BUS.addListener((BlockEvent.BreakEvent e) -> Guard.run(SITE, () -> {
			if (!(e.getWorld() instanceof ServerWorld) || !(e.getPlayer() instanceof ServerPlayerEntity)) return;
			ServerWorld lvl = (ServerWorld) e.getWorld();
			ServerPlayerEntity sp = (ServerPlayerEntity) e.getPlayer();
			if (lvl.dimension() == World.OVERWORLD && e.getPos().getY() <= 4
				&& lvl.getServer().getPlayerList().getPlayers().size() == 1) {
				unlock(sp, AchievementDefinitions116.WORLD_BOTTOM);
			}
			if (lvl.getBlockState(e.getPos().above()).getBlock() instanceof AnvilBlock) {
				ANVIL_ARMED.mark(sp.getUUID(), lvl.getServer().getTickCount(), 100);
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> Guard.run(SITE, () -> {
			if (e.getWorld().isClientSide || !(e.getWorld() instanceof ServerWorld) || !(e.getPlayer() instanceof ServerPlayerEntity)) return;
			onUseBlock((ServerPlayerEntity) e.getPlayer(), (ServerWorld) e.getWorld(), e.getHand(), e.getPos());
		}));
		MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> Guard.run(SITE, () -> {
			if (e.getWorld().isClientSide || !(e.getWorld() instanceof ServerWorld) || !(e.getPlayer() instanceof ServerPlayerEntity)) return;
			onUseEntity((ServerPlayerEntity) e.getPlayer(), (ServerWorld) e.getWorld(), e.getHand(), e.getTarget());
		}));
		MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> Guard.run(SITE, () -> {
			if (e.getWorld().isClientSide || !(e.getPlayer() instanceof ServerPlayerEntity)) return;
			ServerPlayerEntity sp = (ServerPlayerEntity) e.getPlayer();
			ItemStack held = sp.getItemInHand(e.getHand());
			if (sp.isSpectator() || sp.getCooldowns().isOnCooldown(held.getItem())) return;
			if (held.getItem() == Items.CHORUS_FRUIT && sp.getFoodData().getFoodLevel() >= 20) unlock(sp, AchievementDefinitions116.NO_REASON);
			if (held.getItem() == Items.POISONOUS_POTATO) unlock(sp, AchievementDefinitions116.BAD_FOOD_CRITIC);
			if (held.getItem() == Items.GOLDEN_APPLE && sp.getHealth() >= sp.getMaxHealth()
				&& sp.level instanceof ServerWorld
				&& ((ServerWorld) sp.level).getEntitiesOfClass(MonsterEntity.class, sp.getBoundingBox().inflate(8.0)).isEmpty()) {
				unlock(sp, AchievementDefinitions116.JUST_BECAUSE);
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((LivingEquipmentChangeEvent e) -> Guard.run(SITE, () -> {
			if (!(e.getEntityLiving() instanceof ServerPlayerEntity) || e.getSlot().getType() != EquipmentSlotType.Group.ARMOR) return;
			ServerPlayerEntity sp = (ServerPlayerEntity) e.getEntityLiving();
			if (isBlackLeather(sp.getItemBySlot(EquipmentSlotType.HEAD), Items.LEATHER_HELMET)
				&& isBlackLeather(sp.getItemBySlot(EquipmentSlotType.CHEST), Items.LEATHER_CHESTPLATE)
				&& isBlackLeather(sp.getItemBySlot(EquipmentSlotType.LEGS), Items.LEATHER_LEGGINGS)
				&& isBlackLeather(sp.getItemBySlot(EquipmentSlotType.FEET), Items.LEATHER_BOOTS)) {
				unlock(sp, AchievementDefinitions116.GOTH_PHASE);
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((ServerChatEvent e) -> Guard.run(SITE, () -> {
			ServerPlayerEntity sp = e.getPlayer();
			if (sp == null || !(sp.level instanceof ServerWorld)) return;
			String t = e.getMessage().trim();
			if ("?".equals(t)) unlock(sp, AchievementDefinitions116.SINGLE_QUESTION);
			String low = t.toLowerCase(Locale.ROOT);
			for (String s : FAREWELL) {
				if (low.endsWith(s)) {
					LAST_WORDS.mark(sp.getUUID(), ((ServerWorld) sp.level).getServer().getTickCount(), 600);
					break;
				}
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((EntityJoinWorldEvent e) -> Guard.run(SITE, () -> {
			if (e.getEntity() instanceof LightningBoltEntity && e.getWorld() instanceof ServerWorld) {
				ServerWorld lvl = (ServerWorld) e.getWorld();
				Entity b = e.getEntity();
				AxisAlignedBB box = new AxisAlignedBB(b.getX() - 4, b.getY() - 4, b.getZ() - 4, b.getX() + 4, b.getY() + 10, b.getZ() + 4);
				List<Object[]> snaps = new ArrayList<>();
				for (MooshroomEntity c : lvl.getEntitiesOfClass(MooshroomEntity.class, box)) {
					snaps.add(new Object[]{c, c.getMushroomType()});
				}
				if (!snaps.isEmpty()) BOLT_WATCHES.add(new Object[]{lvl, Long.valueOf(lvl.getServer().getTickCount() + 20), snaps});
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((LivingHurtEvent e) -> Guard.run(SITE, () -> {
			if (e.getEntityLiving() instanceof ServerPlayerEntity && e.getSource().getEntity() instanceof ServerPlayerEntity) {
				ServerPlayerEntity v = (ServerPlayerEntity) e.getEntityLiving();
				ServerPlayerEntity a = (ServerPlayerEntity) e.getSource().getEntity();
				if (v != a && v.getHealth() <= 1f && a.getHealth() <= 1f && v.level instanceof ServerWorld) {
					HAIRS_BREADTH.mark(v.getUUID(), ((ServerWorld) v.level).getServer().getTickCount(), 20);
				}
			}
		}));
		MinecraftForge.EVENT_BUS.addListener((LivingDamageEvent e) -> Guard.run(SITE, () -> {
			if (!e.getEntityLiving().isDeadOrDying()) onDamage(e.getEntityLiving(), e.getSource());
		}));
		MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent e) -> Guard.run(SITE, () ->
			onDeath(e.getEntityLiving(), e.getSource())));
	}

	private static void onServerTick(MinecraftServer srv) {
		long tick = srv.getTickCount();
		if (dataManager != null && tick % 6000 == 0) dataManager.flushAllDirty();

		// Bolt watches & elytra & sleep transitions every tick
		pollBolts(tick);
		for (ServerPlayerEntity p : srv.getPlayerList().getPlayers()) {
			UUID id = p.getUUID();
			boolean fly = p.isFallFlying();
			if (fly && !WAS_FLYING.getOrDefault(id, Boolean.FALSE)) ELYTRA_DEPLOYED.mark(id, tick, 40);
			WAS_FLYING.put(id, fly);

			boolean slp = p.isSleeping();
			BlockPos prev = SLEEPING_POS.get(id);
			if (slp && prev == null && p.level instanceof ServerWorld) {
				BlockPos bp = p.getSleepingPos().orElse(p.blockPosition());
				SLEEPING_POS.put(id, bp);
				SLEEP_SESSION.put(id, new long[]{tick, p.level.getDayTime()});
			} else if (!slp && prev != null && p.level instanceof ServerWorld) {
				SLEEPING_POS.remove(id);
				onStopSleep(p, (ServerWorld) p.level, prev, tick);
			}
		}

		if (tick % 10 == 0 && dataManager != null) {
			for (ServerPlayerEntity p : srv.getPlayerList().getPlayers()) {
				PlayerAchievementProgress prog = dataManager.get(p.getUUID());
				if (prog == null) continue;
				for (AchievementDefinition def : AchievementRegistry.statThresholdDefinitions()) {
					if (prog.isUnlocked(def.id())) continue;
					StatThresholdRule r = (StatThresholdRule) def.rule();
					ResourceLocation sid = AchievementDefinitions116.vanillaCustomStatId(r.vanillaCustomStatPath());
					if (sid != null && p.getStats().getValue(Stats.CUSTOM.get(sid)) >= r.threshold()) unlock(p, def.id());
				}
			}
		}

		if (tick % 20 == 0) {
			for (ServerPlayerEntity p : srv.getPlayerList().getPlayers()) {
				UUID id = p.getUUID();
				LAVA_TRACKER.setState(id, p.isInLava(), tick);
				pollTrade(p, tick);
				Long bomb = BEDTIME_BOMB.get(id);
				if (bomb != null && tick - bomb >= 60) {
					BEDTIME_BOMB.remove(id);
					if (p.isAlive()) unlock(p, AchievementDefinitions116.BEDTIME_BOMB);
				}
				pollRaidDiplomat(p);
				boolean bare = isBare(p);
				boolean stare = bare && p.level instanceof ServerWorld && !((ServerWorld) p.level).getEntitiesOfClass(
					EndermanEntity.class, p.getBoundingBox().inflate(6.0), em -> em.isCreepy() && p.equals(em.getTarget())).isEmpty();
				STARING_TRACKER.setState(id, stare, tick);
				if (stare && STARING_TRACKER.isSustainedFor(id, tick, 200)) unlock(p, AchievementDefinitions116.STARING_CONTEST);

				boolean cart = p.level instanceof ServerWorld && !((ServerWorld) p.level).getEntitiesOfClass(
					AbstractMinecartEntity.class, p.getBoundingBox().inflate(8.0),
					m -> !m.getPassengers().isEmpty() && m.getPassengers().get(0) instanceof VillagerEntity && m.getDeltaMovement().lengthSqr() > 0.0001).isEmpty();
				MINECART_TRACKER.setState(id, cart, tick);
				if (cart && MINECART_TRACKER.isSustainedFor(id, tick, 1200)) unlock(p, AchievementDefinitions116.MINECART_KIDNAPPING);

				boolean truce = p.level instanceof ServerWorld && !((ServerWorld) p.level).getEntitiesOfClass(
					CreeperEntity.class, p.getBoundingBox().inflate(3.0), c -> c.getSwellDir() <= 0).isEmpty();
				TRUCE_TRACKER.setState(id, truce, tick);
				if (truce && TRUCE_TRACKER.isSustainedFor(id, tick, 600)) unlock(p, AchievementDefinitions116.TRUCE);

				boolean statue = isMotionlessNight(p);
				STATUE_TRACKER.setState(id, statue, tick);
				if (statue && STATUE_TRACKER.isSustainedFor(id, tick, 1200)) unlock(p, AchievementDefinitions116.STATUE);
			}
		}
		if (tick % 600 == 0) {
			FRIENDLY_FIRE.pruneExpired(tick); SNOWBALLED.pruneExpired(tick); HAIRS_BREADTH.pruneExpired(tick);
			TRADE_BETRAYAL.pruneExpired(tick); ANVIL_ARMED.pruneExpired(tick); ELYTRA_DEPLOYED.pruneExpired(tick);
			SNOWBALL_THROWER.keySet().removeIf(k -> !SNOWBALLED.isActive(k, tick));
			KILL_WEAPONS.pruneExpired(tick, 200); BEE_STINGS.pruneExpired(tick, 100);
		}
	}

	private static void onStopSleep(ServerPlayerEntity p, ServerWorld lvl, BlockPos bedPos, long tick) {
		long[] ses = SLEEP_SESSION.remove(p.getUUID());
		if (ses == null) return;
		long dt = tick - ses[0];
		long dayDt = lvl.getDayTime() - ses[1];
		if (dt >= 3000 && Math.abs(dayDt - dt) <= 5) unlock(p, AchievementDefinitions116.HONEST_SLEEP);
		long dayNum = lvl.getDayTime() / 24000;
		Object[] prev = GROUNDHOG.get(p.getUUID());
		int streak = 1;
		if (prev != null && bedPos.equals(prev[0])) {
			long prevDay = (Long) prev[1];
			int ps = (Integer) prev[2];
			if (prevDay == dayNum) streak = ps;
			else if (prevDay + 1 == dayNum) streak = ps + 1;
		}
		GROUNDHOG.put(p.getUUID(), new Object[]{bedPos, Long.valueOf(dayNum), Integer.valueOf(streak)});
		if (streak >= 5) unlock(p, AchievementDefinitions116.GROUNDHOG_DAY);
		Raid raid = lvl.getRaidAt(bedPos);
		if (raid != null && raid.isActive()) unlock(p, AchievementDefinitions116.SLEPT_THROUGH_THE_RAID);
	}

	private static void pollRaidDiplomat(ServerPlayerEntity p) {
		if (!(p.level instanceof ServerWorld)) return;
		Raid raid = ((ServerWorld) p.level).getRaidAt(p.blockPosition());
		UUID id = p.getUUID();
		if (raid != null && raid.isActive()) {
			Object[] w = RAID_WATCH.get(id);
			if (w == null) RAID_WATCH.put(id, new Object[]{Float.valueOf(p.getHealth()), Boolean.FALSE});
			else RAID_WATCH.put(id, new Object[]{Float.valueOf(p.getHealth()), Boolean.valueOf(((Boolean) w[1]) || p.getHealth() < (Float) w[0])});
			return;
		}
		Object[] w = RAID_WATCH.remove(id);
		if (w != null && !((Boolean) w[1]) && raid != null && raid.isVictory()) unlock(p, AchievementDefinitions116.RAID_DIPLOMAT);
	}

	private static void pollTrade(ServerPlayerEntity p, long tick) {
		UUID id = p.getUUID();
		if (!(p.containerMenu instanceof MerchantContainer)) { TRADE_WATCH.remove(id); return; }
		MerchantContainer mc = (MerchantContainer) p.containerMenu;
		int uses = 0;
		for (MerchantOffer o : mc.getOffers()) uses += o.getUses();
		Object[] prev = TRADE_WATCH.get(id);
		if (prev == null || prev[0] != mc) { TRADE_WATCH.put(id, new Object[]{mc, Integer.valueOf(uses)}); return; }
		if (uses > (Integer) prev[1]) {
			if (p.level instanceof ServerWorld) {
				long tod = p.level.getDayTime() % 24000;
				if (Math.abs(tod - 6000) <= 5) unlock(p, AchievementDefinitions116.NOON_DEAL);
			}
			UUID vid = TRADE_PARTNER.get(id);
			if (vid != null && TRADE_PARTNER_TTL.isActive(id, tick)) TRADE_BETRAYAL.mark(vid, tick, 100);
		}
		TRADE_WATCH.put(id, new Object[]{mc, Integer.valueOf(uses)});
	}

	private static boolean isMotionlessNight(ServerPlayerEntity p) {
		if (!(p.level instanceof ServerWorld) || !isNight(p.level)) { LAST_POSE.remove(p.getUUID()); return false; }
		Object[] cur = new Object[]{p.position(), Float.valueOf(p.yRot), Float.valueOf(p.xRot)};
		Object[] prev = LAST_POSE.put(p.getUUID(), cur);
		if (prev == null) return false;
		return ((Vector3d) prev[0]).closerThan((Vector3d) cur[0], 0.01)
			&& Math.abs((Float) prev[1] - p.yRot) < 0.5f && Math.abs((Float) prev[2] - p.xRot) < 0.5f;
	}

	@SuppressWarnings("unchecked")
	private static void pollBolts(long tick) {
		Iterator<Object[]> it = BOLT_WATCHES.iterator();
		while (it.hasNext()) {
			Object[] w = it.next();
			ServerWorld lvl = (ServerWorld) w[0];
			long exp = (Long) w[1];
			List<Object[]> snaps = (List<Object[]>) w[2];
			Iterator<Object[]> si = snaps.iterator();
			while (si.hasNext()) {
				Object[] sn = si.next();
				MooshroomEntity cow = (MooshroomEntity) sn[0];
				if (cow.removed) si.remove();
				else if (cow.getMushroomType() != sn[1]) {
					si.remove();
					for (ServerPlayerEntity p : lvl.getServer().getPlayerList().getPlayers()) {
						if (p.level == lvl && p.distanceToSqr(cow) <= 64.0) unlock(p, AchievementDefinitions116.MOOSHROOM_LIGHTNING);
					}
				}
			}
			if (snaps.isEmpty() || tick >= exp) it.remove();
		}
	}

	private static void onUseBlock(ServerPlayerEntity p, ServerWorld lvl, Hand hand, BlockPos pos) {
		Block blk = lvl.getBlockState(pos).getBlock();
		ItemStack held = p.getItemInHand(hand);
		long tick = lvl.getServer().getTickCount();
		if (blk instanceof BedBlock) {
			if (lvl.dimension() != World.OVERWORLD) BEDTIME_BOMB.put(p.getUUID(), Long.valueOf(tick));
			else {
				INSURANCE.mark(p.getUUID(), tick, 200);
				if (!isNight(lvl)) unlock(p, AchievementDefinitions116.WRONG_TIME);
			}
		}
		if (blk instanceof NoteBlock && isNight(lvl)) unlock(p, AchievementDefinitions116.NOISE_COMPLAINT);
		if (blk instanceof CampfireBlock && held.getItem() == Items.FLINT_AND_STEEL && lvl.isRaining()) unlock(p, AchievementDefinitions116.RAIN_FIRE);
		if (blk instanceof TNTBlock && held.getItem() == Items.FLINT_AND_STEEL) OWN_TNT.mark(p.getUUID(), tick, 100);
		if (blk instanceof ShulkerBoxBlock) {
			if (SHULKERS.recordAndCountDistinct(p.getUUID(), blk, tick, 1200) >= 5) unlock(p, AchievementDefinitions116.SHULKER_COLLECTOR);
		}
	}

	private static void onUseEntity(ServerPlayerEntity p, ServerWorld lvl, Hand hand, Entity target) {
		ItemStack held = p.getItemInHand(hand);
		if (target instanceof PiglinEntity && held.getItem() == Items.GOLD_INGOT && countItem(p, Items.GOLD_INGOT) == 1)
			unlock(p, AchievementDefinitions116.LAST_INGOT_GAMBLE);
		if (target instanceof MonsterEntity && held.isEmpty()) unlock(p, AchievementDefinitions116.POLITE_TO_MONSTERS);
		if (target instanceof CowEntity && !(target instanceof MooshroomEntity) && held.getItem() == Items.SHEARS)
			unlock(p, AchievementDefinitions116.WRONG_ANIMAL);
		if (target instanceof TraderLlamaEntity) unlock(p, AchievementDefinitions116.WRONG_TARGET);
		if (target instanceof VillagerEntity && !((VillagerEntity) target).isBaby()) {
			TRADE_PARTNER.put(p.getUUID(), target.getUUID());
			TRADE_PARTNER_TTL.mark(p.getUUID(), lvl.getServer().getTickCount(), 600);
		}
	}

	private static void onDamage(LivingEntity victim, DamageSource src) {
		if (!(victim.level instanceof ServerWorld)) return;
		long tick = ((ServerWorld) victim.level).getServer().getTickCount();
		if (victim instanceof IronGolemEntity && src.getEntity() instanceof ServerPlayerEntity) {
			FRIENDLY_FIRE.mark(victim.getUUID() + ":" + src.getEntity().getUUID(), tick, 100);
		}
		if ("thrown".equals(src.getMsgId()) && src.getEntity() instanceof ServerPlayerEntity && victim instanceof MobEntity) {
			SNOWBALLED.mark(victim.getUUID(), tick, 60);
			SNOWBALL_THROWER.put(victim.getUUID(), src.getEntity().getUUID());
		}
		if (victim instanceof ServerPlayerEntity && src.getEntity() instanceof ElderGuardianEntity) {
			GUARDIANS_HIT.computeIfAbsent(victim.getUUID(), k -> new HashSet<UUID>()).add(src.getEntity().getUUID());
		}
		if (victim instanceof ServerPlayerEntity && "inWall".equals(src.getMsgId())) {
			ServerPlayerEntity p = (ServerPlayerEntity) victim;
			if (p.getHealth() > 0f && p.getHealth() < 4f) unlock(p, AchievementDefinitions116.BURIED_ALIVE_ESCAPE);
		}
		if (victim instanceof ServerPlayerEntity && "sting".equals(src.getMsgId()) && src.getEntity() instanceof BeeEntity) {
			ServerPlayerEntity p = (ServerPlayerEntity) victim;
			if (BEE_STINGS.recordAndCountDistinct(p.getUUID(), src.getEntity().getUUID(), tick, 100) >= 3
				&& p.getItemBySlot(EquipmentSlotType.HEAD).isEmpty()) {
				unlock(p, AchievementDefinitions116.BEE_GAUNTLET);
			}
		}
	}

	private static void onDeath(LivingEntity victim, DamageSource src) {
		if (!(victim.level instanceof ServerWorld)) return;
		ServerWorld lvl = (ServerWorld) victim.level;
		long tick = lvl.getServer().getTickCount();
		ServerPlayerEntity cred = src.getEntity() instanceof ServerPlayerEntity ? (ServerPlayerEntity) src.getEntity() : null;
		ServerPlayerEntity p = cred != victim ? cred : null;

		if (p != null) {
			Object cat = null;
			Entity direct = src.getDirectEntity();
			if (direct instanceof LivingEntity) {
				ItemStack h = ((LivingEntity) direct).getMainHandItem();
				cat = h.isEmpty() ? "hand" : h.getItem();
			} else if (direct != null) cat = direct.getType();
			if (cat != null && KILL_WEAPONS.recordAndCountDistinct(p.getUUID(), cat, tick, 200) >= 3)
				unlock(p, AchievementDefinitions116.TRIPLE_KILL);
		}
		if (victim instanceof CreeperEntity && p != null && p.getMainHandItem().isEmpty() && lvl.isThundering()
			&& LAVA_TRACKER.isSustainedFor(p.getUUID(), tick, 60)) {
			unlock(p, AchievementDefinitions116.PYROMANCERS_HANDSHAKE);
		}
		if (victim instanceof ServerPlayerEntity) {
			ServerPlayerEntity vp = (ServerPlayerEntity) victim;
			if (LAST_WORDS.isActive(vp.getUUID(), tick)) unlock(vp, AchievementDefinitions116.LAST_WORDS);
			if (INSURANCE.isActive(vp.getUUID(), tick)) unlock(vp, AchievementDefinitions116.INSURANCE_SPEEDRUN);
			if ("fall".equals(src.getMsgId()) && ELYTRA_DEPLOYED.isActive(vp.getUUID(), tick)) unlock(vp, AchievementDefinitions116.ELYTRA_DENIAL);
			if ("anvil".equals(src.getMsgId()) && ANVIL_ARMED.isActive(vp.getUUID(), tick)) unlock(vp, AchievementDefinitions116.ANVIL_OF_REGRET);
			if (src.getEntity() instanceof IronGolemEntity && FRIENDLY_FIRE.isActive(src.getEntity().getUUID() + ":" + vp.getUUID(), tick))
				unlock(vp, AchievementDefinitions116.FRIENDLY_FIRE_APOLOGY);
			if (src.isExplosion() && OWN_TNT.isActive(vp.getUUID(), tick)) unlock(vp, AchievementDefinitions116.OWN_TNT_DEATH);
		}
		if ("fall".equals(src.getMsgId()) && SNOWBALLED.isActive(victim.getUUID(), tick)) {
			UUID tid = SNOWBALL_THROWER.get(victim.getUUID());
			ServerPlayerEntity thr = tid != null ? lvl.getServer().getPlayerList().getPlayer(tid) : null;
			if (thr != null) unlock(thr, AchievementDefinitions116.SNOWBALL_ASSASSIN);
		}
		if ("lightningBolt".equals(src.getMsgId()) && lvl.isThundering()) {
			for (ServerPlayerEntity c : lvl.getServer().getPlayerList().getPlayers()) {
				if (c != victim && c.level == lvl && c.distanceToSqr(victim) <= 256.0
					&& c.getMainHandItem().getItem() == Items.TRIDENT
					&& EnchantmentHelper.getItemEnchantmentLevel(Enchantments.CHANNELING, c.getMainHandItem()) > 0
					&& lvl.getBlockState(c.blockPosition().below()).getBlock() == Blocks.GOLD_BLOCK) {
					unlock(c, AchievementDefinitions116.LIGHTNING_FARMER);
					break;
				}
			}
		}
		if (p == null) {
			if (cred != null && (cred.isDeadOrDying() || cred.getHealth() <= 0f)) GUARDIANS_HIT.remove(cred.getUUID());
			return;
		}
		if (victim instanceof ZombieEntity && ((ZombieEntity) victim).isBaby() && victim.getVehicle() instanceof ChickenEntity && p.getVehicle() instanceof HorseEntity)
			unlock(p, AchievementDefinitions116.CAVALRY_DUEL);
		if ("arrow".equals(src.getMsgId()) && p.hasEffect(Effects.BLINDNESS)) unlock(p, AchievementDefinitions116.BLIND_MARKSMAN);
		if (!p.isOnGround() && p.fallDistance >= 4.0f) unlock(p, AchievementDefinitions116.FALLING_STAR);
		if (victim instanceof VillagerEntity && TRADE_BETRAYAL.isActive(victim.getUUID(), tick)) unlock(p, AchievementDefinitions116.TRADE_BETRAYAL);
		if (victim instanceof ElderGuardianEntity) {
			Set<UUID> hitBy = GUARDIANS_HIT.get(p.getUUID());
			if (hitBy == null || !hitBy.contains(victim.getUUID())) unlock(p, AchievementDefinitions116.WARDEN_GHOST);
		}
		if (victim instanceof EnderDragonEntity && p.getHealth() <= 1f && countItem(p, Items.TOTEM_OF_UNDYING) == 0)
			unlock(p, AchievementDefinitions116.DRAGON_NO_TOTEM);
		if (victim instanceof WitherEntity && isBare(p)) unlock(p, AchievementDefinitions116.NAKED_KING);
		if (victim instanceof ServerPlayerEntity && HAIRS_BREADTH.isActive(victim.getUUID(), tick)) unlock(p, AchievementDefinitions116.HAIRS_BREADTH_DUEL);
		if (p.isDeadOrDying() || p.getHealth() <= 0f) GUARDIANS_HIT.remove(p.getUUID());
	}

	public static void unlock(ServerPlayerEntity player, AchievementId id) {
		if (dataManager == null) return;
		AchievementDefinition def = AchievementRegistry.get(id).orElse(null);
		if (def == null) return;
		PlayerAchievementProgress prog = dataManager.get(player.getUUID());
		if (prog == null || !prog.unlock(id, System.currentTimeMillis())) return;
		dataManager.markDirty(player.getUUID());
		rarityCounts.merge(id, 1, Integer::sum);
		LocalizedText text = def.textFor("en_us");
		Network116.sendToPlayer(player, new Network116.UnlockNotifyPkt(id.path(), text.name()));
	}

	public static void handleCardRequest(ServerPlayerEntity requester, UUID targetId) {
		if (dataManager == null) return;
		MinecraftServer srv = requester.getServer();
		if (srv == null) return;
		long now = srv.getTickCount();
		Long prev = lastCardRequestTick.put(requester.getUUID(), Long.valueOf(now));
		if (prev != null && now - prev < 10 && now >= prev) return;

		boolean self = targetId.equals(requester.getUUID());
		PlayerAchievementProgress prog = dataManager.get(targetId);
		Network116.CardResponsePkt resp;
		if (prog == null) {
			resp = new Network116.CardResponsePkt(targetId, "", Collections.<Network116.CardResponsePkt.UnlockedEntry>emptyList(), 0, true, CardTheme.NONE);
		} else {
			ServerPlayerEntity target = self ? requester : srv.getPlayerList().getPlayer(targetId);
			List<Network116.CardResponsePkt.UnlockedEntry> list = new ArrayList<>();
			for (Map.Entry<AchievementId, Long> e : prog.unlockedAtEpochMillis().entrySet()) {
				AchievementDefinition def = AchievementRegistry.get(e.getKey()).orElse(null);
				if (def == null) continue;
				LocalizedText txt = def.textFor("en_us");
				RarityBasis116 basis = target == null ? null : RARITY_MAP.get(e.getKey());
				long bv = basis == null ? 0L : basis.valueFor(target);
				boolean usable = basis != null && bv >= 2;
				list.add(new Network116.CardResponsePkt.UnlockedEntry(
					e.getKey().path(), txt.name(), txt.description(), txt.flavor(), e.getValue(),
					rarityCounts.getOrDefault(e.getKey(), 0),
					usable ? "rarity.unusualachievements." + basis.key : "",
					usable ? bv : 0L, usable && basis.percentable));
			}
			String nick = target != null ? target.getScoreboardName() : "";
			resp = new Network116.CardResponsePkt(targetId, nick, list, totalPlayers, false, prog.selectedThemeId());
		}
		if (self) {
			if (ownCardOpenCounts.merge(requester.getUUID(), 1, Integer::sum) >= 10) unlock(requester, AchievementDefinitions116.FOURTH_WALL);
		} else if (!resp.unknownPlayer && resp.unlocked.isEmpty()) {
			unlock(requester, AchievementDefinitions116.NOTHING_TO_SEE);
		}
		Network116.sendToPlayer(requester, resp);
	}

	public static void handleSelectTheme(ServerPlayerEntity player, String themeId) {
		if (dataManager == null) return;
		PlayerAchievementProgress prog = dataManager.get(player.getUUID());
		if (prog == null) return;
		boolean ok = CardTheme.NONE.equals(themeId) || CardTheme.byId(themeId).map(t -> prog.isUnlocked(t.requiredAchievement())).orElse(false);
		if (!ok) return;
		prog.selectTheme(themeId);
		dataManager.markDirty(player.getUUID());
	}

	private static boolean isBlackLeather(ItemStack s, Item expected) {
		if (s.isEmpty() || s.getItem() != expected) return false;
		if (s.getItem() instanceof IDyeableArmorItem) {
			IDyeableArmorItem d = (IDyeableArmorItem) s.getItem();
			return d.hasCustomColor(s) && d.getColor(s) == DyeColor.BLACK.getFireworkColor();
		}
		return false;
	}

	private static boolean isBare(ServerPlayerEntity p) {
		return p.getItemBySlot(EquipmentSlotType.HEAD).isEmpty()
			&& p.getItemBySlot(EquipmentSlotType.CHEST).isEmpty()
			&& p.getItemBySlot(EquipmentSlotType.LEGS).isEmpty()
			&& p.getItemBySlot(EquipmentSlotType.FEET).isEmpty();
	}

	private static int countItem(ServerPlayerEntity p, Item item) {
		int c = 0;
		for (int i = 0; i < p.inventory.getContainerSize(); i++) {
			ItemStack s = p.inventory.getItem(i);
			if (!s.isEmpty() && s.getItem() == item) c += s.getCount();
		}
		return c;
	}

	private static boolean isNight(World lvl) {
		long t = lvl.getDayTime() % 24000;
		return t >= 13000 && t < 23000;
	}

	private static void resetAll() {
		LAVA_TRACKER.clearAll(); STARING_TRACKER.clearAll(); MINECART_TRACKER.clearAll();
		TRUCE_TRACKER.clearAll(); STATUE_TRACKER.clearAll();
		FRIENDLY_FIRE.clearAll(); SNOWBALLED.clearAll(); HAIRS_BREADTH.clearAll();
		TRADE_BETRAYAL.clearAll(); ANVIL_ARMED.clearAll(); OWN_TNT.clearAll();
		INSURANCE.clearAll(); LAST_WORDS.clearAll(); ELYTRA_DEPLOYED.clearAll(); TRADE_PARTNER_TTL.clearAll();
		SNOWBALL_THROWER.clear(); TRADE_PARTNER.clear(); TRADE_WATCH.clear(); BEDTIME_BOMB.clear();
		WAS_FLYING.clear(); GUARDIANS_HIT.clear(); SLEEPING_POS.clear(); SLEEP_SESSION.clear();
		GROUNDHOG.clear(); RAID_WATCH.clear(); LAST_POSE.clear(); BOLT_WATCHES.clear();
		KILL_WEAPONS.clearAll(); BEE_STINGS.clearAll(); SHULKERS.clearAll();
		ownCardOpenCounts.clear(); lastCardRequestTick.clear();
	}
}
