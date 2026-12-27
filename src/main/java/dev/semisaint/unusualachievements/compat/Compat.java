package dev.semisaint.unusualachievements.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.nio.file.Path;

//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permissions;
//? } else {
/*import net.minecraft.resources.ResourceLocation;
*///? }
//? if >=1.20.5 {
import net.minecraft.world.item.component.DyedItemColor;
//? } else {
/*import net.minecraft.world.item.DyeableLeatherItem;
*///? }
//? if >=26.4 {
/*import net.minecraft.util.ARGB;
*///? }
//? if >=1.19.4 {
import net.minecraft.world.damagesource.DamageTypes;
//? }

/**
 * Version- and loader-agnostic shims spanning Minecraft 1.16.5 through 26.4.1
 * across Fabric, Quilt, Forge, and NeoForge.
 */
public final class Compat {
	private Compat() {
	}

	// ---- ResourceLocation / Identifier ----

	//? if >=1.21.11 {
	public static Identifier id(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
	//? } elif >=1.21 {
	/*public static ResourceLocation id(String namespace, String path) {
		return ResourceLocation.fromNamespaceAndPath(namespace, path);
	}
	*///? } else {
	/*public static ResourceLocation id(String namespace, String path) {
		return new ResourceLocation(namespace, path);
	}
	*///? }

	// ---- Config directory ----

	public static Path configDir() {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
		//? } elif neoforge {
		/*return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
		*///? } else {
		/*return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();
		*///? }
	}

	// ---- Text Components ----

	public static Component lit(String text) {
		//? if >=1.19.2 {
		return Component.literal(text);
		//? } else {
		/*return new net.minecraft.network.chat.TextComponent(text);
		*///? }
	}

	public static Component emptyText() {
		//? if >=1.19.2 {
		return Component.empty();
		//? } else {
		/*return net.minecraft.network.chat.TextComponent.EMPTY;
		*///? }
	}

	public static Component tr(String key, Object... args) {
		//? if >=1.19.2 {
		return Component.translatable(key, args);
		//? } else {
		/*return new net.minecraft.network.chat.TranslatableComponent(key, args);
		*///? }
	}

	// ---- World / Entity helpers ----

	public static Level level(Entity entity) {
		//? if >=1.20 {
		return entity.level();
		//? } else {
		/*return entity.level;
		*///? }
	}

	public static boolean isClientSide(Level level) {
		return level.isClientSide();
	}

	public static long dayTime(ServerLevel level) {
		//? if >=26.1 {
		return level.getOverworldClockTime();
		//? } else {
		/*return level.getDayTime();
		*///? }
	}

	public static boolean isGamemaster(Player player) {
		//? if >=1.21.11 {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
		//? } else {
		/*return player.hasPermissions(2);
		*///? }
	}

	public static String playerLanguage(ServerPlayer player) {
		//? if >=1.20.2 {
		return player.clientInformation().language();
		//? } else {
		/*try {
			for (java.lang.reflect.Field f : ServerPlayer.class.getDeclaredFields()) {
				if (f.getType() == String.class) {
					f.setAccessible(true);
					Object v = f.get(player);
					if (v instanceof String) {
						String s = (String) v;
						if (s.length() >= 2 && s.length() <= 16 && s.indexOf('_') > 0) {
							return s;
						}
					}
				}
			}
		} catch (Throwable ignored) {
		}
		return "en_us";
		*///? }
	}

	public static boolean isRemoved(Entity entity) {
		//? if >=1.18.2 {
		return entity.isRemoved();
		//? } else {
		/*return entity.removed;
		*///? }
	}

	public static boolean isOnGround(Entity entity) {
		//? if >=1.20 {
		return entity.onGround();
		//? } else {
		/*return entity.isOnGround();
		*///? }
	}

	public static float yRot(Entity entity) {
		//? if >=1.18.2 {
		return entity.getYRot();
		//? } else {
		/*return entity.yRot;
		*///? }
	}

	public static float xRot(Entity entity) {
		//? if >=1.18.2 {
		return entity.getXRot();
		//? } else {
		/*return entity.xRot;
		*///? }
	}

	public static boolean isStackOf(ItemStack stack, Item item) {
		return !stack.isEmpty() && stack.getItem() == item;
	}

	public static boolean isBlockOf(BlockState state, Block block) {
		return state.getBlock() == block;
	}

	public static boolean isAnvil(BlockState state) {
		return state.getBlock() instanceof AnvilBlock;
	}

	public static int countItem(ServerPlayer player, Item item) {
		int count = 0;
		//? if >=1.18.2 {
		net.minecraft.world.entity.player.Inventory inv = player.getInventory();
		//? } else {
		/*net.minecraft.world.entity.player.Inventory inv = player.inventory;
		*///? }
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (isStackOf(stack, item)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	public static boolean hasItem(ServerPlayer player, Item item) {
		return countItem(player, item) > 0;
	}

	public static boolean isArmorSlot(net.minecraft.world.entity.EquipmentSlot slot) {
		//? if >=1.21 {
		return slot.isArmor();
		//? } else {
		/*return slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR;
		*///? }
	}

	// ---- Black dyed leather armor ----

	//? if >=26.4 {
	/*private static final int BLACK_LEATHER_COLOR = ARGB.opaque(
		DyedItemColor.applyDyes((DyedItemColor) null, java.util.Collections.singletonList(DyeColor.BLACK)).rgb());
	*///? }

	public static boolean isBlackLeather(ItemStack stack, Item expected) {
		if (!isStackOf(stack, expected)) {
			return false;
		}
		//? if >=26.4 {
		/*return DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR) == BLACK_LEATHER_COLOR;
		*///? } elif >=1.20.5 {
		return DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR) == DyeColor.BLACK.getTextureDiffuseColor();
		//? } else {
		/*if (stack.getItem() instanceof DyeableLeatherItem) {
			DyeableLeatherItem dyeable = (DyeableLeatherItem) stack.getItem();
			return dyeable.hasCustomColor(stack) && dyeable.getColor(stack) == DyeColor.BLACK.getFireworkColor();
		}
		return false;
		*///? }
	}

	// ---- Channeling trident ----

	public static boolean hasChannelingTrident(ServerPlayer player) {
		ItemStack mainHand = player.getMainHandItem();
		if (!isStackOf(mainHand, Items.TRIDENT)) {
			return false;
		}
		//? if >=1.21 {
		net.minecraft.core.HolderLookup.RegistryLookup<net.minecraft.world.item.enchantment.Enchantment> registry =
			level(player).registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		net.minecraft.core.Holder.Reference<net.minecraft.world.item.enchantment.Enchantment> channeling =
			registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.CHANNELING);
		return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(channeling, mainHand) > 0;
		//? } else {
		/*return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
			net.minecraft.world.item.enchantment.Enchantments.CHANNELING, mainHand) > 0;
		*///? }
	}

	// ---- DamageSource classification ----

	public static boolean isThrown(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.THROWN);
		//? } else {
		/*return "thrown".equals(source.getMsgId());
		*///? }
	}

	public static boolean isInWall(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.IN_WALL);
		//? } else {
		/*return "inWall".equals(source.getMsgId());
		*///? }
	}

	public static boolean isSting(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.STING);
		//? } else {
		/*return "sting".equals(source.getMsgId());
		*///? }
	}

	public static boolean isFall(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.FALL);
		//? } else {
		/*return "fall".equals(source.getMsgId());
		*///? }
	}

	public static boolean isFallingAnvil(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.FALLING_ANVIL);
		//? } else {
		/*return "anvil".equals(source.getMsgId());
		*///? }
	}

	public static boolean isArrow(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.ARROW);
		//? } else {
		/*return "arrow".equals(source.getMsgId());
		*///? }
	}

	public static boolean isLightning(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.LIGHTNING_BOLT);
		//? } else {
		/*return "lightningBolt".equals(source.getMsgId());
		*///? }
	}

	public static boolean isExplosion(DamageSource source) {
		//? if >=1.19.4 {
		return source.is(DamageTypes.EXPLOSION) || source.is(DamageTypes.PLAYER_EXPLOSION);
		//? } else {
		/*return source.isExplosion();
		*///? }
	}

	public static Object killWeaponCategory(DamageSource damageSource) {
		//? if >=1.21 {
		ItemStack weapon = damageSource.getWeaponItem();
		if (weapon != null) {
			return weapon.isEmpty() ? "hand" : weapon.getItem();
		}
		//? } else {
		/*Entity direct = damageSource.getDirectEntity();
		if (direct instanceof LivingEntity) {
			ItemStack held = ((LivingEntity) direct).getMainHandItem();
			return held.isEmpty() ? "hand" : held.getItem();
		}
		*///? }
		Entity directEntity = damageSource.getDirectEntity();
		return directEntity != null ? directEntity.getType() : null;
	}

	// ---- Mooshroom variant helper ----

	public static Object mooshroomVariant(
		//? if >=1.21.11 {
		net.minecraft.world.entity.animal.cow.MushroomCow cow
		//? } else {
		/*net.minecraft.world.entity.animal.MushroomCow cow
		*///? }
	) {
		//? if >=1.19.4 {
		return cow.getVariant();
		//? } else {
		/*return cow.getMushroomType();
		*///? }
	}

	// ---- Fabric PayloadTypeRegistry helper (Fabric >=1.21 only) ----

	//? if fabric && >=1.21 {
	public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void registerServerbound(
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T> type,
		net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> codec) {
		//? if >=26.1 {
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(type, codec);
		//? } else {
		/*net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(type, codec);
		*///? }
	}

	public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void registerClientbound(
		net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T> type,
		net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> codec) {
		//? if >=26.1 {
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(type, codec);
		//? } else {
		/*net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(type, codec);
		*///? }
	}
	//? }
}
