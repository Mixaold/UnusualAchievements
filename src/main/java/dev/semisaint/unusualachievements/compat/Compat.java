package dev.semisaint.unusualachievements.compat;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permissions;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }

/**
 * Small version-compat shims so call sites elsewhere in the mod stay version-free. Mirrors the
 * pattern proven on Better Mob Particles (see docs/port-notes.md for the verified boundaries).
 */
public final class Compat {
	private Compat() {
	}

	/**
	 * Mojang renamed {@code net.minecraft.resources.ResourceLocation} to
	 * {@code net.minecraft.resources.Identifier} starting with the 1.21.11 node (verified via
	 * {@code javap} against every node's mapped Minecraft jar: 1.21.1-1.21.10 still have
	 * {@code ResourceLocation}, only 1.21.11 and 26.2 have {@code Identifier} - same boundary
	 * BetterMobParticles found). Both expose an identical
	 * {@code fromNamespaceAndPath(String, String)} factory.
	 */
	//? if >=1.21.11 {
	public static Identifier id(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
	//? } else {
	/*public static ResourceLocation id(String namespace, String path) {
		return ResourceLocation.fromNamespaceAndPath(namespace, path);
	}
	*///? }

	/**
	 * Overworld day-time, used for noon trades / sleep / bedtime interactions. {@code Level} kept
	 * {@code getDayTime()} on every 1.21.x node tested (javap against 1.21.1 through 1.21.11's
	 * minecraft-common.jar); only 26.2 renamed it to {@code ServerLevel.getOverworldClockTime()}.
	 */
	//? if >=26.2 {
	public static long dayTime(net.minecraft.server.level.ServerLevel level) {
		return level.getOverworldClockTime();
	}
	//? } else {
	/*public static long dayTime(Level level) {
		return level.getDayTime();
	}
	*///? }

	/**
	 * Whether this player has the "gamemaster" operator level (vanilla level 2 - the same level
	 * `/uadev` and the force-unlock payload have always required). {@code Player.hasPermissions(int)}
	 * (an int operator-level check) was replaced by {@code Player.permissions().hasPermission(Permission)}
	 * (a capability-set check) starting with the 1.21.11 node - verified via javap: 1.21.1-1.21.10 have
	 * `hasPermissions(int)`, only 1.21.11/26.2 have `permissions()`. {@code Commands.LEVEL_GAMEMASTERS}
	 * (=2) is confirmed to be the exact int level {@code PermissionLevel.GAMEMASTERS} corresponds to
	 * (same ordinal position in both the old int scale and the new enum).
	 */
	//? if >=1.21.11 {
	public static boolean isGamemaster(Player player) {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}
	//? } else {
	/*public static boolean isGamemaster(Player player) {
		return player.hasPermissions(Commands.LEVEL_GAMEMASTERS);
	}
	*///? }

	/**
	 * Fabric API renamed {@code PayloadTypeRegistry.playC2S()/playS2C()} (every 1.21.x fabric-api
	 * build tested, 0.102.0+1.21 through 0.141.6+1.21.11 - confirmed by extracting
	 * {@code fabric-networking-api-v1} from each version's fabric-api aggregate jar and running
	 * javap) to {@code serverboundPlay()/clientboundPlay()} on 26.2's fabric-api (0.161.0+26.2,
	 * fabric-networking-api-v1 6.3.x). Our own StreamCodecs are declared {@code StreamCodec<FriendlyByteBuf, T>},
	 * which satisfies the registry's {@code StreamCodec<? super RegistryFriendlyByteBuf, T>} bound on
	 * both APIs (FriendlyByteBuf is RegistryFriendlyByteBuf's supertype), so only the method name
	 * differs.
	 */
	public static <T extends CustomPacketPayload> void registerServerbound(
		CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		//? if >=26.2 {
		PayloadTypeRegistry.serverboundPlay().register(type, codec);
		//? } else {
		/*PayloadTypeRegistry.playC2S().register(type, codec);
		*///? }
	}

	public static <T extends CustomPacketPayload> void registerClientbound(
		CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		//? if >=26.2 {
		PayloadTypeRegistry.clientboundPlay().register(type, codec);
		//? } else {
		/*PayloadTypeRegistry.playS2C().register(type, codec);
		*///? }
	}
}
