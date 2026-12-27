package dev.semisaint.unusualachievements.fabric.network;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;

//? if >=1.21 {
public final class UnlockNotifyPayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final Type<UnlockNotifyPayload> TYPE =
		new Type<>(Compat.id(UnusualAchievementsMod.MOD_ID, "unlock_notify"));
	public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, UnlockNotifyPayload> STREAM_CODEC =
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(UnlockNotifyPayload::writeBuf, UnlockNotifyPayload::readBuf);

	@Override
	public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
		return TYPE;
	}
//? } elif neoforge && <=1.20.4 {
/*public final class UnlockNotifyPayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "unlock_notify");

	@Override
	public net.minecraft.resources.ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		writeBuf(buf);
	}
*///? } else {
/*public final class UnlockNotifyPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "unlock_notify");
*///? }

	private final String achievementId;
	private final String secretName;

	public UnlockNotifyPayload(String achievementId, String secretName) {
		this.achievementId = achievementId;
		this.secretName = secretName;
	}

	public String achievementId() {
		return achievementId;
	}

	public String secretName() {
		return secretName;
	}

	public void writeBuf(FriendlyByteBuf buf) {
		buf.writeUtf(achievementId);
		buf.writeUtf(secretName);
	}

	public static UnlockNotifyPayload readBuf(FriendlyByteBuf buf) {
		return new UnlockNotifyPayload(buf.readUtf(), buf.readUtf());
	}
}
