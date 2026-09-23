package dev.semisaint.unusualachievements.client.keybind;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
//? if <1.21.6 {
/*import com.mojang.blaze3d.platform.InputConstants;
*///? }

/**
 * Keybind registration went through three real API generations on the way from 26.2 back to
 * 1.21.1 (all verified via javap, see docs/port-notes.md):
 * <ul>
 *   <li>{@code KeyMapping.Category} (a real class, registered once via {@code Category.register(Identifier)})
 *   exists starting the 1.21.10 node (MC 1.21.9+) and on 26.2. 1.21.1-1.21.8 have no such class -
 *   {@code KeyMapping}'s third constructor argument is a plain {@code String} there, which vanilla's
 *   controls screen groups by using the string itself as a translation key (hence the extra plural
 *   {@code key.categories.unusualachievements.main} lang entry alongside the singular one 26.2 uses -
 *   both ship in the lang files since JSON can't carry a Stonecutter condition).</li>
 *   <li>Registration helper: {@code net.fabricmc.fabric.api.client.keybinding.FabricKeyBinding}
 *   (a KeyMapping subclass, builder-constructed, registered via {@code KeyBindingRegistry.INSTANCE})
 *   on Fabric API's oldest "v0" module (present through 0.128.2+1.21.5, i.e. our 1.21.1/1.21.3/1.21.4/
 *   1.21.5 nodes) -&gt; {@code net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding}
 *   (plain vanilla {@code KeyMapping}, from 0.128.2+1.21.6 onward - our 1.21.8/1.21.10/1.21.11 nodes)
 *   -&gt; {@code net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping}
 *   (26.2's fabric-key-mapping-api-v1, same method shape, renamed package/class only).</li>
 * </ul>
 */
public final class ModKeyBindings {
	//? if >=1.21.9 {
	private static final KeyMapping.Category CATEGORY =
		KeyMapping.Category.register(Compat.id(UnusualAchievementsMod.MOD_ID, "main"));
	//? } else {
	/*private static final String CATEGORY = "key.categories.unusualachievements.main";
	*///? }

	// J sits under the right index finger, is unbound in vanilla, and carries a letter in both
	// layouts - unlike the old semicolon, which the Russian layout renders as a bare ";".
	//? if >=1.21.6 {
	public static final KeyMapping OPEN_CARD = new KeyMapping(
		"key.unusualachievements.open_card",
		GLFW.GLFW_KEY_J,
		CATEGORY
	);
	//? } else {
	/*public static final KeyMapping OPEN_CARD = net.fabricmc.fabric.api.client.keybinding.FabricKeyBinding.Builder.create(
		Compat.id(UnusualAchievementsMod.MOD_ID, "open_card"),
		InputConstants.Type.KEYSYM,
		GLFW.GLFW_KEY_J,
		CATEGORY
	).build();
	*///? }

	private ModKeyBindings() {
	}

	public static void register() {
		//? if >=26.2 {
		net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(OPEN_CARD);
		//? } elif >=1.21.6 {
		/*net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(OPEN_CARD);
		*///? } else {
		/*net.fabricmc.fabric.api.client.keybinding.KeyBindingRegistry.INSTANCE.register(
			(net.fabricmc.fabric.api.client.keybinding.FabricKeyBinding) OPEN_CARD);
		*///? }
	}

	/**
	 * Always says "J" while the binding is untouched, whatever the game language or keyboard layout
	 * is. GLFW names letter keys from the active layout, so the vanilla name can come back as the
	 * Cyrillic "о" on a Russian layout - one key, two different-looking hints. Only after a rebind do
	 * we defer to whatever the game calls the new key, since then there is nothing fixed to print.
	 */
	public static Component openCardKeyLabel() {
		return OPEN_CARD.isDefault()
			? Component.literal("J")
			: OPEN_CARD.getTranslatedKeyMessage();
	}
}
