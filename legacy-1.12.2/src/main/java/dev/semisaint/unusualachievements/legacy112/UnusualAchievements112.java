package dev.semisaint.unusualachievements.legacy112;

import dev.semisaint.unusualachievements.core.*;
import dev.semisaint.unusualachievements.storage.AchievementDataManager;
import dev.semisaint.unusualachievements.storage.AchievementStorage;
import dev.semisaint.unusualachievements.storage.PlayerAchievementData;
import dev.semisaint.unusualachievements.util.Guard;
import dev.semisaint.unusualachievements.util.ModLog;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@Mod(modid = UnusualAchievements112.MOD_ID, name = "Unusual Achievements", version = "1.1.0", acceptedMinecraftVersions = "[1.12.2]")
public class UnusualAchievements112 {
	public static final String MOD_ID = "unusualachievements";
	private static final Guard.Site SITE = new Guard.Site("legacy112 listener");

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
	private static final Map<UUID, int[]> TRADE_WATCH = new HashMap<>(); // [prevTrades, prevEmeralds]
	private static final Map<UUID, Long> BEDTIME_BOMB = new HashMap<>();
	private static final Map<UUID, Boolean> WAS_FLYING = new HashMap<>();
	private static final Map<UUID, Set<UUID>> GUARDIANS_HIT = new HashMap<>();
	private static final Map<UUID, long[]> SLEEP_SESSION = new HashMap<>();
	private static final Map<UUID, Object[]> GROUNDHOG = new HashMap<>();
	private static final Map<UUID, Object[]> LAST_POSE = new HashMap<>();
	private static final Map<UUID, Integer> BELL_RINGS = new HashMap<>();
	private static final Map<UUID, Long> LAST_DAMAGED_TICK = new HashMap<>();
	private static final RollingEventLog<UUID, UUID> ILLAGER_KILLS = new RollingEventLog<>();
	private static final RollingEventLog<UUID, Object> KILL_WEAPONS = new RollingEventLog<>();
	private static final RollingEventLog<UUID, UUID> CAVE_SPIDER_HITS = new RollingEventLog<>();
	private static final RollingEventLog<UUID, Block> SHULKERS = new RollingEventLog<>();

	private static final String[] FAREWELL = {"\u043f\u0440\u043e\u0449\u0430\u0439\u0442\u0435", "farewell", "goodbye"};

	private enum RarityBasis112 {
		MOB_KILLS(StatList.MOB_KILLS, "mob_kills", 1, true),
		PLAYER_KILLS(StatList.PLAYER_KILLS, "player_kills", 1, true),
		DEATHS(StatList.DEATHS, "deaths", 1, true),
		PLAY_TIME(StatList.PLAY_ONE_MINUTE, "play_time", 72000, false),
		CAKE(StatList.CAKE_SLICES_EATEN, "cake", 1, true),
		ENCHANTS(StatList.ITEM_ENCHANTED, "enchants", 1, true),
		NOTES(StatList.NOTEBLOCK_PLAYED, "notes", 1, true),
		SHULKERS(StatList.OPEN_SHULKER_BOX, "shulkers", 1, true),
		TRADES(StatList.TRADED_WITH_VILLAGER, "trades", 1, true),
		VILLAGER_TALKS(StatList.TALKED_TO_VILLAGER, "villager_talks", 1, true),
		NIGHTS(StatList.SLEEP_IN_BED, "nights", 1, true),
		MINECART_METRES(StatList.MINECART_ONE_CM, "minecart_metres", 100, false);

		final StatBase stat;
		final String key;
		final int divisor;
		final boolean percentable;
		RarityBasis112(StatBase s, String k, int d, boolean p) { stat = s; key = k; divisor = d; percentable = p; }
		long valueFor(EntityPlayerMP p) { return (long) p.getStatFile().readStat(stat) / divisor; }
	}

	private static final Map<AchievementId, RarityBasis112> RARITY_MAP = new HashMap<>();
	private static void mapR(RarityBasis112 b, String... ps) { for (String p : ps) RARITY_MAP.put(new AchievementId(p), b); }
	static {
		mapR(RarityBasis112.MOB_KILLS, "pyromancers_handshake", "falling_star", "blind_marksman", "cavalry_duel",
			"triple_kill", "snowball_assassin", "warden_ghost", "dragon_no_totem", "naked_king",
			"lightning_farmer", "staring_contest", "mooshroom_lightning", "raid_diplomat");
		mapR(RarityBasis112.PLAYER_KILLS, "hairs_breadth_duel");
		mapR(RarityBasis112.DEATHS, "anvil_of_regret", "friendly_fire_apology", "own_tnt_death", "insurance_speedrun",
			"last_words", "elytra_denial");
		mapR(RarityBasis112.CAKE, "cake_addict");
		mapR(RarityBasis112.ENCHANTS, "paperwork_demon");
		mapR(RarityBasis112.NOTES, "noise_complaint", "bell_ringer");
		mapR(RarityBasis112.SHULKERS, "shulker_collector");
		mapR(RarityBasis112.TRADES, "noon_deal", "trade_betrayal", "last_ingot_gamble");
		mapR(RarityBasis112.VILLAGER_TALKS, "wrong_target");
		mapR(RarityBasis112.NIGHTS, "honest_sleep", "groundhog_day", "wrong_time", "slept_through_the_raid", "bedtime_bomb");
		mapR(RarityBasis112.MINECART_METRES, "minecart_kidnapping");
		mapR(RarityBasis112.PLAY_TIME, "no_reason", "bad_food_critic", "just_because", "truce", "fourth_wall",
			"nothing_to_see", "single_question", "polite_to_monsters", "wrong_animal", "rain_fire",
			"goth_phase", "statue", "world_bottom", "buried_alive_escape", "bee_gauntlet");
	}

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event) {
		AchievementDefinitions112.registerAll();
		CardTheme.verifyPairings();
		Network112.register();
		MinecraftForge.EVENT_BUS.register(this);
		if (event.getSide() == Side.CLIENT) {
			Client112.init();
		}
		ModLog.info("Unusual Achievements initialized (Forge 1.12.2)");
	}

	@Mod.EventHandler
	public void onServerStarted(FMLServerStartedEvent event) {
		Guard.run(SITE, () -> {
			MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
			if (srv == null) return;
			WorldServer overworld = srv.getWorld(0);
			Path dir = overworld.getSaveHandler().getWorldDirectory().toPath().resolve(MOD_ID);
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
		});
	}

	@Mod.EventHandler
	public void onServerStopping(FMLServerStoppingEvent event) {
		Guard.run(SITE, () -> { if (dataManager != null) dataManager.flushAllDirty(); });
	}

	@Mod.EventHandler
	public void onServerStopped(FMLServerStoppedEvent event) {
		dataManager = null;
		rarityCounts = new HashMap<>();
		totalPlayers = 0;
		resetAll();
	}

	@SubscribeEvent
	public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
		Guard.run(SITE, () -> {
			if (dataManager == null || !(e.player instanceof EntityPlayerMP)) return;
			UUID id = e.player.getUniqueID();
			boolean isNew = !dataManager.isKnownPlayer(id);
			dataManager.loadOrCreate(id);
			if (isNew) {
				dataManager.markDirty(id);
				dataManager.flushOne(id);
				totalPlayers++;
			}
		});
	}

	@SubscribeEvent
	public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
		Guard.run(SITE, () -> {
			if (!(e.player instanceof EntityPlayerMP)) return;
			UUID id = e.player.getUniqueID();
			if (dataManager != null) dataManager.unload(id);
			ownCardOpenCounts.remove(id); lastCardRequestTick.remove(id);
			LAVA_TRACKER.clear(id); STARING_TRACKER.clear(id); MINECART_TRACKER.clear(id);
			TRUCE_TRACKER.clear(id); STATUE_TRACKER.clear(id);
			WAS_FLYING.remove(id); GUARDIANS_HIT.remove(id); SLEEP_SESSION.remove(id);
			LAST_POSE.remove(id); TRADE_PARTNER.remove(id); TRADE_WATCH.remove(id);
			BEDTIME_BOMB.remove(id); BELL_RINGS.remove(id); LAST_DAMAGED_TICK.remove(id);
			ELYTRA_DEPLOYED.clear(id); HAIRS_BREADTH.clear(id); OWN_TNT.clear(id);
			INSURANCE.clear(id); TRADE_PARTNER_TTL.clear(id);
			KILL_WEAPONS.clear(id); CAVE_SPIDER_HITS.clear(id); SHULKERS.clear(id); ILLAGER_KILLS.clear(id);
		});
	}

	@SubscribeEvent
	public void onServerTick(TickEvent.ServerTickEvent e) {
		if (e.phase != TickEvent.Phase.END) return;
		MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
		if (srv == null) return;
		Guard.run(SITE, () -> tickServer(srv));
	}

	private static void tickServer(MinecraftServer srv) {
		long tick = srv.getTickCounter();
		if (dataManager != null && tick % 6000 == 0) dataManager.flushAllDirty();

		for (EntityPlayerMP p : srv.getPlayerList().getPlayers()) {
			UUID id = p.getUniqueID();
			boolean fly = p.isElytraFlying();
			if (fly && !WAS_FLYING.getOrDefault(id, Boolean.FALSE)) ELYTRA_DEPLOYED.mark(id, tick, 40);
			WAS_FLYING.put(id, fly);
		}

		if (tick % 10 == 0 && dataManager != null) {
			for (EntityPlayerMP p : srv.getPlayerList().getPlayers()) {
				PlayerAchievementProgress prog = dataManager.get(p.getUniqueID());
				if (prog == null) continue;
				for (AchievementDefinition def : AchievementRegistry.statThresholdDefinitions()) {
					if (prog.isUnlocked(def.id())) continue;
					StatThresholdRule r = (StatThresholdRule) def.rule();
					StatBase st = AchievementDefinitions112.vanillaStat(r.vanillaCustomStatPath());
					if (st != null && p.getStatFile().readStat(st) >= r.threshold()) unlock(p, def.id());
				}
			}
		}

		if (tick % 20 == 0) {
			for (EntityPlayerMP p : srv.getPlayerList().getPlayers()) {
				UUID id = p.getUniqueID();
				LAVA_TRACKER.setState(id, p.isInLava(), tick);
				pollTrade(p, tick);
				checkGothArmor(p);
				Long bomb = BEDTIME_BOMB.get(id);
				if (bomb != null && tick - bomb >= 60) {
					BEDTIME_BOMB.remove(id);
					if (p.isEntityAlive()) unlock(p, AchievementDefinitions112.BEDTIME_BOMB);
				}

				boolean bare = isBare(p);
				boolean stare = bare && !p.world.getEntitiesWithinAABB(EntityEnderman.class,
					p.getEntityBoundingBox().grow(6.0), em -> em != null && em.isScreaming() && p.equals(em.getAttackTarget())).isEmpty();
				STARING_TRACKER.setState(id, stare, tick);
				if (stare && STARING_TRACKER.isSustainedFor(id, tick, 200)) unlock(p, AchievementDefinitions112.STARING_CONTEST);

				boolean cart = !p.world.getEntitiesWithinAABB(EntityMinecart.class,
					p.getEntityBoundingBox().grow(8.0),
					m -> m != null && !m.getPassengers().isEmpty() && m.getPassengers().get(0) instanceof EntityVillager
						&& (m.motionX * m.motionX + m.motionY * m.motionY + m.motionZ * m.motionZ) > 0.0001).isEmpty();
				MINECART_TRACKER.setState(id, cart, tick);
				if (cart && MINECART_TRACKER.isSustainedFor(id, tick, 1200)) unlock(p, AchievementDefinitions112.MINECART_KIDNAPPING);

				boolean truce = !p.world.getEntitiesWithinAABB(EntityCreeper.class,
					p.getEntityBoundingBox().grow(3.0), c -> c != null && c.getCreeperState() <= 0).isEmpty();
				TRUCE_TRACKER.setState(id, truce, tick);
				if (truce && TRUCE_TRACKER.isSustainedFor(id, tick, 600)) unlock(p, AchievementDefinitions112.TRUCE);

				boolean statue = isMotionlessNight(p);
				STATUE_TRACKER.setState(id, statue, tick);
				if (statue && STATUE_TRACKER.isSustainedFor(id, tick, 1200)) unlock(p, AchievementDefinitions112.STATUE);
			}
		}

		if (tick % 600 == 0) {
			FRIENDLY_FIRE.pruneExpired(tick); SNOWBALLED.pruneExpired(tick); HAIRS_BREADTH.pruneExpired(tick);
			TRADE_BETRAYAL.pruneExpired(tick); ANVIL_ARMED.pruneExpired(tick); ELYTRA_DEPLOYED.pruneExpired(tick);
			SNOWBALL_THROWER.keySet().removeIf(k -> !SNOWBALLED.isActive(k, tick));
			KILL_WEAPONS.pruneExpired(tick, 200); CAVE_SPIDER_HITS.pruneExpired(tick, 100); ILLAGER_KILLS.pruneExpired(tick, 1200);
		}
	}

	private static void pollTrade(EntityPlayerMP p, long tick) {
		UUID id = p.getUniqueID();
		int tradesNow = p.getStatFile().readStat(StatList.TRADED_WITH_VILLAGER);
		int emeraldsNow = countItem(p, Items.EMERALD);
		int[] prev = TRADE_WATCH.get(id);
		if (prev == null) {
			TRADE_WATCH.put(id, new int[]{tradesNow, emeraldsNow});
			return;
		}
		if (tradesNow > prev[0]) {
			long tod = p.world.getWorldTime() % 24000;
			if (Math.abs(tod - 6000) <= 25) unlock(p, AchievementDefinitions112.NOON_DEAL);
			if (prev[1] == 1 && emeraldsNow == 0) unlock(p, AchievementDefinitions112.LAST_INGOT_GAMBLE);
			UUID vid = TRADE_PARTNER.get(id);
			if (vid != null && TRADE_PARTNER_TTL.isActive(id, tick)) TRADE_BETRAYAL.mark(vid, tick, 100);
		}
		prev[0] = tradesNow;
		prev[1] = emeraldsNow;
	}

	private static void checkGothArmor(EntityPlayerMP p) {
		if (isBlackLeather(p.getItemStackFromSlot(EntityEquipmentSlot.HEAD), Items.LEATHER_HELMET)
			&& isBlackLeather(p.getItemStackFromSlot(EntityEquipmentSlot.CHEST), Items.LEATHER_CHESTPLATE)
			&& isBlackLeather(p.getItemStackFromSlot(EntityEquipmentSlot.LEGS), Items.LEATHER_LEGGINGS)
			&& isBlackLeather(p.getItemStackFromSlot(EntityEquipmentSlot.FEET), Items.LEATHER_BOOTS)) {
			unlock(p, AchievementDefinitions112.GOTH_PHASE);
		}
	}

	private static boolean isMotionlessNight(EntityPlayerMP p) {
		if (!isNight(p.world)) { LAST_POSE.remove(p.getUniqueID()); return false; }
		Vec3d pos = p.getPositionVector();
		Object[] cur = new Object[]{pos, Float.valueOf(p.rotationYaw), Float.valueOf(p.rotationPitch)};
		Object[] prev = LAST_POSE.put(p.getUniqueID(), cur);
		if (prev == null) return false;
		return ((Vec3d) prev[0]).squareDistanceTo(pos) < 0.0001
			&& Math.abs((Float) prev[1] - p.rotationYaw) < 0.5f && Math.abs((Float) prev[2] - p.rotationPitch) < 0.5f;
	}

	@SubscribeEvent
	public void onSleepInBed(PlayerSleepInBedEvent e) {
		Guard.run(SITE, () -> {
			if (e.getEntityPlayer().world.isRemote || !(e.getEntityPlayer() instanceof EntityPlayerMP)) return;
			EntityPlayerMP p = (EntityPlayerMP) e.getEntityPlayer();
			MinecraftServer srv = p.getServer();
			if (srv == null) return;
			SLEEP_SESSION.put(p.getUniqueID(), new long[]{srv.getTickCounter(), p.world.getWorldTime()});
		});
	}

	@SubscribeEvent
	public void onWakeUp(PlayerWakeUpEvent e) {
		Guard.run(SITE, () -> {
			if (e.getEntityPlayer().world.isRemote || !(e.getEntityPlayer() instanceof EntityPlayerMP)) return;
			EntityPlayerMP p = (EntityPlayerMP) e.getEntityPlayer();
			MinecraftServer srv = p.getServer();
			if (srv == null) return;
			long tick = srv.getTickCounter();
			long[] ses = SLEEP_SESSION.remove(p.getUniqueID());
			if (ses != null) {
				long dt = tick - ses[0];
				long dayDt = p.world.getWorldTime() - ses[1];
				if (dt >= 3000 && Math.abs(dayDt - dt) <= 5) unlock(p, AchievementDefinitions112.HONEST_SLEEP);
			}
			BlockPos bedPos = p.bedLocation != null ? p.bedLocation : p.getPosition();
			long dayNum = p.world.getWorldTime() / 24000;
			Object[] prev = GROUNDHOG.get(p.getUniqueID());
			int streak = 1;
			if (prev != null && bedPos.equals(prev[0])) {
				long prevDay = (Long) prev[1];
				int ps = (Integer) prev[2];
				if (prevDay == dayNum) streak = ps;
				else if (prevDay + 1 == dayNum) streak = ps + 1;
			}
			GROUNDHOG.put(p.getUniqueID(), new Object[]{bedPos, Long.valueOf(dayNum), Integer.valueOf(streak)});
			if (streak >= 5) unlock(p, AchievementDefinitions112.GROUNDHOG_DAY);

			// Adapted 1.12.2 SLEPT_THROUGH_THE_RAID: illagers or >=3 hostile mobs within 24 blocks
			AxisAlignedBB box = new AxisAlignedBB(bedPos).grow(24.0);
			boolean hasIllager = !p.world.getEntitiesWithinAABB(AbstractIllager.class, box).isEmpty();
			int hostiles = p.world.getEntitiesWithinAABB(EntityMob.class, box).size();
			if (hasIllager || hostiles >= 3) unlock(p, AchievementDefinitions112.SLEPT_THROUGH_THE_RAID);
		});
	}

	@SubscribeEvent
	public void onBlockBreak(BlockEvent.BreakEvent e) {
		Guard.run(SITE, () -> {
			if (e.getWorld().isRemote || !(e.getPlayer() instanceof EntityPlayerMP)) return;
			EntityPlayerMP sp = (EntityPlayerMP) e.getPlayer();
			MinecraftServer srv = sp.getServer();
			if (srv == null) return;
			if (e.getWorld().provider.getDimension() == 0 && e.getPos().getY() <= 4
				&& srv.getPlayerList().getPlayers().size() == 1) {
				unlock(sp, AchievementDefinitions112.WORLD_BOTTOM);
			}
			if (e.getWorld().getBlockState(e.getPos().up()).getBlock() instanceof BlockAnvil) {
				ANVIL_ARMED.mark(sp.getUniqueID(), srv.getTickCounter(), 100);
			}
		});
	}

	@SubscribeEvent
	public void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
		Guard.run(SITE, () -> {
			if (e.getWorld().isRemote || !(e.getEntityPlayer() instanceof EntityPlayerMP)) return;
			EntityPlayerMP p = (EntityPlayerMP) e.getEntityPlayer();
			MinecraftServer srv = p.getServer();
			if (srv == null) return;
			World lvl = e.getWorld();
			BlockPos pos = e.getPos();
			Block blk = lvl.getBlockState(pos).getBlock();
			ItemStack held = p.getHeldItem(e.getHand());
			long tick = srv.getTickCounter();

			if (blk instanceof BlockBed) {
				if (lvl.provider.getDimension() != 0) BEDTIME_BOMB.put(p.getUniqueID(), Long.valueOf(tick));
				else {
					INSURANCE.mark(p.getUniqueID(), tick, 200);
					if (!isNight(lvl)) unlock(p, AchievementDefinitions112.WRONG_TIME);
				}
			}
			if (blk instanceof BlockNote) {
				if (isNight(lvl)) unlock(p, AchievementDefinitions112.NOISE_COMPLAINT);
				// Adapted 1.12.2 BELL_RINGER: 30 rings on Note Block over Gold Block
				if (lvl.getBlockState(pos.down()).getBlock() == Blocks.GOLD_BLOCK) {
					int rings = BELL_RINGS.merge(p.getUniqueID(), 1, Integer::sum);
					if (rings >= 30) unlock(p, AchievementDefinitions112.BELL_RINGER);
				}
			}
			// Adapted 1.12.2 RAIN_FIRE: light Netherrack in rain
			if (blk == Blocks.NETHERRACK && held.getItem() == Items.FLINT_AND_STEEL && lvl.isRaining()) {
				unlock(p, AchievementDefinitions112.RAIN_FIRE);
			}
			if (blk == Blocks.TNT && held.getItem() == Items.FLINT_AND_STEEL) OWN_TNT.mark(p.getUniqueID(), tick, 100);
			if (blk instanceof BlockShulkerBox) {
				if (SHULKERS.recordAndCountDistinct(p.getUniqueID(), blk, tick, 1200) >= 5) unlock(p, AchievementDefinitions112.SHULKER_COLLECTOR);
			}
		});
	}

	@SubscribeEvent
	public void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
		Guard.run(SITE, () -> {
			if (e.getWorld().isRemote || !(e.getEntityPlayer() instanceof EntityPlayerMP)) return;
			EntityPlayerMP p = (EntityPlayerMP) e.getEntityPlayer();
			Entity target = e.getTarget();
			ItemStack held = p.getHeldItem(e.getHand());
			MinecraftServer srv = p.getServer();
			if (target instanceof IMob && held.isEmpty()) unlock(p, AchievementDefinitions112.POLITE_TO_MONSTERS);
			if (target instanceof EntityCow && !(target instanceof EntityMooshroom) && held.getItem() == Items.SHEARS)
				unlock(p, AchievementDefinitions112.WRONG_ANIMAL);
			// Adapted 1.12.2 WRONG_TARGET: right-click Llama holding Emerald
			if (target instanceof EntityLlama && held.getItem() == Items.EMERALD)
				unlock(p, AchievementDefinitions112.WRONG_TARGET);
			if (target instanceof EntityVillager && !((EntityVillager) target).isChild() && srv != null) {
				TRADE_PARTNER.put(p.getUniqueID(), target.getUniqueID());
				TRADE_PARTNER_TTL.mark(p.getUniqueID(), srv.getTickCounter(), 600);
			}
		});
	}

	@SubscribeEvent
	public void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
		Guard.run(SITE, () -> {
			if (e.getWorld().isRemote || !(e.getEntityPlayer() instanceof EntityPlayerMP)) return;
			EntityPlayerMP sp = (EntityPlayerMP) e.getEntityPlayer();
			ItemStack held = sp.getHeldItem(e.getHand());
			if (sp.isSpectator() || sp.getCooldownTracker().hasCooldown(held.getItem())) return;
			if (held.getItem() == Items.CHORUS_FRUIT && sp.getFoodStats().getFoodLevel() >= 20) unlock(sp, AchievementDefinitions112.NO_REASON);
			if (held.getItem() == Items.POISONOUS_POTATO) unlock(sp, AchievementDefinitions112.BAD_FOOD_CRITIC);
			if (held.getItem() == Items.GOLDEN_APPLE && sp.getHealth() >= sp.getMaxHealth()
				&& sp.world.getEntitiesWithinAABB(EntityMob.class, sp.getEntityBoundingBox().grow(8.0)).isEmpty()) {
				unlock(sp, AchievementDefinitions112.JUST_BECAUSE);
			}
		});
	}

	@SubscribeEvent
	public void onChat(ServerChatEvent e) {
		Guard.run(SITE, () -> {
			EntityPlayerMP sp = e.getPlayer();
			if (sp == null || sp.getServer() == null) return;
			String t = e.getMessage().trim();
			if ("?".equals(t)) unlock(sp, AchievementDefinitions112.SINGLE_QUESTION);
			String low = t.toLowerCase(Locale.ROOT);
			for (String s : FAREWELL) {
				if (low.endsWith(s)) {
					LAST_WORDS.mark(sp.getUniqueID(), sp.getServer().getTickCounter(), 600);
					break;
				}
			}
		});
	}

	@SubscribeEvent
	public void onStruckByLightning(EntityStruckByLightningEvent e) {
		Guard.run(SITE, () -> {
			if (e.getEntity().world.isRemote) return;
			// Adapted 1.12.2 MOOSHROOM_LIGHTNING: within 8 blocks when lightning strikes Mooshroom
			if (e.getEntity() instanceof EntityMooshroom) {
				MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
				if (srv == null) return;
				for (EntityPlayerMP p : srv.getPlayerList().getPlayers()) {
					if (p.world == e.getEntity().world && p.getDistanceSq(e.getEntity()) <= 64.0) {
						unlock(p, AchievementDefinitions112.MOOSHROOM_LIGHTNING);
					}
				}
			}
		});
	}

	@SubscribeEvent
	public void onHurt(LivingHurtEvent e) {
		Guard.run(SITE, () -> {
			if (e.getEntityLiving().world.isRemote) return;
			MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
			if (srv == null) return;
			long tick = srv.getTickCounter();
			if (e.getEntityLiving() instanceof EntityPlayerMP) {
				LAST_DAMAGED_TICK.put(e.getEntityLiving().getUniqueID(), Long.valueOf(tick));
				if (e.getSource().getTrueSource() instanceof EntityPlayerMP) {
					EntityPlayerMP v = (EntityPlayerMP) e.getEntityLiving();
					EntityPlayerMP a = (EntityPlayerMP) e.getSource().getTrueSource();
					if (v != a && v.getHealth() <= 1f && a.getHealth() <= 1f) {
						HAIRS_BREADTH.mark(v.getUniqueID(), tick, 20);
					}
				}
			}
		});
	}

	@SubscribeEvent
	public void onDamage(LivingDamageEvent e) {
		Guard.run(SITE, () -> {
			EntityLivingBase victim = e.getEntityLiving();
			if (victim.world.isRemote || victim.getHealth() - e.getAmount() <= 0f) return;
			MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
			if (srv == null) return;
			long tick = srv.getTickCounter();
			DamageSource src = e.getSource();

			if (victim instanceof EntityIronGolem && src.getTrueSource() instanceof EntityPlayerMP) {
				FRIENDLY_FIRE.mark(victim.getUniqueID() + ":" + src.getTrueSource().getUniqueID(), tick, 100);
			}
			if ("thrown".equals(src.damageType) && src.getTrueSource() instanceof EntityPlayerMP && victim instanceof EntityLiving) {
				SNOWBALLED.mark(victim.getUniqueID(), tick, 60);
				SNOWBALL_THROWER.put(victim.getUniqueID(), src.getTrueSource().getUniqueID());
			}
			if (victim instanceof EntityPlayerMP && src.getTrueSource() instanceof EntityElderGuardian) {
				GUARDIANS_HIT.computeIfAbsent(victim.getUniqueID(), k -> new HashSet<UUID>()).add(src.getTrueSource().getUniqueID());
			}
			if (victim instanceof EntityPlayerMP && "inWall".equals(src.damageType)) {
				EntityPlayerMP p = (EntityPlayerMP) victim;
				float rem = p.getHealth() - e.getAmount();
				if (rem > 0f && rem < 4f) unlock(p, AchievementDefinitions112.BURIED_ALIVE_ESCAPE);
			}
			// Adapted 1.12.2 BEE_GAUNTLET: 3 distinct Cave Spiders in 5s no helmet
			if (victim instanceof EntityPlayerMP && src.getTrueSource() instanceof EntityCaveSpider) {
				EntityPlayerMP p = (EntityPlayerMP) victim;
				if (CAVE_SPIDER_HITS.recordAndCountDistinct(p.getUniqueID(), src.getTrueSource().getUniqueID(), tick, 100) >= 3
					&& p.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()) {
					unlock(p, AchievementDefinitions112.BEE_GAUNTLET);
				}
			}
		});
	}

	@SubscribeEvent
	public void onDeath(LivingDeathEvent e) {
		Guard.run(SITE, () -> {
			EntityLivingBase victim = e.getEntityLiving();
			if (victim.world.isRemote) return;
			MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
			if (srv == null) return;
			long tick = srv.getTickCounter();
			DamageSource src = e.getSource();
			EntityPlayerMP cred = src.getTrueSource() instanceof EntityPlayerMP ? (EntityPlayerMP) src.getTrueSource() : null;
			EntityPlayerMP p = cred != victim ? cred : null;

			if (p != null) {
				Object cat = null;
				Entity direct = src.getImmediateSource();
				if (direct instanceof EntityLivingBase) {
					ItemStack h = ((EntityLivingBase) direct).getHeldItemMainhand();
					cat = h.isEmpty() ? "hand" : h.getItem();
				} else if (direct != null) cat = direct.getClass();
				if (cat != null && KILL_WEAPONS.recordAndCountDistinct(p.getUniqueID(), cat, tick, 200) >= 3)
					unlock(p, AchievementDefinitions112.TRIPLE_KILL);
			}
			if (victim instanceof EntityCreeper && p != null && p.getHeldItemMainhand().isEmpty() && victim.world.isThundering()
				&& LAVA_TRACKER.isSustainedFor(p.getUniqueID(), tick, 60)) {
				unlock(p, AchievementDefinitions112.PYROMANCERS_HANDSHAKE);
			}
			if (victim instanceof EntityPlayerMP) {
				EntityPlayerMP vp = (EntityPlayerMP) victim;
				if (LAST_WORDS.isActive(vp.getUniqueID(), tick)) unlock(vp, AchievementDefinitions112.LAST_WORDS);
				if (INSURANCE.isActive(vp.getUniqueID(), tick)) unlock(vp, AchievementDefinitions112.INSURANCE_SPEEDRUN);
				if ("fall".equals(src.damageType) && ELYTRA_DEPLOYED.isActive(vp.getUniqueID(), tick)) unlock(vp, AchievementDefinitions112.ELYTRA_DENIAL);
				if ("anvil".equals(src.damageType) && ANVIL_ARMED.isActive(vp.getUniqueID(), tick)) unlock(vp, AchievementDefinitions112.ANVIL_OF_REGRET);
				if (src.getTrueSource() instanceof EntityIronGolem && FRIENDLY_FIRE.isActive(src.getTrueSource().getUniqueID() + ":" + vp.getUniqueID(), tick))
					unlock(vp, AchievementDefinitions112.FRIENDLY_FIRE_APOLOGY);
				if (src.isExplosion() && OWN_TNT.isActive(vp.getUniqueID(), tick)) unlock(vp, AchievementDefinitions112.OWN_TNT_DEATH);
			}
			if ("fall".equals(src.damageType) && SNOWBALLED.isActive(victim.getUniqueID(), tick)) {
				UUID tid = SNOWBALL_THROWER.get(victim.getUniqueID());
				EntityPlayerMP thr = tid != null ? srv.getPlayerList().getPlayerByUUID(tid) : null;
				if (thr != null) unlock(thr, AchievementDefinitions112.SNOWBALL_ASSASSIN);
			}
			// Adapted 1.12.2 LIGHTNING_FARMER: on Gold Block in storm kill Charged Creeper or witness lightning kill
			if ("lightningBolt".equals(src.damageType) && victim.world.isThundering()) {
				for (EntityPlayerMP c : srv.getPlayerList().getPlayers()) {
					if (c != victim && c.world == victim.world && c.getDistanceSq(victim) <= 256.0
						&& c.world.getBlockState(c.getPosition().down()).getBlock() == Blocks.GOLD_BLOCK) {
						unlock(c, AchievementDefinitions112.LIGHTNING_FARMER);
						break;
					}
				}
			}
			if (p == null) {
				if (cred != null && (!cred.isEntityAlive() || cred.getHealth() <= 0f)) GUARDIANS_HIT.remove(cred.getUniqueID());
				return;
			}
			if (victim instanceof EntityCreeper && ((EntityCreeper) victim).getPowered() && p.world.isThundering()
				&& p.world.getBlockState(p.getPosition().down()).getBlock() == Blocks.GOLD_BLOCK) {
				unlock(p, AchievementDefinitions112.LIGHTNING_FARMER);
			}
			if (victim instanceof EntityZombie && ((EntityZombie) victim).isChild() && victim.getRidingEntity() instanceof EntityChicken
				&& p.getRidingEntity() instanceof EntityHorse) {
				unlock(p, AchievementDefinitions112.CAVALRY_DUEL);
			}
			if ("arrow".equals(src.damageType) && p.isPotionActive(MobEffects.BLINDNESS)) unlock(p, AchievementDefinitions112.BLIND_MARKSMAN);
			if (!p.onGround && p.fallDistance >= 4.0f) unlock(p, AchievementDefinitions112.FALLING_STAR);
			if (victim instanceof EntityVillager && TRADE_BETRAYAL.isActive(victim.getUniqueID(), tick)) unlock(p, AchievementDefinitions112.TRADE_BETRAYAL);
			if (victim instanceof EntityElderGuardian) {
				Set<UUID> hitBy = GUARDIANS_HIT.get(p.getUniqueID());
				if (hitBy == null || !hitBy.contains(victim.getUniqueID())) unlock(p, AchievementDefinitions112.WARDEN_GHOST);
			}
			// Adapted 1.12.2 RAID_DIPLOMAT: kill Evoker or 3 Illagers in 60s without damage
			if (victim instanceof AbstractIllager) {
				long lastDmg = LAST_DAMAGED_TICK.getOrDefault(p.getUniqueID(), -99999L);
				boolean noRecentDmg = (tick - lastDmg) > 1200;
				if (victim instanceof EntityEvoker && noRecentDmg) {
					unlock(p, AchievementDefinitions112.RAID_DIPLOMAT);
				} else if (ILLAGER_KILLS.recordAndCountDistinct(p.getUniqueID(), victim.getUniqueID(), tick, 1200) >= 3 && noRecentDmg) {
					unlock(p, AchievementDefinitions112.RAID_DIPLOMAT);
				}
			}
			if (victim instanceof EntityDragon && p.getHealth() <= 1f && countItem(p, Items.TOTEM_OF_UNDYING) == 0)
				unlock(p, AchievementDefinitions112.DRAGON_NO_TOTEM);
			if (victim instanceof EntityWither && isBare(p)) unlock(p, AchievementDefinitions112.NAKED_KING);
			if (victim instanceof EntityPlayerMP && HAIRS_BREADTH.isActive(victim.getUniqueID(), tick)) unlock(p, AchievementDefinitions112.HAIRS_BREADTH_DUEL);
			if (!p.isEntityAlive() || p.getHealth() <= 0f) GUARDIANS_HIT.remove(p.getUniqueID());
		});
	}

	public static void unlock(EntityPlayerMP player, AchievementId id) {
		if (dataManager == null) return;
		AchievementDefinition def = AchievementRegistry.get(id).orElse(null);
		if (def == null) return;
		PlayerAchievementProgress prog = dataManager.get(player.getUniqueID());
		if (prog == null || !prog.unlock(id, System.currentTimeMillis())) return;
		dataManager.markDirty(player.getUniqueID());
		rarityCounts.merge(id, 1, Integer::sum);
		LocalizedText text = def.textFor(playerLang(player));
		Network112.sendToPlayer(player, new Network112.UnlockNotifyMsg(id.path(), text.name()));
	}

	public static void handleCardRequest(EntityPlayerMP requester, UUID targetId) {
		if (dataManager == null) return;
		MinecraftServer srv = requester.getServer();
		if (srv == null) return;
		long now = srv.getTickCounter();
		Long prev = lastCardRequestTick.put(requester.getUniqueID(), Long.valueOf(now));
		if (prev != null && now - prev < 10 && now >= prev) return;

		boolean self = targetId.equals(requester.getUniqueID());
		PlayerAchievementProgress prog = dataManager.get(targetId);
		Network112.CardResponseMsg resp;
		if (prog == null) {
			resp = new Network112.CardResponseMsg(targetId, "", Collections.<Network112.CardResponseMsg.UnlockedEntry>emptyList(), 0, true, CardTheme.NONE);
		} else {
			EntityPlayerMP target = self ? requester : srv.getPlayerList().getPlayerByUUID(targetId);
			List<Network112.CardResponseMsg.UnlockedEntry> list = new ArrayList<>();
			for (Map.Entry<AchievementId, Long> e : prog.unlockedAtEpochMillis().entrySet()) {
				AchievementDefinition def = AchievementRegistry.get(e.getKey()).orElse(null);
				if (def == null) continue;
				LocalizedText txt = def.textFor(playerLang(requester));
				RarityBasis112 basis = target == null ? null : RARITY_MAP.get(e.getKey());
				long bv = basis == null ? 0L : basis.valueFor(target);
				boolean usable = basis != null && bv >= 2;
				list.add(new Network112.CardResponseMsg.UnlockedEntry(
					e.getKey().path(), txt.name(), txt.description(), txt.flavor(), e.getValue(),
					rarityCounts.getOrDefault(e.getKey(), 0),
					usable ? "rarity.unusualachievements." + basis.key : "",
					usable ? bv : 0L, usable && basis.percentable));
			}
			String nick = target != null ? target.getName() : "";
			resp = new Network112.CardResponseMsg(targetId, nick, list, totalPlayers, false, prog.selectedThemeId());
		}
		if (self) {
			if (ownCardOpenCounts.merge(requester.getUniqueID(), 1, Integer::sum) >= 10) unlock(requester, AchievementDefinitions112.FOURTH_WALL);
		} else if (!resp.unknownPlayer && resp.unlocked.isEmpty()) {
			unlock(requester, AchievementDefinitions112.NOTHING_TO_SEE);
		}
		Network112.sendToPlayer(requester, resp);
	}

	public static void handleSelectTheme(EntityPlayerMP player, String themeId) {
		if (dataManager == null) return;
		PlayerAchievementProgress prog = dataManager.get(player.getUniqueID());
		if (prog == null) return;
		boolean ok = CardTheme.NONE.equals(themeId) || CardTheme.byId(themeId).map(t -> prog.isUnlocked(t.requiredAchievement())).orElse(false);
		if (!ok) return;
		prog.selectTheme(themeId);
		dataManager.markDirty(player.getUniqueID());
	}

	private static boolean isBlackLeather(ItemStack s, Item expected) {
		if (s.isEmpty() || s.getItem() != expected) return false;
		if (s.getItem() instanceof ItemArmor) {
			ItemArmor a = (ItemArmor) s.getItem();
			if (!a.hasColor(s)) return false;
			int rgb = a.getColor(s);
			int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
			return r <= 40 && g <= 40 && b <= 40;
		}
		return false;
	}

	private static boolean isBare(EntityPlayerMP p) {
		return p.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()
			&& p.getItemStackFromSlot(EntityEquipmentSlot.CHEST).isEmpty()
			&& p.getItemStackFromSlot(EntityEquipmentSlot.LEGS).isEmpty()
			&& p.getItemStackFromSlot(EntityEquipmentSlot.FEET).isEmpty();
	}

	private static int countItem(EntityPlayerMP p, Item item) {
		int c = 0;
		for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
			ItemStack s = p.inventory.getStackInSlot(i);
			if (!s.isEmpty() && s.getItem() == item) c += s.getCount();
		}
		return c;
	}

	private static String playerLang(EntityPlayerMP p) {
		try {
			java.lang.reflect.Field f = EntityPlayerMP.class.getDeclaredField("language");
			f.setAccessible(true);
			Object v = f.get(p);
			if (v instanceof String && !((String) v).isEmpty()) return (String) v;
		} catch (Throwable ignored) {}
		return "en_us";
	}

	private static boolean isNight(World lvl) {
		long t = lvl.getWorldTime() % 24000;
		return t >= 13000 && t < 23000;
	}

	private static void resetAll() {
		LAVA_TRACKER.clearAll(); STARING_TRACKER.clearAll(); MINECART_TRACKER.clearAll();
		TRUCE_TRACKER.clearAll(); STATUE_TRACKER.clearAll();
		FRIENDLY_FIRE.clearAll(); SNOWBALLED.clearAll(); HAIRS_BREADTH.clearAll();
		TRADE_BETRAYAL.clearAll(); ANVIL_ARMED.clearAll(); OWN_TNT.clearAll();
		INSURANCE.clearAll(); LAST_WORDS.clearAll(); ELYTRA_DEPLOYED.clearAll(); TRADE_PARTNER_TTL.clearAll();
		SNOWBALL_THROWER.clear(); TRADE_PARTNER.clear(); TRADE_WATCH.clear(); BEDTIME_BOMB.clear();
		WAS_FLYING.clear(); GUARDIANS_HIT.clear(); SLEEP_SESSION.clear(); GROUNDHOG.clear();
		LAST_POSE.clear(); BELL_RINGS.clear(); LAST_DAMAGED_TICK.clear();
		KILL_WEAPONS.clearAll(); CAVE_SPIDER_HITS.clearAll(); SHULKERS.clearAll(); ILLAGER_KILLS.clearAll();
		ownCardOpenCounts.clear(); lastCardRequestTick.clear();
	}
}
