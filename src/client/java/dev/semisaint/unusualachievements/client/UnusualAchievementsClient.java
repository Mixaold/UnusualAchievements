package dev.semisaint.unusualachievements.client;

import dev.semisaint.unusualachievements.client.config.ModConfigManager;
import dev.semisaint.unusualachievements.client.keybind.ModKeyBindings;
import dev.semisaint.unusualachievements.client.keybind.OpenCardKeyHandler;
import dev.semisaint.unusualachievements.client.network.ClientNetworkingInit;
import dev.semisaint.unusualachievements.client.overlay.UnlockDotHudElement;
import dev.semisaint.unusualachievements.compat.Compat;
import net.fabricmc.api.ClientModInitializer;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//? } else {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
*///? }
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UnusualAchievementsClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("unusualachievements/client");

	@Override
	public void onInitializeClient() {
		ModConfigManager.preload();
		ModKeyBindings.register();
		OpenCardKeyHandler.register();
		ClientNetworkingInit.register();
		DevCommands.register();
		// HudElementRegistry (ordered layers) was only added to Fabric API from the 1.21.8 node's
		// fabric-rendering-v1 onward (javap: absent from every fabric-api build through 0.128.2+1.21.5,
		// present from 0.128.2+1.21.6). 1.21.1/1.21.3/1.21.4/1.21.5 fall back to the older, unordered
		// HudRenderCallback - there is only one HUD element in this mod, so ordering was never load-bearing.
		//? if >=1.21.6 {
		HudElementRegistry.addLast(
			Compat.id("unusualachievements", "unlock_dot"),
			new UnlockDotHudElement()
		);
		//? } else {
		/*UnlockDotHudElement hudElement = new UnlockDotHudElement();
		HudRenderCallback.EVENT.register(hudElement::render);
		*///? }
		LOGGER.info("Unusual Achievements client initialized");
	}
}
