package dev.semisaint.unusualachievements.fabric.network;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.AchievementDefinition;
import dev.semisaint.unusualachievements.core.AchievementId;
import dev.semisaint.unusualachievements.core.AchievementRegistry;
import dev.semisaint.unusualachievements.core.CardTheme;
import dev.semisaint.unusualachievements.core.LocalizedText;
import dev.semisaint.unusualachievements.core.PlayerAchievementProgress;
import dev.semisaint.unusualachievements.core.RarityInfo;
import dev.semisaint.unusualachievements.fabric.RarityTracker;
import dev.semisaint.unusualachievements.fabric.ServerLifecycleHooks;
import dev.semisaint.unusualachievements.fabric.listener.UnlockDispatcher;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.fabric.registry.RarityBasis;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class NetworkingInit {
	private static final int OWN_CARD_OPEN_THRESHOLD = 10;
	private static final Map<UUID, Integer> ownCardOpenCounts = new ConcurrentHashMap<>();
	private static final long CARD_REQUEST_MIN_INTERVAL_TICKS = 10;
	private static final Map<UUID, Long> lastCardRequestTick = new ConcurrentHashMap<>();

	private static final Guard.Site CARD_REQUEST_SITE = new Guard.Site("card request receiver");
	private static final Guard.Site DEV_FORCE_UNLOCK_SITE = new Guard.Site("dev force-unlock receiver");
	private static final Guard.Site SELECT_THEME_SITE = new Guard.Site("card theme receiver");
	private static final Guard.Site CARD_DISCONNECT_SITE = new Guard.Site("card request disconnect cleanup");

	private static volatile Consumer<CardResponsePayload> clientCardResponseHandler;
	private static volatile Consumer<UnlockNotifyPayload> clientUnlockNotifyHandler;

	//? if forge {
	/*private static final String PROTOCOL = "1";
	//? if >=1.20.4 {
	private static net.minecraftforge.network.SimpleChannel FORGE_CHANNEL;
	//? } else {
	private static net.minecraftforge.network.simple.SimpleChannel FORGE_CHANNEL;
	//? }
	*///? }

	private NetworkingInit() {
	}

	public static void setClientHandlers(Consumer<CardResponsePayload> cardHandler,
	                                     Consumer<UnlockNotifyPayload> unlockHandler) {
		clientCardResponseHandler = cardHandler;
		clientUnlockNotifyHandler = unlockHandler;
	}

	public static void dispatchClientCardResponse(CardResponsePayload payload) {
		Consumer<CardResponsePayload> h = clientCardResponseHandler;
		if (h != null) h.accept(payload);
	}

	public static void dispatchClientUnlockNotify(UnlockNotifyPayload payload) {
		Consumer<UnlockNotifyPayload> h = clientUnlockNotifyHandler;
		if (h != null) h.accept(payload);
	}

	public static void registerCommon() {
		//? if fabric && >=1.21 {
		Compat.registerServerbound(CardRequestPayload.TYPE, CardRequestPayload.STREAM_CODEC);
		Compat.registerServerbound(DevForceUnlockPayload.TYPE, DevForceUnlockPayload.STREAM_CODEC);
		Compat.registerServerbound(SelectThemePayload.TYPE, SelectThemePayload.STREAM_CODEC);
		Compat.registerClientbound(CardResponsePayload.TYPE, CardResponsePayload.STREAM_CODEC);
		Compat.registerClientbound(UnlockNotifyPayload.TYPE, UnlockNotifyPayload.STREAM_CODEC);
		//? } elif forge {
		/*registerForgeChannel();
		*///? }
	}

	//? if forge {
	/*private static void registerForgeChannel() {
		//? if >=1.20.4 {
		FORGE_CHANNEL = net.minecraftforge.network.ChannelBuilder
			.named(Compat.id(UnusualAchievementsMod.MOD_ID, "main"))
			.networkProtocolVersion(1)
			.optional()
			.simpleChannel();
		int id = 0;
		FORGE_CHANNEL.messageBuilder(CardRequestPayload.class, id++)
			.encoder(CardRequestPayload::writeBuf)
			.decoder(CardRequestPayload::readBuf)
			.consumerMainThread((pkt, ctx) -> {
				ServerPlayer sp = ctx.getSender();
				if (sp != null) handleCardRequest(sp, pkt);
			}).add();
		FORGE_CHANNEL.messageBuilder(DevForceUnlockPayload.class, id++)
			.encoder(DevForceUnlockPayload::writeBuf)
			.decoder(DevForceUnlockPayload::readBuf)
			.consumerMainThread((pkt, ctx) -> {
				ServerPlayer sp = ctx.getSender();
				if (sp != null) handleDevForceUnlock(sp, pkt);
			}).add();
		FORGE_CHANNEL.messageBuilder(SelectThemePayload.class, id++)
			.encoder(SelectThemePayload::writeBuf)
			.decoder(SelectThemePayload::readBuf)
			.consumerMainThread((pkt, ctx) -> {
				ServerPlayer sp = ctx.getSender();
				if (sp != null) handleSelectTheme(sp, pkt);
			}).add();
		FORGE_CHANNEL.messageBuilder(CardResponsePayload.class, id++)
			.encoder(CardResponsePayload::writeBuf)
			.decoder(CardResponsePayload::readBuf)
			.consumerMainThread((pkt, ctx) -> dispatchClientCardResponse(pkt)).add();
		FORGE_CHANNEL.messageBuilder(UnlockNotifyPayload.class, id++)
			.encoder(UnlockNotifyPayload::writeBuf)
			.decoder(UnlockNotifyPayload::readBuf)
			.consumerMainThread((pkt, ctx) -> dispatchClientUnlockNotify(pkt)).add();
		//? } elif >=1.20.1 {
		FORGE_CHANNEL = net.minecraftforge.network.NetworkRegistry.newSimpleChannel(
			Compat.id(UnusualAchievementsMod.MOD_ID, "main"),
			() -> PROTOCOL,
			v -> PROTOCOL.equals(v) || net.minecraftforge.network.NetworkRegistry.ABSENT.equals(v) || net.minecraftforge.network.NetworkRegistry.ACCEPTVANILLA.equals(v),
			v -> PROTOCOL.equals(v) || net.minecraftforge.network.NetworkRegistry.ABSENT.equals(v) || net.minecraftforge.network.NetworkRegistry.ACCEPTVANILLA.equals(v)
		);
		int id = 0;
		FORGE_CHANNEL.messageBuilder(CardRequestPayload.class, id++)
			.encoder(CardRequestPayload::writeBuf)
			.decoder(CardRequestPayload::readBuf)
			.consumerMainThread((pkt, ctxSup) -> {
				ServerPlayer sp = ctxSup.get().getSender();
				if (sp != null) handleCardRequest(sp, pkt);
			}).add();
		FORGE_CHANNEL.messageBuilder(DevForceUnlockPayload.class, id++)
			.encoder(DevForceUnlockPayload::writeBuf)
			.decoder(DevForceUnlockPayload::readBuf)
			.consumerMainThread((pkt, ctxSup) -> {
				ServerPlayer sp = ctxSup.get().getSender();
				if (sp != null) handleDevForceUnlock(sp, pkt);
			}).add();
		FORGE_CHANNEL.messageBuilder(SelectThemePayload.class, id++)
			.encoder(SelectThemePayload::writeBuf)
			.decoder(SelectThemePayload::readBuf)
			.consumerMainThread((pkt, ctxSup) -> {
				ServerPlayer sp = ctxSup.get().getSender();
				if (sp != null) handleSelectTheme(sp, pkt);
			}).add();
		FORGE_CHANNEL.messageBuilder(CardResponsePayload.class, id++)
			.encoder(CardResponsePayload::writeBuf)
			.decoder(CardResponsePayload::readBuf)
			.consumerMainThread((pkt, ctxSup) -> dispatchClientCardResponse(pkt)).add();
		FORGE_CHANNEL.messageBuilder(UnlockNotifyPayload.class, id++)
			.encoder(UnlockNotifyPayload::writeBuf)
			.decoder(UnlockNotifyPayload::readBuf)
			.consumerMainThread((pkt, ctxSup) -> dispatchClientUnlockNotify(pkt)).add();
		//? } else {
		FORGE_CHANNEL = net.minecraftforge.network.NetworkRegistry.newSimpleChannel(
			Compat.id(UnusualAchievementsMod.MOD_ID, "main"),
			() -> PROTOCOL,
			v -> PROTOCOL.equals(v) || net.minecraftforge.network.NetworkRegistry.ABSENT.equals(v) || net.minecraftforge.network.NetworkRegistry.ACCEPTVANILLA.equals(v),
			v -> PROTOCOL.equals(v) || net.minecraftforge.network.NetworkRegistry.ABSENT.equals(v) || net.minecraftforge.network.NetworkRegistry.ACCEPTVANILLA.equals(v)
		);
		int id = 0;
		FORGE_CHANNEL.messageBuilder(CardRequestPayload.class, id++)
			.encoder(CardRequestPayload::writeBuf)
			.decoder(CardRequestPayload::readBuf)
			.consumer((pkt, ctxSup) -> {
				net.minecraftforge.network.NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					ServerPlayer sp = ctx.getSender();
					if (sp != null) handleCardRequest(sp, pkt);
				});
				ctx.setPacketHandled(true);
			}).add();
		FORGE_CHANNEL.messageBuilder(DevForceUnlockPayload.class, id++)
			.encoder(DevForceUnlockPayload::writeBuf)
			.decoder(DevForceUnlockPayload::readBuf)
			.consumer((pkt, ctxSup) -> {
				net.minecraftforge.network.NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					ServerPlayer sp = ctx.getSender();
					if (sp != null) handleDevForceUnlock(sp, pkt);
				});
				ctx.setPacketHandled(true);
			}).add();
		FORGE_CHANNEL.messageBuilder(SelectThemePayload.class, id++)
			.encoder(SelectThemePayload::writeBuf)
			.decoder(SelectThemePayload::readBuf)
			.consumer((pkt, ctxSup) -> {
				net.minecraftforge.network.NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					ServerPlayer sp = ctx.getSender();
					if (sp != null) handleSelectTheme(sp, pkt);
				});
				ctx.setPacketHandled(true);
			}).add();
		FORGE_CHANNEL.messageBuilder(CardResponsePayload.class, id++)
			.encoder(CardResponsePayload::writeBuf)
			.decoder(CardResponsePayload::readBuf)
			.consumer((pkt, ctxSup) -> {
				net.minecraftforge.network.NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> dispatchClientCardResponse(pkt));
				ctx.setPacketHandled(true);
			}).add();
		FORGE_CHANNEL.messageBuilder(UnlockNotifyPayload.class, id++)
			.encoder(UnlockNotifyPayload::writeBuf)
			.decoder(UnlockNotifyPayload::readBuf)
			.consumer((pkt, ctxSup) -> {
				net.minecraftforge.network.NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> dispatchClientUnlockNotify(pkt));
				ctx.setPacketHandled(true);
			}).add();
		//? }
	}
	*///? }

	//? if neoforge {
	/*public static void registerNeoForge(net.neoforged.bus.api.IEventBus modBus) {
		//? if >=1.21 {
		modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> {
			net.neoforged.neoforge.network.registration.PayloadRegistrar reg = event.registrar("1").optional();
			reg.playToServer(CardRequestPayload.TYPE, CardRequestPayload.STREAM_CODEC, (pkt, ctx) ->
				ctx.enqueueWork(() -> {
					if (ctx.player() instanceof ServerPlayer) handleCardRequest((ServerPlayer) ctx.player(), pkt);
				}));
			reg.playToServer(DevForceUnlockPayload.TYPE, DevForceUnlockPayload.STREAM_CODEC, (pkt, ctx) ->
				ctx.enqueueWork(() -> {
					if (ctx.player() instanceof ServerPlayer) handleDevForceUnlock((ServerPlayer) ctx.player(), pkt);
				}));
			reg.playToServer(SelectThemePayload.TYPE, SelectThemePayload.STREAM_CODEC, (pkt, ctx) ->
				ctx.enqueueWork(() -> {
					if (ctx.player() instanceof ServerPlayer) handleSelectTheme((ServerPlayer) ctx.player(), pkt);
				}));
			reg.playToClient(CardResponsePayload.TYPE, CardResponsePayload.STREAM_CODEC, (pkt, ctx) ->
				ctx.enqueueWork(() -> dispatchClientCardResponse(pkt)));
			reg.playToClient(UnlockNotifyPayload.TYPE, UnlockNotifyPayload.STREAM_CODEC, (pkt, ctx) ->
				ctx.enqueueWork(() -> dispatchClientUnlockNotify(pkt)));
		});
		//? } else {
		modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent event) -> {
			net.neoforged.neoforge.network.registration.IPayloadRegistrar reg = event.registrar(UnusualAchievementsMod.MOD_ID).versioned("1").optional();
			reg.play(CardRequestPayload.ID, CardRequestPayload::readBuf, h -> h.server((pkt, ctx) ->
				ctx.workHandler().execute(() -> ctx.player().ifPresent(p -> {
					if (p instanceof ServerPlayer) handleCardRequest((ServerPlayer) p, pkt);
				}))));
			reg.play(DevForceUnlockPayload.ID, DevForceUnlockPayload::readBuf, h -> h.server((pkt, ctx) ->
				ctx.workHandler().execute(() -> ctx.player().ifPresent(p -> {
					if (p instanceof ServerPlayer) handleDevForceUnlock((ServerPlayer) p, pkt);
				}))));
			reg.play(SelectThemePayload.ID, SelectThemePayload::readBuf, h -> h.server((pkt, ctx) ->
				ctx.workHandler().execute(() -> ctx.player().ifPresent(p -> {
					if (p instanceof ServerPlayer) handleSelectTheme((ServerPlayer) p, pkt);
				}))));
			reg.play(CardResponsePayload.ID, CardResponsePayload::readBuf, h -> h.client((pkt, ctx) ->
				ctx.workHandler().execute(() -> dispatchClientCardResponse(pkt))));
			reg.play(UnlockNotifyPayload.ID, UnlockNotifyPayload::readBuf, h -> h.client((pkt, ctx) ->
				ctx.workHandler().execute(() -> dispatchClientUnlockNotify(pkt))));
		});
		//? }
	}
	*///? }

	public static void registerServer() {
		//? if fabric && >=1.21 {
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(CardRequestPayload.TYPE,
			(payload, context) -> handleCardRequest(context.player(), payload));
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(DevForceUnlockPayload.TYPE,
			(payload, context) -> handleDevForceUnlock(context.player(), payload));
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(SelectThemePayload.TYPE,
			(payload, context) -> handleSelectTheme(context.player(), payload));
		//? } elif fabric {
		/*net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(CardRequestPayload.ID,
			(server, player, handler, buf, sender) -> {
				CardRequestPayload pkt = CardRequestPayload.readBuf(buf);
				server.execute(() -> handleCardRequest(player, pkt));
			});
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(DevForceUnlockPayload.ID,
			(server, player, handler, buf, sender) -> {
				DevForceUnlockPayload pkt = DevForceUnlockPayload.readBuf(buf);
				server.execute(() -> handleDevForceUnlock(player, pkt));
			});
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(SelectThemePayload.ID,
			(server, player, handler, buf, sender) -> {
				SelectThemePayload pkt = SelectThemePayload.readBuf(buf);
				server.execute(() -> handleSelectTheme(player, pkt));
			});
		*///? }

		PlatformEvents.onPlayerDisconnect(player -> Guard.run(CARD_DISCONNECT_SITE, () -> {
			if (player != null) {
				ownCardOpenCounts.remove(player.getUUID());
				lastCardRequestTick.remove(player.getUUID());
			}
		}));
	}

	// ---- Outgoing S2C helpers ----

	public static void sendCardResponse(ServerPlayer player, CardResponsePayload payload) {
		//? if fabric && >=1.21 {
		if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, CardResponsePayload.TYPE)) {
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, payload);
		}
		//? } elif fabric {
		/*if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, CardResponsePayload.ID)) {
			net.minecraft.network.FriendlyByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
			payload.writeBuf(buf);
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, CardResponsePayload.ID, buf);
		}
		*///? } elif forge && >=1.20.4 {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(payload, net.minecraftforge.network.PacketDistributor.PLAYER.with(player));
		}
		*///? } elif forge {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), payload);
		}
		*///? } elif neoforge && >=1.21 {
		/*if (player.connection.hasChannel(CardResponsePayload.TYPE)) {
			net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, payload);
		}
		*///? } elif neoforge {
		/*if (player.connection.isConnected(CardResponsePayload.ID)) {
			net.neoforged.neoforge.network.PacketDistributor.PLAYER.with(player).send(payload);
		}
		*///? }
	}

	public static void sendUnlockNotify(ServerPlayer player, UnlockNotifyPayload payload) {
		//? if fabric && >=1.21 {
		if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, UnlockNotifyPayload.TYPE)) {
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, payload);
		}
		//? } elif fabric {
		/*if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, UnlockNotifyPayload.ID)) {
			net.minecraft.network.FriendlyByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
			payload.writeBuf(buf);
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, UnlockNotifyPayload.ID, buf);
		}
		*///? } elif forge && >=1.20.4 {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(payload, net.minecraftforge.network.PacketDistributor.PLAYER.with(player));
		}
		*///? } elif forge {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), payload);
		}
		*///? } elif neoforge && >=1.21 {
		/*if (player.connection.hasChannel(UnlockNotifyPayload.TYPE)) {
			net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, payload);
		}
		*///? } elif neoforge {
		/*if (player.connection.isConnected(UnlockNotifyPayload.ID)) {
			net.neoforged.neoforge.network.PacketDistributor.PLAYER.with(player).send(payload);
		}
		*///? }
	}

	// ---- Outgoing C2S helpers (called from client classes only) ----

	public static void sendToServerCardRequest(CardRequestPayload payload) {
		//? if fabric && >=1.21 {
		if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(CardRequestPayload.TYPE)) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
		}
		//? } elif fabric {
		/*if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(CardRequestPayload.ID)) {
			net.minecraft.network.FriendlyByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
			payload.writeBuf(buf);
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(CardRequestPayload.ID, buf);
		}
		*///? } elif forge && >=1.20.4 {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(payload, net.minecraftforge.network.PacketDistributor.SERVER.noArg());
		}
		*///? } elif forge {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.sendToServer(payload);
		}
		*///? } elif neoforge && >=1.21.6 {
		/*net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
		*///? } elif neoforge && >=1.21 {
		/*net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
		*///? } elif neoforge {
		/*net.neoforged.neoforge.network.PacketDistributor.SERVER.noArg().send(payload);
		*///? }
	}

	public static void sendToServerDevForceUnlock(DevForceUnlockPayload payload) {
		//? if fabric && >=1.21 {
		if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(DevForceUnlockPayload.TYPE)) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
		}
		//? } elif fabric {
		/*if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(DevForceUnlockPayload.ID)) {
			net.minecraft.network.FriendlyByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
			payload.writeBuf(buf);
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(DevForceUnlockPayload.ID, buf);
		}
		*///? } elif forge && >=1.20.4 {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(payload, net.minecraftforge.network.PacketDistributor.SERVER.noArg());
		}
		*///? } elif forge {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.sendToServer(payload);
		}
		*///? } elif neoforge && >=1.21.6 {
		/*net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
		*///? } elif neoforge && >=1.21 {
		/*net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
		*///? } elif neoforge {
		/*net.neoforged.neoforge.network.PacketDistributor.SERVER.noArg().send(payload);
		*///? }
	}

	public static void sendToServerSelectTheme(SelectThemePayload payload) {
		//? if fabric && >=1.21 {
		if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(SelectThemePayload.TYPE)) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
		}
		//? } elif fabric {
		/*if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(SelectThemePayload.ID)) {
			net.minecraft.network.FriendlyByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
			payload.writeBuf(buf);
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(SelectThemePayload.ID, buf);
		}
		*///? } elif forge && >=1.20.4 {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.send(payload, net.minecraftforge.network.PacketDistributor.SERVER.noArg());
		}
		*///? } elif forge {
		/*if (FORGE_CHANNEL != null) {
			FORGE_CHANNEL.sendToServer(payload);
		}
		*///? } elif neoforge && >=1.21.6 {
		/*net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
		*///? } elif neoforge && >=1.21 {
		/*net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
		*///? } elif neoforge {
		/*net.neoforged.neoforge.network.PacketDistributor.SERVER.noArg().send(payload);
		*///? }
	}

	// ---- Shared Server Handlers ----

	private static void handleCardRequest(ServerPlayer requester, CardRequestPayload payload) {
		Guard.run(CARD_REQUEST_SITE, () -> {
			if (!ServerLifecycleHooks.ready() || !acceptCardRequest(requester)) {
				return;
			}
			boolean self = payload.targetPlayer().equals(requester.getUUID());
			CardResponsePayload response = buildResponse(requester, payload.targetPlayer());
			if (self) {
				trackOwnCardOpen(requester);
			} else if (!response.unknownPlayer() && response.unlocked().isEmpty()) {
				UnlockDispatcher.unlock(requester, AchievementDefinitions.NOTHING_TO_SEE);
			}
			sendCardResponse(requester, response);
		});
	}

	private static void handleDevForceUnlock(ServerPlayer requester, DevForceUnlockPayload payload) {
		Guard.run(DEV_FORCE_UNLOCK_SITE, () -> {
			if (!Compat.isGamemaster(requester) || !ServerLifecycleHooks.ready()) {
				return;
			}
			UnlockDispatcher.unlock(requester, new AchievementId(payload.achievementId()));
		});
	}

	private static void handleSelectTheme(ServerPlayer player, SelectThemePayload payload) {
		Guard.run(SELECT_THEME_SITE, () -> {
			if (!ServerLifecycleHooks.ready()) {
				return;
			}
			PlayerAchievementProgress progress = ServerLifecycleHooks.dataManager().get(player.getUUID());
			if (progress == null || !canEquip(progress, payload.themeId())) {
				return;
			}
			progress.selectTheme(payload.themeId());
			ServerLifecycleHooks.dataManager().markDirty(player.getUUID());
		});
	}

	private static boolean acceptCardRequest(ServerPlayer requester) {
		MinecraftServer server = Compat.level(requester).getServer();
		if (server == null) {
			return false;
		}
		long now = server.getTickCount();
		Long previous = lastCardRequestTick.put(requester.getUUID(), now);
		return previous == null || now - previous >= CARD_REQUEST_MIN_INTERVAL_TICKS || now < previous;
	}

	private static boolean canEquip(PlayerAchievementProgress progress, String themeId) {
		if (CardTheme.NONE.equals(themeId)) {
			return true;
		}
		return CardTheme.byId(themeId)
			.map(theme -> progress.isUnlocked(theme.requiredAchievement()))
			.orElse(false);
	}

	private static void trackOwnCardOpen(ServerPlayer player) {
		int count = ownCardOpenCounts.merge(player.getUUID(), 1, Integer::sum);
		if (count >= OWN_CARD_OPEN_THRESHOLD) {
			UnlockDispatcher.unlock(player, AchievementDefinitions.FOURTH_WALL);
		}
	}

	private static CardResponsePayload buildResponse(ServerPlayer requester, UUID targetId) {
		boolean self = targetId.equals(requester.getUUID());
		PlayerAchievementProgress progress = ServerLifecycleHooks.dataManager().get(targetId);

		if (progress == null) {
			return new CardResponsePayload(targetId, "", Collections.<CardResponsePayload.UnlockedEntry>emptyList(), 0, true, CardTheme.NONE);
		}

		String locale = Compat.playerLanguage(requester);
		RarityTracker rarity = ServerLifecycleHooks.rarityTracker();
		ServerPlayer target = self ? requester : onlinePlayer(requester, targetId);
		List<CardResponsePayload.UnlockedEntry> entries = new ArrayList<>();
		for (Map.Entry<AchievementId, Long> unlocked : progress.unlockedAtEpochMillis().entrySet()) {
			AchievementDefinition definition = AchievementRegistry.get(unlocked.getKey()).orElse(null);
			if (definition == null) {
				continue;
			}
			LocalizedText text = definition.textFor(locale);
			RarityInfo rarityInfo = rarity.rarityFor(unlocked.getKey());
			RarityBasis basis = target == null ? null : RarityBasis.forAchievement(unlocked.getKey());
			long basisValue = basis == null ? 0L : basis.valueFor(target);
			boolean usable = basis != null && basisValue >= 2;
			entries.add(new CardResponsePayload.UnlockedEntry(
				unlocked.getKey().path(),
				text.name(),
				text.description(),
				text.flavor(),
				unlocked.getValue(),
				rarityInfo.unlockedCount(),
				usable ? basis.translationKey() : "",
				usable ? basisValue : 0L,
				usable && basis.percentable()
			));
		}

		String nickname = self ? requester.getScoreboardName() : resolveNickname(requester, targetId);
		return new CardResponsePayload(targetId, nickname, entries, rarity.totalPlayers(), false, progress.selectedThemeId());
	}

	private static String resolveNickname(ServerPlayer requester, UUID targetId) {
		ServerPlayer target = onlinePlayer(requester, targetId);
		return target != null ? target.getScoreboardName() : "";
	}

	private static ServerPlayer onlinePlayer(ServerPlayer requester, UUID targetId) {
		MinecraftServer server = Compat.level(requester).getServer();
		return server == null ? null : server.getPlayerList().getPlayer(targetId);
	}
}
