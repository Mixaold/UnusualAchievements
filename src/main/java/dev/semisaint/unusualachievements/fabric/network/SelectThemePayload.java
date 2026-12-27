package dev.semisaint.unusualachievements.fabric.network;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;

//? if >=1.21 {
public final class SelectThemePayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final Type<SelectThemePayload> TYPE =
		new Type<>(Compat.id(UnusualAchievementsMod.MOD_ID, "select_theme"));
	public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, SelectThemePayload> STREAM_CODEC =
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(SelectThemePayload::writeBuf, SelectThemePayload::readBuf);

	@Override
	public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
		return TYPE;
	}
//? } elif neoforge && <=1.20.4 {
/*public final class SelectThemePayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "select_theme");

	@Override
	public net.minecraft.resources.ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		writeBuf(buf);
	}
*///? } else {
/*public final class SelectThemePayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "select_theme");
*///? }

	private static final int MAX_THEME_ID_LENGTH = 64;

	private final String themeId;

	public SelectThemePayload(String themeId) {
		this.themeId = themeId;
	}

	public String themeId() {
		return themeId;
	}

	public void writeBuf(FriendlyByteBuf buf) {
		buf.writeUtf(themeId, MAX_THEME_ID_LENGTH);
	}

	public static SelectThemePayload readBuf(FriendlyByteBuf buf) {
		return new SelectThemePayload(buf.readUtf(MAX_THEME_ID_LENGTH));
	}
}
