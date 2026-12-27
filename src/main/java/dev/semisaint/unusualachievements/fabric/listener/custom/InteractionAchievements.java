package dev.semisaint.unusualachievements.fabric.listener.custom;

import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.RollingEventLog;
import dev.semisaint.unusualachievements.core.TimedFlag;
import dev.semisaint.unusualachievements.fabric.listener.SustainedConditionPoller;
import dev.semisaint.unusualachievements.fabric.listener.UnlockDispatcher;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.piglin.Piglin;
//? if >=1.21.11 {
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
//? } else {
/*import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
*///? }
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class InteractionAchievements {
	private static final long NIGHT_START = 13000;
	private static final long NIGHT_END = 23000;
	private static final long NOON = 6000;
	private static final long NOON_TOLERANCE = 5;
	private static final long TRADE_PARTNER_TTL_TICKS = 600;
	private static final long OWN_TNT_WINDOW_TICKS = 100;
	private static final long TRADE_BETRAYAL_WINDOW_TICKS = 100;
	private static final long BEDTIME_BOMB_DELAY_TICKS = 60;
	private static final long INSURANCE_WINDOW_TICKS = 200;
	private static final int POLL_INTERVAL_TICKS = 20;
	private static final double STARING_CONTEST_RANGE = 6.0;
	private static final double TRUCE_RANGE = 3.0;
	private static final double MINECART_KIDNAPPING_RANGE = 8.0;
	private static final double MINECART_MOVING_THRESHOLD_SQ = 0.01 * 0.01;
	private static final long SHULKER_WINDOW_TICKS = 1200;
	private static final int SHULKER_DISTINCT_COLORS = 5;

	private static final Guard.Site USE_BLOCK_SITE = new Guard.Site("interaction use-block listener");
	private static final Guard.Site USE_ENTITY_SITE = new Guard.Site("interaction use-entity listener");
	private static final Guard.Site USE_ITEM_SITE = new Guard.Site("interaction use-item listener");
	private static final Guard.Site EQUIPMENT_SITE = new Guard.Site("interaction equipment-change listener");
	private static final Guard.Site POLL_SITE = new Guard.Site("interaction poll tick");
	private static final Guard.Site DISCONNECT_SITE = new Guard.Site("interaction disconnect cleanup");

	static final TimedFlag<UUID> OWN_TNT_ARMED = new TimedFlag<>();
	static final TimedFlag<UUID> INSURANCE_ARMED = new TimedFlag<>();

	private static final TimedFlag<UUID> TRADE_PARTNER_TTL = new TimedFlag<>();
	private static final Map<UUID, UUID> TRADE_PARTNER = new HashMap<>();
	private static final Map<UUID, TradeWatch> TRADE_WATCH = new HashMap<>();
	private static final Map<UUID, Long> BEDTIME_BOMB_ARMED_AT = new HashMap<>();
	private static final RollingEventLog<UUID, Block> SHULKER_LOG = new RollingEventLog<>();
	private static final Map<UUID, Pose> LAST_POSE = new HashMap<>();

	private InteractionAchievements() {
	}

	private static final class TradeWatch {
		final AbstractContainerMenu menu;
		final int lastTotalUses;
		TradeWatch(AbstractContainerMenu menu, int lastTotalUses) {
			this.menu = menu;
			this.lastTotalUses = lastTotalUses;
		}
	}

	private static final class Pose {
		final Vec3 position;
		final float yRot;
		final float xRot;
		Pose(Vec3 position, float yRot, float xRot) {
			this.position = position;
			this.yRot = yRot;
			this.xRot = xRot;
		}
	}

	public static void register() {
		PlatformEvents.onUseBlock((player, level, hand, hit) -> Guard.run(USE_BLOCK_SITE, () ->
			handleUseBlock(player, level, hand, hit)));
		PlatformEvents.onUseEntity((player, level, hand, target) -> Guard.run(USE_ENTITY_SITE, () ->
			handleUseEntity(player, level, hand, target)));
		PlatformEvents.onUseItem((player, hand) -> Guard.run(USE_ITEM_SITE, () ->
			handleUseItem(player, hand)));
		PlatformEvents.onEquipmentChange((entity, slot) -> Guard.run(EQUIPMENT_SITE, () ->
			onEquipmentChange(entity, slot)));
		PlatformEvents.onServerTick(server -> Guard.run(POLL_SITE, () -> {
			if (server.getTickCount() % POLL_INTERVAL_TICKS != 0) {
				return;
			}
			long currentTick = server.getTickCount();
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				pollTrade(player, currentTick);
				pollBedtimeBomb(player, currentTick);
			}
		}));
		PlatformEvents.onPlayerDisconnect(player -> Guard.run(DISCONNECT_SITE, () -> {
			if (player != null) {
				UUID id = player.getUUID();
				TRADE_PARTNER.remove(id);
				TRADE_WATCH.remove(id);
				BEDTIME_BOMB_ARMED_AT.remove(id);
				LAST_POSE.remove(id);
				OWN_TNT_ARMED.clear(id);
				INSURANCE_ARMED.clear(id);
				TRADE_PARTNER_TTL.clear(id);
				SHULKER_LOG.clear(id);
			}
		}));

		registerSustainedConditions();
	}

	public static void reset() {
		OWN_TNT_ARMED.clearAll();
		INSURANCE_ARMED.clearAll();
		TRADE_PARTNER_TTL.clearAll();
		TRADE_PARTNER.clear();
		TRADE_WATCH.clear();
		BEDTIME_BOMB_ARMED_AT.clear();
		LAST_POSE.clear();
		SHULKER_LOG.clearAll();
	}

	private static void handleUseBlock(ServerPlayer player, ServerLevel level, InteractionHand hand, BlockHitResult hit) {
		BlockState state = level.getBlockState(hit.getBlockPos());
		ItemStack heldItem = player.getItemInHand(hand);

		if (state.getBlock() instanceof BedBlock) {
			if (level.dimension() != Level.OVERWORLD) {
				BEDTIME_BOMB_ARMED_AT.put(player.getUUID(), (long) level.getServer().getTickCount());
			} else {
				INSURANCE_ARMED.mark(player.getUUID(), level.getServer().getTickCount(), INSURANCE_WINDOW_TICKS);
				if (!isNight(level)) {
					UnlockDispatcher.unlock(player, AchievementDefinitions.WRONG_TIME);
				}
			}
		}
		if (state.getBlock() instanceof NoteBlock && isNight(level)) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.NOISE_COMPLAINT);
		}
		if (state.getBlock() instanceof CampfireBlock && Compat.isStackOf(heldItem, Items.FLINT_AND_STEEL) && level.isRaining()) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.RAIN_FIRE);
		}
		if (state.getBlock() instanceof TntBlock && Compat.isStackOf(heldItem, Items.FLINT_AND_STEEL)) {
			OWN_TNT_ARMED.mark(player.getUUID(), level.getServer().getTickCount(), OWN_TNT_WINDOW_TICKS);
		}
		if (state.getBlock() instanceof ShulkerBoxBlock) {
			int distinctColors = SHULKER_LOG.recordAndCountDistinct(player.getUUID(), state.getBlock(),
				level.getServer().getTickCount(), SHULKER_WINDOW_TICKS);
			if (distinctColors >= SHULKER_DISTINCT_COLORS) {
				UnlockDispatcher.unlock(player, AchievementDefinitions.SHULKER_COLLECTOR);
			}
		}
	}

	private static void handleUseEntity(ServerPlayer player, ServerLevel level, InteractionHand hand, Entity target) {
		ItemStack heldItem = player.getItemInHand(hand);

		if (target instanceof Piglin && Compat.isStackOf(heldItem, Items.GOLD_INGOT) && Compat.countItem(player, Items.GOLD_INGOT) == 1) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.LAST_INGOT_GAMBLE);
		}
		if (target instanceof Monster && heldItem.isEmpty()) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.POLITE_TO_MONSTERS);
		}
		if (target instanceof Cow && !(target instanceof MushroomCow) && Compat.isStackOf(heldItem, Items.SHEARS)) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.WRONG_ANIMAL);
		}
		if (target instanceof TraderLlama) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.WRONG_TARGET);
		}
		if (target instanceof Villager && !((Villager) target).isBaby()) {
			long currentTick = level.getServer().getTickCount();
			TRADE_PARTNER.put(player.getUUID(), target.getUUID());
			TRADE_PARTNER_TTL.mark(player.getUUID(), currentTick, TRADE_PARTNER_TTL_TICKS);
		}
	}

	private static void handleUseItem(ServerPlayer player, InteractionHand hand) {
		ItemStack heldItem = player.getItemInHand(hand);
		if (Compat.isStackOf(heldItem, Items.CHORUS_FRUIT) && player.getFoodData().getFoodLevel() >= 20) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.NO_REASON);
		}
		if (Compat.isStackOf(heldItem, Items.POISONOUS_POTATO)) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.BAD_FOOD_CRITIC);
		}
		if (Compat.isStackOf(heldItem, Items.GOLDEN_APPLE) && player.getHealth() >= player.getMaxHealth()
			&& Compat.level(player) instanceof ServerLevel && noHostilesNearby((ServerLevel) Compat.level(player), player)) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.JUST_BECAUSE);
		}
	}

	private static boolean noHostilesNearby(ServerLevel level, ServerPlayer player) {
		return level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(8.0)).isEmpty();
	}

	private static void onEquipmentChange(LivingEntity entity, EquipmentSlot slot) {
		if (!(entity instanceof ServerPlayer) || !Compat.isArmorSlot(slot)) {
			return;
		}
		ServerPlayer player = (ServerPlayer) entity;
		if (Compat.isBlackLeather(player.getItemBySlot(EquipmentSlot.HEAD), Items.LEATHER_HELMET)
			&& Compat.isBlackLeather(player.getItemBySlot(EquipmentSlot.CHEST), Items.LEATHER_CHESTPLATE)
			&& Compat.isBlackLeather(player.getItemBySlot(EquipmentSlot.LEGS), Items.LEATHER_LEGGINGS)
			&& Compat.isBlackLeather(player.getItemBySlot(EquipmentSlot.FEET), Items.LEATHER_BOOTS)) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.GOTH_PHASE);
		}
	}

	private static void pollTrade(ServerPlayer player, long currentTick) {
		UUID id = player.getUUID();
		if (!(player.containerMenu instanceof MerchantMenu)) {
			TRADE_WATCH.remove(id);
			return;
		}
		MerchantMenu merchantMenu = (MerchantMenu) player.containerMenu;
		int totalUses = 0;
		for (MerchantOffer offer : merchantMenu.getOffers()) {
			totalUses += offer.getUses();
		}
		TradeWatch previous = TRADE_WATCH.get(id);
		if (previous == null || previous.menu != merchantMenu) {
			TRADE_WATCH.put(id, new TradeWatch(merchantMenu, totalUses));
			return;
		}
		if (totalUses > previous.lastTotalUses) {
			onTradeCompleted(player, currentTick);
		}
		TRADE_WATCH.put(id, new TradeWatch(merchantMenu, totalUses));
	}

	private static void onTradeCompleted(ServerPlayer player, long currentTick) {
		if (!(Compat.level(player) instanceof ServerLevel)) {
			return;
		}
		ServerLevel level = (ServerLevel) Compat.level(player);
		long timeOfDay = Compat.dayTime(level) % 24000;
		if (Math.abs(timeOfDay - NOON) <= NOON_TOLERANCE) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.NOON_DEAL);
		}
		UUID villagerId = TRADE_PARTNER.get(player.getUUID());
		if (villagerId != null && TRADE_PARTNER_TTL.isActive(player.getUUID(), currentTick)) {
			CombatDeathAchievements.TRADE_BETRAYAL_ARMED.mark(villagerId, currentTick, TRADE_BETRAYAL_WINDOW_TICKS);
		}
	}

	private static void pollBedtimeBomb(ServerPlayer player, long currentTick) {
		Long armedAt = BEDTIME_BOMB_ARMED_AT.get(player.getUUID());
		if (armedAt == null) {
			return;
		}
		if (currentTick - armedAt < BEDTIME_BOMB_DELAY_TICKS) {
			return;
		}
		BEDTIME_BOMB_ARMED_AT.remove(player.getUUID());
		if (player.isAlive()) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.BEDTIME_BOMB);
		}
	}

	private static void registerSustainedConditions() {
		SustainedConditionPoller.registerCondition("staring_contest",
			player -> player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
				&& player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
				&& player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
				&& player.getItemBySlot(EquipmentSlot.FEET).isEmpty()
				&& isAngryEndermanNearby(player, STARING_CONTEST_RANGE),
			200,
			player -> UnlockDispatcher.unlock(player, AchievementDefinitions.STARING_CONTEST));

		SustainedConditionPoller.registerCondition("minecart_kidnapping",
			InteractionAchievements::isCartingVillagerNearby,
			1200,
			player -> UnlockDispatcher.unlock(player, AchievementDefinitions.MINECART_KIDNAPPING));

		SustainedConditionPoller.registerCondition("truce",
			player -> isNonAngryCreeperNearby(player, TRUCE_RANGE),
			600,
			player -> UnlockDispatcher.unlock(player, AchievementDefinitions.TRUCE));

		SustainedConditionPoller.registerCondition("statue",
			InteractionAchievements::isMotionlessAtNight,
			1200,
			player -> UnlockDispatcher.unlock(player, AchievementDefinitions.STATUE));
	}

	private static boolean isMotionlessAtNight(ServerPlayer player) {
		if (!(Compat.level(player) instanceof ServerLevel) || !isNight((ServerLevel) Compat.level(player))) {
			LAST_POSE.remove(player.getUUID());
			return false;
		}
		Pose current = new Pose(player.position(), Compat.yRot(player), Compat.xRot(player));
		Pose previous = LAST_POSE.put(player.getUUID(), current);
		if (previous == null) {
			return false;
		}
		return previous.position.closerThan(current.position, 0.01)
			&& Math.abs(previous.yRot - current.yRot) < 0.5f
			&& Math.abs(previous.xRot - current.xRot) < 0.5f;
	}

	private static boolean isAngryEndermanNearby(ServerPlayer player, double range) {
		if (!(Compat.level(player) instanceof ServerLevel)) {
			return false;
		}
		ServerLevel level = (ServerLevel) Compat.level(player);
		//? if >=26.3 {
		/*return !level.getEntitiesOfClass(net.minecraft.world.entity.monster.Enderman.class,
		*///? } else {
		return !level.getEntitiesOfClass(net.minecraft.world.entity.monster.EnderMan.class,
		//? }
			player.getBoundingBox().inflate(range),
			enderman -> enderman.isCreepy() && player.equals(enderman.getTarget())).isEmpty();
	}

	private static boolean isCartingVillagerNearby(ServerPlayer player) {
		if (!(Compat.level(player) instanceof ServerLevel)) {
			return false;
		}
		ServerLevel level = (ServerLevel) Compat.level(player);
		return !level.getEntitiesOfClass(AbstractMinecart.class,
			player.getBoundingBox().inflate(MINECART_KIDNAPPING_RANGE),
			minecart -> {
				List<Entity> passengers = minecart.getPassengers();
				return !passengers.isEmpty() && passengers.get(0) instanceof Villager
					&& minecart.getDeltaMovement().lengthSqr() > MINECART_MOVING_THRESHOLD_SQ;
			}).isEmpty();
	}

	private static boolean isNonAngryCreeperNearby(ServerPlayer player, double range) {
		if (!(Compat.level(player) instanceof ServerLevel)) {
			return false;
		}
		ServerLevel level = (ServerLevel) Compat.level(player);
		return !level.getEntitiesOfClass(Creeper.class,
			player.getBoundingBox().inflate(range),
			creeper -> creeper.getSwellDir() <= 0).isEmpty();
	}

	private static boolean isNight(ServerLevel level) {
		long t = Compat.dayTime(level) % 24000;
		return t >= NIGHT_START && t < NIGHT_END;
	}
}
