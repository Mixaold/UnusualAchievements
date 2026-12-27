package dev.semisaint.unusualachievements.fabric.network;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

//? if >=1.21 {
public final class CardRequestPayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final Type<CardRequestPayload> TYPE =
		new Type<>(Compat.id(UnusualAchievementsMod.MOD_ID, "card_request"));
	public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, CardRequestPayload> STREAM_CODEC =
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(CardRequestPayload::writeBuf, CardRequestPayload::readBuf);

	@Override
	public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
		return TYPE;
	}
//? } elif neoforge && <=1.20.4 {
/*public final class CardRequestPayload implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "card_request");

	@Override
	public net.minecraft.resources.ResourceLocation id() {
		return ID;
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		writeBuf(buf);
	}
*///? } else {
/*public final class CardRequestPayload {
	public static final net.minecraft.resources.ResourceLocation ID =
		Compat.id(UnusualAchievementsMod.MOD_ID, "card_request");
*///? }

	private final UUID targetPlayer;

	public CardRequestPayload(UUID targetPlayer) {
		this.targetPlayer = targetPlayer;
	}

	public UUID targetPlayer() {
		return targetPlayer;
	}

	public void writeBuf(FriendlyByteBuf buf) {
		buf.writeUUID(targetPlayer);
	}

	public static CardRequestPayload readBuf(FriendlyByteBuf buf) {
		return new CardRequestPayload(buf.readUUID());
	}
}
