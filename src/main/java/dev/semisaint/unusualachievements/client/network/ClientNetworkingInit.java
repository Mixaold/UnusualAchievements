package dev.semisaint.unusualachievements.client.network;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.client.config.ModConfigManager;
import dev.semisaint.unusualachievements.client.overlay.UnlockOverlayState;
import dev.semisaint.unusualachievements.client.screen.AchievementCardScreen;
import dev.semisaint.unusualachievements.fabric.network.CardResponsePayload;
import dev.semisaint.unusualachievements.fabric.network.NetworkingInit;
import dev.semisaint.unusualachievements.fabric.network.UnlockNotifyPayload;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.client.Minecraft;

public final class ClientNetworkingInit {
	private static final Guard.Site CARD_RESPONSE_SITE = new Guard.Site("card response receiver");
	private static final Guard.Site UNLOCK_NOTIFY_SITE = new Guard.Site("unlock notify receiver");
	private static final Guard.Site DISCONNECT_SITE = new Guard.Site("client disconnect");

	private ClientNetworkingInit() {
	}

	public static void handleCardResponse(CardResponsePayload payload) {
		Guard.run(CARD_RESPONSE_SITE, () -> {
			Minecraft mc = Minecraft.getInstance();
			ClientCompat.setScreen(mc, new AchievementCardScreen(payload));
		});
	}

	public static void handleUnlockNotify(UnlockNotifyPayload payload) {
		Guard.run(UNLOCK_NOTIFY_SITE, () -> {
			UnlockOverlayState.markUnseenUnlock(!ModConfigManager.get().seenOpenCardHint);
			ClientCompat.playBellChime(Minecraft.getInstance(), 1.0f, 0.35f);
		});
	}

	public static void handleDisconnect() {
		Guard.run(DISCONNECT_SITE, UnlockOverlayState::clear);
	}

	public static void register() {
		NetworkingInit.setClientHandlers(ClientNetworkingInit::handleCardResponse, ClientNetworkingInit::handleUnlockNotify);

		//? if fabric && >=1.21 {
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(CardResponsePayload.TYPE,
			(payload, context) -> handleCardResponse(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(UnlockNotifyPayload.TYPE,
			(payload, context) -> handleUnlockNotify(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			handleDisconnect());
		//? } elif fabric {
		/*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(CardResponsePayload.ID,
			(client, handler, buf, sender) -> {
				CardResponsePayload pkt = CardResponsePayload.readBuf(buf);
				client.execute(() -> handleCardResponse(pkt));
			});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(UnlockNotifyPayload.ID,
			(client, handler, buf, sender) -> {
				UnlockNotifyPayload pkt = UnlockNotifyPayload.readBuf(buf);
				client.execute(() -> handleUnlockNotify(pkt));
			});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			handleDisconnect());
		*///? }
	}
}
