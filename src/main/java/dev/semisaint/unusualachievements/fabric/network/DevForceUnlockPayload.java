package dev.semisaint.unusualachievements.fabric.network;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;

//? if >=1.21 {
public final class DevForceUnlockPayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final Type<DevForceUnlockPayload> TYPE =
		new Type<>(Compat.id(UnusualAchievementsMod.MOD_ID, "dev_force_unlock"));
	public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, DevForceUnlockPayload> STREAM_CODEC =
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(DevForceUnlockPayload::writeBuf, DevForceUnlockPayload::readBuf);

	@Override
	public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
		return TYPE;
	}
//? } elif neoforge && <=1.20.4 {
/*public final class DevForceUnlockPayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "dev_force_unlock");

	@Override
	public net.minecraft.resources.ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		writeBuf(buf);
	}
*///? } else {
/*public final class DevForceUnlockPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "dev_force_unlock");
*///? }

	private static final int MAX_ACHIEVEMENT_ID_LENGTH = 64;

	private final String achievementId;

	public DevForceUnlockPayload(String achievementId) {
		this.achievementId = achievementId;
	}

	public String achievementId() {
		return achievementId;
	}

	public void writeBuf(FriendlyByteBuf buf) {
		buf.writeUtf(achievementId, MAX_ACHIEVEMENT_ID_LENGTH);
	}

	public static DevForceUnlockPayload readBuf(FriendlyByteBuf buf) {
		return new DevForceUnlockPayload(buf.readUtf(MAX_ACHIEVEMENT_ID_LENGTH));
	}
}
