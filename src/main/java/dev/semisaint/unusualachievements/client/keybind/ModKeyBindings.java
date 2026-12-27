package dev.semisaint.unusualachievements.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

public final class ModKeyBindings {
	//? if >=1.21.9 {
	private static final KeyMapping.Category CATEGORY =
		KeyMapping.Category.register(Compat.id(UnusualAchievementsMod.MOD_ID, "main"));
	//? } else {
	/*private static final String CATEGORY = "key.categories.unusualachievements.main";
	*///? }

	public static final KeyMapping OPEN_CARD = new KeyMapping(
		"key.unusualachievements.open_card",
		//? if >=1.18.2 {
		InputConstants.KEY_J,
		//? } else {
		/*74,
		*///? }
		CATEGORY
	);

	private ModKeyBindings() {
	}

	//? if fabric {
	public static void register() {
		//? if >=26.1 {
		net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(OPEN_CARD);
		//? } else {
		/*net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(OPEN_CARD);
		*///? }
	}
	//? }

	public static Component openCardKeyLabel() {
		return OPEN_CARD.isDefault()
			? Compat.lit("J")
			: OPEN_CARD.getTranslatedKeyMessage();
	}
}
