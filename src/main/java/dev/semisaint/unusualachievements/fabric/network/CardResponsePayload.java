package dev.semisaint.unusualachievements.fabric.network;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

//? if >=1.21 {
public final class CardResponsePayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final Type<CardResponsePayload> TYPE =
		new Type<>(Compat.id(UnusualAchievementsMod.MOD_ID, "card_response"));
	public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, CardResponsePayload> STREAM_CODEC =
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(CardResponsePayload::writeBuf, CardResponsePayload::readBuf);

	@Override
	public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
		return TYPE;
	}
//? } elif neoforge && <=1.20.4 {
/*public final class CardResponsePayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "card_response");

	@Override
	public net.minecraft.resources.ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		writeBuf(buf);
	}
*///? } else {
/*public final class CardResponsePayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "card_response");
*///? }

	private final UUID playerId;
	private final String nickname;
	private final List<UnlockedEntry> unlocked;
	private final int totalPlayers;
	private final boolean unknownPlayer;
	private final String themeId;

	public CardResponsePayload(UUID playerId, String nickname, List<UnlockedEntry> unlocked,
	                           int totalPlayers, boolean unknownPlayer, String themeId) {
		this.playerId = playerId;
		this.nickname = nickname;
		this.unlocked = unlocked;
		this.totalPlayers = totalPlayers;
		this.unknownPlayer = unknownPlayer;
		this.themeId = themeId;
	}

	public UUID playerId() { return playerId; }
	public String nickname() { return nickname; }
	public List<UnlockedEntry> unlocked() { return unlocked; }
	public int totalPlayers() { return totalPlayers; }
	public boolean unknownPlayer() { return unknownPlayer; }
	public String themeId() { return themeId; }

	public void writeBuf(FriendlyByteBuf buf) {
		buf.writeUUID(playerId);
		buf.writeUtf(nickname);
		buf.writeVarInt(unlocked.size());
		for (UnlockedEntry entry : unlocked) {
			buf.writeUtf(entry.id);
			buf.writeUtf(entry.secretName);
			buf.writeUtf(entry.secretDescription);
			buf.writeUtf(entry.flavorText);
			buf.writeVarLong(entry.unlockedAtEpochMillis);
			buf.writeInt(entry.rarityCount);
			buf.writeUtf(entry.rarityKey);
			buf.writeVarLong(entry.rarityValue);
			buf.writeBoolean(entry.rarityPercentable);
		}
		buf.writeVarInt(totalPlayers);
		buf.writeBoolean(unknownPlayer);
		buf.writeUtf(themeId);
	}

	public static CardResponsePayload readBuf(FriendlyByteBuf buf) {
		UUID pid = buf.readUUID();
		String nick = buf.readUtf();
		int count = buf.readVarInt();
		List<UnlockedEntry> list = new ArrayList<>(Math.min(count, 256));
		for (int i = 0; i < count; i++) {
			list.add(new UnlockedEntry(
				buf.readUtf(),
				buf.readUtf(),
				buf.readUtf(),
				buf.readUtf(),
				buf.readVarLong(),
				buf.readInt(),
				buf.readUtf(),
				buf.readVarLong(),
				buf.readBoolean()
			));
		}
		int total = buf.readVarInt();
		boolean unknown = buf.readBoolean();
		String theme = buf.readUtf();
		return new CardResponsePayload(pid, nick, list, total, unknown, theme);
	}

	public static final class UnlockedEntry {
		private final String id;
		private final String secretName;
		private final String secretDescription;
		private final String flavorText;
		private final long unlockedAtEpochMillis;
		private final int rarityCount;
		private final String rarityKey;
		private final long rarityValue;
		private final boolean rarityPercentable;

		public UnlockedEntry(String id, String secretName, String secretDescription, String flavorText,
		                     long unlockedAtEpochMillis, int rarityCount, String rarityKey,
		                     long rarityValue, boolean rarityPercentable) {
			this.id = id;
			this.secretName = secretName;
			this.secretDescription = secretDescription;
			this.flavorText = flavorText;
			this.unlockedAtEpochMillis = unlockedAtEpochMillis;
			this.rarityCount = rarityCount;
			this.rarityKey = rarityKey;
			this.rarityValue = rarityValue;
			this.rarityPercentable = rarityPercentable;
		}

		public String id() { return id; }
		public String secretName() { return secretName; }
		public String secretDescription() { return secretDescription; }
		public String flavorText() { return flavorText; }
		public long unlockedAtEpochMillis() { return unlockedAtEpochMillis; }
		public int rarityCount() { return rarityCount; }
		public String rarityKey() { return rarityKey; }
		public long rarityValue() { return rarityValue; }
		public boolean rarityPercentable() { return rarityPercentable; }
	}
}
