package dev.semisaint.unusualachievements.compat;

import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Unified server/common event bridge for Fabric, Forge, and NeoForge across MC 1.16.5 - 26.4.1.
 */
public final class PlatformEvents {
	public interface BlockBreakHandler {
		void onBlockBreak(Level level, Player player, BlockPos pos);
	}

	public interface UseBlockHandler {
		void onUseBlock(ServerPlayer player, ServerLevel level, InteractionHand hand, BlockHitResult hit);
	}

	public interface UseEntityHandler {
		void onUseEntity(ServerPlayer player, ServerLevel level, InteractionHand hand, Entity target);
	}

	public interface UseItemHandler {
		void onUseItem(ServerPlayer player, InteractionHand hand);
	}

	private static final List<Consumer<MinecraftServer>> SERVER_STARTED = new ArrayList<>();
	private static final List<Consumer<MinecraftServer>> SERVER_STOPPING = new ArrayList<>();
	private static final List<Consumer<MinecraftServer>> SERVER_STOPPED = new ArrayList<>();
	private static final List<Consumer<MinecraftServer>> SERVER_TICK = new ArrayList<>();
	private static final List<Consumer<ServerPlayer>> PLAYER_JOIN = new ArrayList<>();
	private static final List<Consumer<ServerPlayer>> PLAYER_DISCONNECT = new ArrayList<>();
	private static final List<BiConsumer<LivingEntity, DamageSource>> LIVING_DEATH = new ArrayList<>();
	private static final List<BiConsumer<LivingEntity, DamageSource>> LIVING_AFTER_DAMAGE = new ArrayList<>();
	private static final List<BiConsumer<LivingEntity, DamageSource>> LIVING_ALLOW_DAMAGE = new ArrayList<>();
	private static final List<BiConsumer<Entity, ServerLevel>> ENTITY_LOAD = new ArrayList<>();
	private static final List<BlockBreakHandler> BLOCK_BREAK = new ArrayList<>();
	private static final List<UseBlockHandler> USE_BLOCK = new ArrayList<>();
	private static final List<UseEntityHandler> USE_ENTITY = new ArrayList<>();
	private static final List<UseItemHandler> USE_ITEM = new ArrayList<>();
	private static final List<BiConsumer<LivingEntity, EquipmentSlot>> EQUIPMENT_CHANGE = new ArrayList<>();
	private static final List<BiConsumer<LivingEntity, BlockPos>> START_SLEEPING = new ArrayList<>();
	private static final List<BiConsumer<LivingEntity, BlockPos>> STOP_SLEEPING = new ArrayList<>();
	private static final List<BiConsumer<String, ServerPlayer>> CHAT_MESSAGE = new ArrayList<>();

	private static final Guard.Site CHAT_SITE = new Guard.Site("platform chat dispatch");
	private static final Guard.Site SLEEP_POLL_SITE = new Guard.Site("platform sleep state poll");
	private static final Map<UUID, BlockPos> SLEEPING_POS = new HashMap<>();

	private static boolean wired;

	private PlatformEvents() {
	}

	public static void onServerStarted(Consumer<MinecraftServer> h) { SERVER_STARTED.add(h); }
	public static void onServerStopping(Consumer<MinecraftServer> h) { SERVER_STOPPING.add(h); }
	public static void onServerStopped(Consumer<MinecraftServer> h) { SERVER_STOPPED.add(h); }
	public static void onServerTick(Consumer<MinecraftServer> h) { SERVER_TICK.add(h); }
	public static void onPlayerJoin(Consumer<ServerPlayer> h) { PLAYER_JOIN.add(h); }
	public static void onPlayerDisconnect(Consumer<ServerPlayer> h) { PLAYER_DISCONNECT.add(h); }
	public static void onLivingDeath(BiConsumer<LivingEntity, DamageSource> h) { LIVING_DEATH.add(h); }
	public static void onLivingAfterDamage(BiConsumer<LivingEntity, DamageSource> h) { LIVING_AFTER_DAMAGE.add(h); }
	public static void onLivingAllowDamage(BiConsumer<LivingEntity, DamageSource> h) { LIVING_ALLOW_DAMAGE.add(h); }
	public static void onEntityLoad(BiConsumer<Entity, ServerLevel> h) { ENTITY_LOAD.add(h); }
	public static void onBlockBreak(BlockBreakHandler h) { BLOCK_BREAK.add(h); }
	public static void onUseBlock(UseBlockHandler h) { USE_BLOCK.add(h); }
	public static void onUseEntity(UseEntityHandler h) { USE_ENTITY.add(h); }
	public static void onUseItem(UseItemHandler h) { USE_ITEM.add(h); }
	public static void onEquipmentChange(BiConsumer<LivingEntity, EquipmentSlot> h) { EQUIPMENT_CHANGE.add(h); }
	public static void onStartSleeping(BiConsumer<LivingEntity, BlockPos> h) { START_SLEEPING.add(h); }
	public static void onStopSleeping(BiConsumer<LivingEntity, BlockPos> h) { STOP_SLEEPING.add(h); }
	public static void onChatMessage(BiConsumer<String, ServerPlayer> h) { CHAT_MESSAGE.add(h); }

	public static void fireLivingDeath(LivingEntity entity, DamageSource source) {
		for (BiConsumer<LivingEntity, DamageSource> h : LIVING_DEATH) h.accept(entity, source);
	}

	public static void fireLivingAfterDamage(LivingEntity entity, DamageSource source) {
		for (BiConsumer<LivingEntity, DamageSource> h : LIVING_AFTER_DAMAGE) h.accept(entity, source);
	}

	public static void fireLivingAllowDamage(LivingEntity entity, DamageSource source) {
		for (BiConsumer<LivingEntity, DamageSource> h : LIVING_ALLOW_DAMAGE) h.accept(entity, source);
	}

	public static void fireChatMessage(String content, ServerPlayer sender) {
		Guard.run(CHAT_SITE, () -> {
			for (BiConsumer<String, ServerPlayer> h : CHAT_MESSAGE) {
				h.accept(content, sender);
			}
		});
	}

	private static void fireServerTick(MinecraftServer server) {
		//? if !fabric {
		/*Guard.run(SLEEP_POLL_SITE, () -> pollSleepTransitions(server));
		*///? }
		//? if fabric && <=1.18.2 {
		/*if (server.getTickCount() % 20 == 0) {
			for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
				for (BiConsumer<LivingEntity, EquipmentSlot> h : EQUIPMENT_CHANGE) {
					h.accept(sp, EquipmentSlot.HEAD);
				}
			}
		}
		*///? }
		for (Consumer<MinecraftServer> h : SERVER_TICK) {
			h.accept(server);
		}
	}

	private static void fireServerStopped(MinecraftServer server) {
		SLEEPING_POS.clear();
		for (Consumer<MinecraftServer> h : SERVER_STOPPED) {
			h.accept(server);
		}
	}

	private static void firePlayerDisconnect(ServerPlayer player) {
		if (player != null) {
			SLEEPING_POS.remove(player.getUUID());
		}
		for (Consumer<ServerPlayer> h : PLAYER_DISCONNECT) {
			h.accept(player);
		}
	}

	//? if !fabric {
	/*private static void pollSleepTransitions(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();
			boolean sleeping = player.isSleeping();
			BlockPos prev = SLEEPING_POS.get(id);
			if (sleeping && prev == null) {
				BlockPos pos = player.getSleepingPos().orElse(player.blockPosition());
				SLEEPING_POS.put(id, pos);
				for (BiConsumer<LivingEntity, BlockPos> h : START_SLEEPING) {
					h.accept(player, pos);
				}
			} else if (!sleeping && prev != null) {
				SLEEPING_POS.remove(id);
				for (BiConsumer<LivingEntity, BlockPos> h : STOP_SLEEPING) {
					h.accept(player, prev);
				}
			}
		}
	}
	*///? }

	public static void wire() {
		if (wired) {
			return;
		}
		wired = true;

		//? if fabric {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			for (Consumer<MinecraftServer> h : SERVER_STARTED) h.accept(server);
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (Consumer<MinecraftServer> h : SERVER_STOPPING) h.accept(server);
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(PlatformEvents::fireServerStopped);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(PlatformEvents::fireServerTick);
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			//? if >=1.18.2 {
			ServerPlayer sp = handler.getPlayer();
			//? } else {
			/*ServerPlayer sp = handler.player;
			*///? }
			for (Consumer<ServerPlayer> h : PLAYER_JOIN) h.accept(sp);
		});
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			//? if >=1.18.2 {
			firePlayerDisconnect(handler.getPlayer());
			//? } else {
			/*firePlayerDisconnect(handler.player);
			*///? }
		});
		//? if >=1.19.2 {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(PlatformEvents::fireLivingDeath);
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			fireLivingAllowDamage(entity, source);
			return true;
		});
		//? }
		//? if >=1.21.2 {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) ->
			fireLivingAfterDamage(entity, source));
		//? }
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			for (BiConsumer<Entity, ServerLevel> h : ENTITY_LOAD) h.accept(entity, world);
		});
		net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			for (BlockBreakHandler h : BLOCK_BREAK) h.onBlockBreak(level, player, pos);
		});
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!Compat.isClientSide(level) && player instanceof ServerPlayer && level instanceof ServerLevel) {
				for (UseBlockHandler h : USE_BLOCK) h.onUseBlock((ServerPlayer) player, (ServerLevel) level, hand, hit);
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (!Compat.isClientSide(level) && player instanceof ServerPlayer && level instanceof ServerLevel) {
				for (UseEntityHandler h : USE_ENTITY) h.onUseEntity((ServerPlayer) player, (ServerLevel) level, hand, target);
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		//? if >=1.21.11 {
		net.fabricmc.fabric.api.event.player.ItemEvents.USE.register((level, player, hand) -> {
			if (!Compat.isClientSide(level) && player instanceof ServerPlayer) {
				for (UseItemHandler h : USE_ITEM) h.onUseItem((ServerPlayer) player, hand);
			}
			return null;
		});
		//? } elif >=1.21.2 {
		/*net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!Compat.isClientSide(level) && player instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) player;
				if (!sp.isSpectator() && !sp.getCooldowns().isOnCooldown(sp.getItemInHand(hand))) {
					for (UseItemHandler h : USE_ITEM) h.onUseItem(sp, hand);
				}
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		*///? } else {
		/*net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!Compat.isClientSide(level) && player instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) player;
				if (!sp.isSpectator() && !sp.getCooldowns().isOnCooldown(sp.getItemInHand(hand).getItem())) {
					for (UseItemHandler h : USE_ITEM) h.onUseItem(sp, hand);
				}
			}
			return net.minecraft.world.InteractionResultHolder.pass(player.getItemInHand(hand));
		});
		*///? }
		//? if >=1.19.2 {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, prev, curr) -> {
			for (BiConsumer<LivingEntity, EquipmentSlot> h : EQUIPMENT_CHANGE) h.accept(entity, slot);
		});
		//? }
		net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.START_SLEEPING.register((entity, pos) -> {
			for (BiConsumer<LivingEntity, BlockPos> h : START_SLEEPING) h.accept(entity, pos);
		});
		net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
			for (BiConsumer<LivingEntity, BlockPos> h : STOP_SLEEPING) h.accept(entity, pos);
		});
		//? if >=1.19.2 {
		net.fabricmc.fabric.api.message.v1.ServerMessageEvents.CHAT_MESSAGE.register((message, sender, boundChatType) -> {
			//? if >=1.19.3 {
			fireChatMessage(message.signedContent(), sender);
			//? } else {
			/*fireChatMessage(message.signedContent().plain(), sender);
			*///? }
		});
		//? }
		//? } elif forge {
		/*wireForgeEvents();
		*///? } elif neoforge {
		/*wireNeoForgeEvents();
		*///? }
	}

	//? if forge && >=1.21.6 {
	/*private static void wireForgeEvents() {
		net.minecraftforge.event.server.ServerStartedEvent.BUS.addListener(e -> {
			for (Consumer<MinecraftServer> h : SERVER_STARTED) h.accept(e.getServer());
		});
		net.minecraftforge.event.server.ServerStoppingEvent.BUS.addListener(e -> {
			for (Consumer<MinecraftServer> h : SERVER_STOPPING) h.accept(e.getServer());
		});
		net.minecraftforge.event.server.ServerStoppedEvent.BUS.addListener(e ->
			fireServerStopped(e.getServer()));
		//? if >=1.21.10 {
		net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(e ->
			fireServerTick(e.server()));
		//? } else {
		net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(e ->
			fireServerTick(e.getServer()));
		//? }
		net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent.BUS.addListener(e -> {
			if (e.getEntity() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getEntity();
				for (Consumer<ServerPlayer> h : PLAYER_JOIN) h.accept(sp);
			}
		});
		net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(e -> {
			if (e.getEntity() instanceof ServerPlayer) {
				firePlayerDisconnect((ServerPlayer) e.getEntity());
			}
		});
		net.minecraftforge.event.entity.living.LivingDeathEvent.BUS.addListener(e -> {
			fireLivingDeath(e.getEntity(), e.getSource());
		});
		net.minecraftforge.event.entity.living.LivingHurtEvent.BUS.addListener(e -> {
			fireLivingAllowDamage(e.getEntity(), e.getSource());
		});
		net.minecraftforge.event.entity.living.LivingDamageEvent.BUS.addListener(e -> {
			if (!e.getEntity().isDeadOrDying()) {
				fireLivingAfterDamage(e.getEntity(), e.getSource());
			}
		});
		net.minecraftforge.event.entity.EntityJoinLevelEvent.BUS.addListener(e -> {
			if (e.getLevel() instanceof ServerLevel) {
				for (BiConsumer<Entity, ServerLevel> h : ENTITY_LOAD) h.accept(e.getEntity(), (ServerLevel) e.getLevel());
			}
		});
		net.minecraftforge.event.level.BlockEvent.BreakEvent.BUS.addListener(e -> {
			if (e.getLevel() instanceof Level) {
				for (BlockBreakHandler h : BLOCK_BREAK) h.onBlockBreak((Level) e.getLevel(), e.getPlayer(), e.getPos());
			}
		});
		net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock.BUS.addListener(e -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof ServerLevel) {
				for (UseBlockHandler h : USE_BLOCK) h.onUseBlock((ServerPlayer) e.getEntity(), (ServerLevel) e.getLevel(), e.getHand(), e.getHitVec());
			}
		});
		net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(e -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof ServerLevel) {
				for (UseEntityHandler h : USE_ENTITY) h.onUseEntity((ServerPlayer) e.getEntity(), (ServerLevel) e.getLevel(), e.getHand(), e.getTarget());
			}
		});
		net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem.BUS.addListener(e -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getEntity();
				if (!sp.isSpectator() && !sp.getCooldowns().isOnCooldown(sp.getItemInHand(e.getHand()))) {
					for (UseItemHandler h : USE_ITEM) h.onUseItem(sp, e.getHand());
				}
			}
		});
		net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent.BUS.addListener(e -> {
			for (BiConsumer<LivingEntity, EquipmentSlot> h : EQUIPMENT_CHANGE) h.accept(e.getEntity(), e.getSlot());
		});
		net.minecraftforge.event.ServerChatEvent.BUS.addListener(e -> {
			fireChatMessage(e.getRawText(), e.getPlayer());
		});
	}
	*///? } elif forge {
	/*private static void wireForgeEvents() {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStartedEvent e) -> {
			for (Consumer<MinecraftServer> h : SERVER_STARTED) h.accept(e.getServer());
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppingEvent e) -> {
			for (Consumer<MinecraftServer> h : SERVER_STOPPING) h.accept(e.getServer());
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) ->
			fireServerStopped(e.getServer()));
		//? if >=1.21 {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent.Post e) ->
			fireServerTick(e.getServer()));
		//? } else {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
			if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) {
				//? if >=1.19.2 {
				fireServerTick(e.getServer());
				//? } else {
				MinecraftServer srv = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
				if (srv != null) fireServerTick(srv);
				//? }
			}
		});
		//? }
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
			if (e.getEntity() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getEntity();
				for (Consumer<ServerPlayer> h : PLAYER_JOIN) h.accept(sp);
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
			if (e.getEntity() instanceof ServerPlayer) {
				firePlayerDisconnect((ServerPlayer) e.getEntity());
			}
		});
		//? if >=1.19.2 {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) ->
			fireLivingDeath(e.getEntity(), e.getSource()));
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingHurtEvent e) ->
			fireLivingAllowDamage(e.getEntity(), e.getSource()));
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDamageEvent e) -> {
			if (!e.getEntity().isDeadOrDying()) {
				fireLivingAfterDamage(e.getEntity(), e.getSource());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.EntityJoinLevelEvent e) -> {
			if (e.getLevel() instanceof ServerLevel) {
				for (BiConsumer<Entity, ServerLevel> h : ENTITY_LOAD) h.accept(e.getEntity(), (ServerLevel) e.getLevel());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.BreakEvent e) -> {
			if (e.getLevel() instanceof Level) {
				for (BlockBreakHandler h : BLOCK_BREAK) h.onBlockBreak((Level) e.getLevel(), e.getPlayer(), e.getPos());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof ServerLevel) {
				for (UseBlockHandler h : USE_BLOCK) h.onUseBlock((ServerPlayer) e.getEntity(), (ServerLevel) e.getLevel(), e.getHand(), e.getHitVec());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof ServerLevel) {
				for (UseEntityHandler h : USE_ENTITY) h.onUseEntity((ServerPlayer) e.getEntity(), (ServerLevel) e.getLevel(), e.getHand(), e.getTarget());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getEntity();
				//? if >=1.21.2 {
				boolean onCd = sp.getCooldowns().isOnCooldown(sp.getItemInHand(e.getHand()));
				//? } else {
				boolean onCd = sp.getCooldowns().isOnCooldown(sp.getItemInHand(e.getHand()).getItem());
				//? }
				if (!sp.isSpectator() && !onCd) {
					for (UseItemHandler h : USE_ITEM) h.onUseItem(sp, e.getHand());
				}
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent e) -> {
			for (BiConsumer<LivingEntity, EquipmentSlot> h : EQUIPMENT_CHANGE) h.accept(e.getEntity(), e.getSlot());
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.ServerChatEvent e) ->
			fireChatMessage(e.getRawText(), e.getPlayer()));
		//? } else {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) ->
			fireLivingDeath(e.getEntityLiving(), e.getSource()));
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingHurtEvent e) ->
			fireLivingAllowDamage(e.getEntityLiving(), e.getSource()));
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDamageEvent e) -> {
			if (!e.getEntityLiving().isDeadOrDying()) {
				fireLivingAfterDamage(e.getEntityLiving(), e.getSource());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.EntityJoinWorldEvent e) -> {
			if (e.getWorld() instanceof ServerLevel) {
				for (BiConsumer<Entity, ServerLevel> h : ENTITY_LOAD) h.accept(e.getEntity(), (ServerLevel) e.getWorld());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.world.BlockEvent.BreakEvent e) -> {
			if (e.getWorld() instanceof Level) {
				for (BlockBreakHandler h : BLOCK_BREAK) h.onBlockBreak((Level) e.getWorld(), e.getPlayer(), e.getPos());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
			if (!Compat.isClientSide(e.getWorld()) && e.getPlayer() instanceof ServerPlayer && e.getWorld() instanceof ServerLevel) {
				for (UseBlockHandler h : USE_BLOCK) h.onUseBlock((ServerPlayer) e.getPlayer(), (ServerLevel) e.getWorld(), e.getHand(), e.getHitVec());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) -> {
			if (!Compat.isClientSide(e.getWorld()) && e.getPlayer() instanceof ServerPlayer && e.getWorld() instanceof ServerLevel) {
				for (UseEntityHandler h : USE_ENTITY) h.onUseEntity((ServerPlayer) e.getPlayer(), (ServerLevel) e.getWorld(), e.getHand(), e.getTarget());
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> {
			if (!Compat.isClientSide(e.getWorld()) && e.getPlayer() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getPlayer();
				if (!sp.isSpectator() && !sp.getCooldowns().isOnCooldown(sp.getItemInHand(e.getHand()).getItem())) {
					for (UseItemHandler h : USE_ITEM) h.onUseItem(sp, e.getHand());
				}
			}
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent e) -> {
			for (BiConsumer<LivingEntity, EquipmentSlot> h : EQUIPMENT_CHANGE) h.accept(e.getEntityLiving(), e.getSlot());
		});
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.ServerChatEvent e) ->
			fireChatMessage(e.getMessage(), e.getPlayer()));
		//? }
	}
	*///? }

	//? if neoforge {
	/*private static void wireNeoForgeEvents() {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> {
			for (Consumer<MinecraftServer> h : SERVER_STARTED) h.accept(e.getServer());
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) -> {
			for (Consumer<MinecraftServer> h : SERVER_STOPPING) h.accept(e.getServer());
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) ->
			fireServerStopped(e.getServer()));
		//? if >=1.21 {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) ->
			fireServerTick(e.getServer()));
		//? } else {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ServerTickEvent e) -> {
			if (e.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
				fireServerTick(e.getServer());
			}
		});
		//? }
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
			if (e.getEntity() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getEntity();
				for (Consumer<ServerPlayer> h : PLAYER_JOIN) h.accept(sp);
			}
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
			if (e.getEntity() instanceof ServerPlayer) {
				firePlayerDisconnect((ServerPlayer) e.getEntity());
			}
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) ->
			fireLivingDeath(e.getEntity(), e.getSource()));
		//? if >=1.21 {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) ->
			fireLivingAllowDamage(e.getEntity(), e.getSource()));
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
			if (!e.getEntity().isDeadOrDying()) {
				fireLivingAfterDamage(e.getEntity(), e.getSource());
			}
		});
		//? } else {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingHurtEvent e) ->
			fireLivingAllowDamage(e.getEntity(), e.getSource()));
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent e) -> {
			if (!e.getEntity().isDeadOrDying()) {
				fireLivingAfterDamage(e.getEntity(), e.getSource());
			}
		});
		//? }
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> {
			if (e.getLevel() instanceof ServerLevel) {
				for (BiConsumer<Entity, ServerLevel> h : ENTITY_LOAD) h.accept(e.getEntity(), (ServerLevel) e.getLevel());
			}
		});
		//? if >=26.1 {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.block.BreakBlockEvent e) -> {
			if (e.getLevel() instanceof Level) {
				for (BlockBreakHandler h : BLOCK_BREAK) h.onBlockBreak((Level) e.getLevel(), e.getPlayer(), e.getPos());
			}
		});
		//? } else {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) -> {
			if (e.getLevel() instanceof Level) {
				for (BlockBreakHandler h : BLOCK_BREAK) h.onBlockBreak((Level) e.getLevel(), e.getPlayer(), e.getPos());
			}
		});
		//? }
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof ServerLevel) {
				for (UseBlockHandler h : USE_BLOCK) h.onUseBlock((ServerPlayer) e.getEntity(), (ServerLevel) e.getLevel(), e.getHand(), e.getHitVec());
			}
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract e) -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer && e.getLevel() instanceof ServerLevel) {
				for (UseEntityHandler h : USE_ENTITY) h.onUseEntity((ServerPlayer) e.getEntity(), (ServerLevel) e.getLevel(), e.getHand(), e.getTarget());
			}
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> {
			if (!Compat.isClientSide(e.getLevel()) && e.getEntity() instanceof ServerPlayer) {
				ServerPlayer sp = (ServerPlayer) e.getEntity();
				//? if >=1.21.2 {
				boolean onCd = sp.getCooldowns().isOnCooldown(sp.getItemInHand(e.getHand()));
				//? } else {
				boolean onCd = sp.getCooldowns().isOnCooldown(sp.getItemInHand(e.getHand()).getItem());
				//? }
				if (!sp.isSpectator() && !onCd) {
					for (UseItemHandler h : USE_ITEM) h.onUseItem(sp, e.getHand());
				}
			}
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent e) -> {
			for (BiConsumer<LivingEntity, EquipmentSlot> h : EQUIPMENT_CHANGE) h.accept(e.getEntity(), e.getSlot());
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.ServerChatEvent e) ->
			fireChatMessage(e.getRawText(), e.getPlayer()));
	}
	*///? }
}
