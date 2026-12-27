package dev.semisaint.unusualachievements.legacy112;

import dev.semisaint.unusualachievements.core.AchievementId;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class Network112 {
	private static SimpleNetworkWrapper CHANNEL;
	private static volatile Consumer<CardResponseMsg> clientCardHandler;
	private static volatile Consumer<UnlockNotifyMsg> clientUnlockHandler;

	private Network112() {}

	public static void setClientHandlers(Consumer<CardResponseMsg> card, Consumer<UnlockNotifyMsg> unlock) {
		clientCardHandler = card;
		clientUnlockHandler = unlock;
	}

	public static void register() {
		CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("unusualach");
		int id = 0;
		CHANNEL.registerMessage(CardRequestHandler.class, CardRequestMsg.class, id++, Side.SERVER);
		CHANNEL.registerMessage(DevForceUnlockHandler.class, DevForceUnlockMsg.class, id++, Side.SERVER);
		CHANNEL.registerMessage(SelectThemeHandler.class, SelectThemeMsg.class, id++, Side.SERVER);
		CHANNEL.registerMessage(CardResponseHandler.class, CardResponseMsg.class, id++, Side.CLIENT);
		CHANNEL.registerMessage(UnlockNotifyHandler.class, UnlockNotifyMsg.class, id++, Side.CLIENT);
	}

	public static void sendToPlayer(EntityPlayerMP player, IMessage msg) {
		if (CHANNEL != null) CHANNEL.sendTo(msg, player);
	}

	public static void sendToServer(IMessage msg) {
		if (CHANNEL != null) CHANNEL.sendToServer(msg);
	}

	public static class CardRequestMsg implements IMessage {
		public UUID targetPlayer;
		public CardRequestMsg() {}
		public CardRequestMsg(UUID targetPlayer) { this.targetPlayer = targetPlayer; }
		@Override public void fromBytes(ByteBuf buf) { targetPlayer = new PacketBuffer(buf).readUniqueId(); }
		@Override public void toBytes(ByteBuf buf) { new PacketBuffer(buf).writeUniqueId(targetPlayer); }
	}

	public static class CardRequestHandler implements IMessageHandler<CardRequestMsg, IMessage> {
		@Override public IMessage onMessage(CardRequestMsg msg, MessageContext ctx) {
			EntityPlayerMP sp = ctx.getServerHandler().player;
			sp.getServerWorld().addScheduledTask(() -> UnusualAchievements112.handleCardRequest(sp, msg.targetPlayer));
			return null;
		}
	}

	public static class DevForceUnlockMsg implements IMessage {
		public String achievementId;
		public DevForceUnlockMsg() {}
		public DevForceUnlockMsg(String achievementId) { this.achievementId = achievementId; }
		@Override public void fromBytes(ByteBuf buf) { achievementId = new PacketBuffer(buf).readString(64); }
		@Override public void toBytes(ByteBuf buf) { new PacketBuffer(buf).writeString(achievementId); }
	}

	public static class DevForceUnlockHandler implements IMessageHandler<DevForceUnlockMsg, IMessage> {
		@Override public IMessage onMessage(DevForceUnlockMsg msg, MessageContext ctx) {
			EntityPlayerMP sp = ctx.getServerHandler().player;
			sp.getServerWorld().addScheduledTask(() -> {
				if (sp.canUseCommand(2, "give")) UnusualAchievements112.unlock(sp, new AchievementId(msg.achievementId));
			});
			return null;
		}
	}

	public static class SelectThemeMsg implements IMessage {
		public String themeId;
		public SelectThemeMsg() {}
		public SelectThemeMsg(String themeId) { this.themeId = themeId; }
		@Override public void fromBytes(ByteBuf buf) { themeId = new PacketBuffer(buf).readString(64); }
		@Override public void toBytes(ByteBuf buf) { new PacketBuffer(buf).writeString(themeId); }
	}

	public static class SelectThemeHandler implements IMessageHandler<SelectThemeMsg, IMessage> {
		@Override public IMessage onMessage(SelectThemeMsg msg, MessageContext ctx) {
			EntityPlayerMP sp = ctx.getServerHandler().player;
			sp.getServerWorld().addScheduledTask(() -> UnusualAchievements112.handleSelectTheme(sp, msg.themeId));
			return null;
		}
	}

	public static class UnlockNotifyMsg implements IMessage {
		public String achievementId;
		public String secretName;
		public UnlockNotifyMsg() {}
		public UnlockNotifyMsg(String achievementId, String secretName) {
			this.achievementId = achievementId;
			this.secretName = secretName;
		}
		@Override public void fromBytes(ByteBuf buf) {
			PacketBuffer pb = new PacketBuffer(buf);
			achievementId = pb.readString(64);
			secretName = pb.readString(256);
		}
		@Override public void toBytes(ByteBuf buf) {
			PacketBuffer pb = new PacketBuffer(buf);
			pb.writeString(achievementId);
			pb.writeString(secretName);
		}
	}

	public static class UnlockNotifyHandler implements IMessageHandler<UnlockNotifyMsg, IMessage> {
		@Override public IMessage onMessage(UnlockNotifyMsg msg, MessageContext ctx) {
			Consumer<UnlockNotifyMsg> h = clientUnlockHandler;
			if (h != null) h.accept(msg);
			return null;
		}
	}

	public static class CardResponseMsg implements IMessage {
		public UUID playerId;
		public String nickname;
		public List<UnlockedEntry> unlocked;
		public int totalPlayers;
		public boolean unknownPlayer;
		public String themeId;

		public CardResponseMsg() { unlocked = new ArrayList<>(); }
		public CardResponseMsg(UUID playerId, String nickname, List<UnlockedEntry> unlocked,
		                       int totalPlayers, boolean unknownPlayer, String themeId) {
			this.playerId = playerId; this.nickname = nickname; this.unlocked = unlocked;
			this.totalPlayers = totalPlayers; this.unknownPlayer = unknownPlayer; this.themeId = themeId;
		}

		@Override public void toBytes(ByteBuf buf) {
			PacketBuffer pb = new PacketBuffer(buf);
			pb.writeUniqueId(playerId);
			pb.writeString(nickname);
			pb.writeVarInt(unlocked.size());
			for (UnlockedEntry e : unlocked) {
				pb.writeString(e.id);
				pb.writeString(e.secretName);
				pb.writeString(e.secretDescription);
				pb.writeString(e.flavorText);
				pb.writeVarLong(e.unlockedAtEpochMillis);
				pb.writeInt(e.rarityCount);
				pb.writeString(e.rarityKey);
				pb.writeVarLong(e.rarityValue);
				pb.writeBoolean(e.rarityPercentable);
			}
			pb.writeVarInt(totalPlayers);
			pb.writeBoolean(unknownPlayer);
			pb.writeString(themeId);
		}

		@Override public void fromBytes(ByteBuf buf) {
			PacketBuffer pb = new PacketBuffer(buf);
			playerId = pb.readUniqueId();
			nickname = pb.readString(128);
			int n = pb.readVarInt();
			unlocked = new ArrayList<>(Math.min(n, 256));
			for (int i = 0; i < n; i++) {
				unlocked.add(new UnlockedEntry(
					pb.readString(64), pb.readString(256), pb.readString(512), pb.readString(512),
					pb.readVarLong(), pb.readInt(), pb.readString(128), pb.readVarLong(), pb.readBoolean()));
			}
			totalPlayers = pb.readVarInt();
			unknownPlayer = pb.readBoolean();
			themeId = pb.readString(64);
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

	public static class CardResponseHandler implements IMessageHandler<CardResponseMsg, IMessage> {
		@Override public IMessage onMessage(CardResponseMsg msg, MessageContext ctx) {
			Consumer<CardResponseMsg> h = clientCardHandler;
			if (h != null) h.accept(msg);
			return null;
		}
	}
}
