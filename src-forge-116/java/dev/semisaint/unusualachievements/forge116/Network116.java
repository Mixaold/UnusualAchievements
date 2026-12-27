package dev.semisaint.unusualachievements.forge116;

import dev.semisaint.unusualachievements.core.AchievementId;
import dev.semisaint.unusualachievements.core.CardTheme;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class Network116 {
	private static final String PROTOCOL = "1";
	private static SimpleChannel CHANNEL;

	private static volatile Consumer<CardResponsePkt> clientCardHandler;
	private static volatile Consumer<UnlockNotifyPkt> clientUnlockHandler;

	private Network116() {}

	public static void setClientHandlers(Consumer<CardResponsePkt> c, Consumer<UnlockNotifyPkt> u) {
		clientCardHandler = c;
		clientUnlockHandler = u;
	}

	public static void register() {
		CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation("unusualachievements", "main"),
			() -> PROTOCOL,
			v -> PROTOCOL.equals(v) || NetworkRegistry.ABSENT.equals(v) || NetworkRegistry.ACCEPTVANILLA.equals(v),
			v -> PROTOCOL.equals(v) || NetworkRegistry.ABSENT.equals(v) || NetworkRegistry.ACCEPTVANILLA.equals(v)
		);
		int id = 0;
		CHANNEL.messageBuilder(CardRequestPkt.class, id++)
			.encoder((p, b) -> b.writeUUID(p.targetPlayer))
			.decoder(b -> new CardRequestPkt(b.readUUID()))
			.consumer((p, ctxSup) -> {
				NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					ServerPlayerEntity sp = ctx.getSender();
					if (sp != null) UnusualAchievementsForge116.handleCardRequest(sp, p.targetPlayer);
				});
				ctx.setPacketHandled(true);
			}).add();
		CHANNEL.messageBuilder(DevForceUnlockPkt.class, id++)
			.encoder((p, b) -> b.writeUtf(p.achievementId, 64))
			.decoder(b -> new DevForceUnlockPkt(b.readUtf(64)))
			.consumer((p, ctxSup) -> {
				NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					ServerPlayerEntity sp = ctx.getSender();
					if (sp != null && sp.hasPermissions(2)) {
						UnusualAchievementsForge116.unlock(sp, new AchievementId(p.achievementId));
					}
				});
				ctx.setPacketHandled(true);
			}).add();
		CHANNEL.messageBuilder(SelectThemePkt.class, id++)
			.encoder((p, b) -> b.writeUtf(p.themeId, 64))
			.decoder(b -> new SelectThemePkt(b.readUtf(64)))
			.consumer((p, ctxSup) -> {
				NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					ServerPlayerEntity sp = ctx.getSender();
					if (sp != null) UnusualAchievementsForge116.handleSelectTheme(sp, p.themeId);
				});
				ctx.setPacketHandled(true);
			}).add();
		CHANNEL.messageBuilder(CardResponsePkt.class, id++)
			.encoder(CardResponsePkt::write)
			.decoder(CardResponsePkt::read)
			.consumer((p, ctxSup) -> {
				NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					Consumer<CardResponsePkt> h = clientCardHandler;
					if (h != null) h.accept(p);
				});
				ctx.setPacketHandled(true);
			}).add();
		CHANNEL.messageBuilder(UnlockNotifyPkt.class, id++)
			.encoder((p, b) -> { b.writeUtf(p.achievementId); b.writeUtf(p.secretName); })
			.decoder(b -> new UnlockNotifyPkt(b.readUtf(), b.readUtf()))
			.consumer((p, ctxSup) -> {
				NetworkEvent.Context ctx = ctxSup.get();
				ctx.enqueueWork(() -> {
					Consumer<UnlockNotifyPkt> h = clientUnlockHandler;
					if (h != null) h.accept(p);
				});
				ctx.setPacketHandled(true);
			}).add();
	}

	public static void sendToPlayer(ServerPlayerEntity player, Object pkt) {
		if (CHANNEL != null) {
			CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), pkt);
		}
	}

	public static void sendToServer(Object pkt) {
		if (CHANNEL != null) {
			CHANNEL.sendToServer(pkt);
		}
	}

	public static final class CardRequestPkt {
		public final UUID targetPlayer;
		public CardRequestPkt(UUID targetPlayer) { this.targetPlayer = targetPlayer; }
	}

	public static final class DevForceUnlockPkt {
		public final String achievementId;
		public DevForceUnlockPkt(String achievementId) { this.achievementId = achievementId; }
	}

	public static final class SelectThemePkt {
		public final String themeId;
		public SelectThemePkt(String themeId) { this.themeId = themeId; }
	}

	public static final class UnlockNotifyPkt {
		public final String achievementId;
		public final String secretName;
		public UnlockNotifyPkt(String achievementId, String secretName) {
			this.achievementId = achievementId;
			this.secretName = secretName;
		}
	}

	public static final class CardResponsePkt {
		public final UUID playerId;
		public final String nickname;
		public final List<UnlockedEntry> unlocked;
		public final int totalPlayers;
		public final boolean unknownPlayer;
		public final String themeId;

		public CardResponsePkt(UUID playerId, String nickname, List<UnlockedEntry> unlocked,
		                       int totalPlayers, boolean unknownPlayer, String themeId) {
			this.playerId = playerId;
			this.nickname = nickname;
			this.unlocked = unlocked;
			this.totalPlayers = totalPlayers;
			this.unknownPlayer = unknownPlayer;
			this.themeId = themeId;
		}

		public void write(PacketBuffer buf) {
			buf.writeUUID(playerId);
			buf.writeUtf(nickname);
			buf.writeVarInt(unlocked.size());
			for (UnlockedEntry e : unlocked) {
				buf.writeUtf(e.id);
				buf.writeUtf(e.secretName);
				buf.writeUtf(e.secretDescription);
				buf.writeUtf(e.flavorText);
				buf.writeVarLong(e.unlockedAtEpochMillis);
				buf.writeInt(e.rarityCount);
				buf.writeUtf(e.rarityKey);
				buf.writeVarLong(e.rarityValue);
				buf.writeBoolean(e.rarityPercentable);
			}
			buf.writeVarInt(totalPlayers);
			buf.writeBoolean(unknownPlayer);
			buf.writeUtf(themeId);
		}

		public static CardResponsePkt read(PacketBuffer buf) {
			UUID pid = buf.readUUID();
			String nick = buf.readUtf();
			int n = buf.readVarInt();
			List<UnlockedEntry> list = new ArrayList<>(Math.min(n, 256));
			for (int i = 0; i < n; i++) {
				list.add(new UnlockedEntry(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
					buf.readVarLong(), buf.readInt(), buf.readUtf(), buf.readVarLong(), buf.readBoolean()));
			}
			int total = buf.readVarInt();
			boolean unknown = buf.readBoolean();
			String theme = buf.readUtf();
			return new CardResponsePkt(pid, nick, list, total, unknown, theme);
		}

		public static final class UnlockedEntry {
			public final String id, secretName, secretDescription, flavorText, rarityKey;
			public final long unlockedAtEpochMillis, rarityValue;
			public final int rarityCount;
			public final boolean rarityPercentable;
			public UnlockedEntry(String id, String secretName, String secretDescription, String flavorText,
			                     long unlockedAtEpochMillis, int rarityCount, String rarityKey,
			                     long rarityValue, boolean rarityPercentable) {
				this.id = id; this.secretName = secretName; this.secretDescription = secretDescription;
				this.flavorText = flavorText; this.unlockedAtEpochMillis = unlockedAtEpochMillis;
				this.rarityCount = rarityCount; this.rarityKey = rarityKey;
				this.rarityValue = rarityValue; this.rarityPercentable = rarityPercentable;
			}
		}
	}
}
