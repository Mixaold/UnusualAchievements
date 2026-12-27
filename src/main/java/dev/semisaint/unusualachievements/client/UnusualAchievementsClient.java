package dev.semisaint.unusualachievements.client;

import dev.semisaint.unusualachievements.client.config.ModConfigManager;
import dev.semisaint.unusualachievements.client.keybind.ModKeyBindings;
import dev.semisaint.unusualachievements.client.keybind.OpenCardKeyHandler;
import dev.semisaint.unusualachievements.client.network.ClientNetworkingInit;
import dev.semisaint.unusualachievements.client.overlay.UnlockDotHudElement;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.util.ModLog;
import net.minecraft.client.Minecraft;

//? if fabric {
public class UnusualAchievementsClient implements net.fabricmc.api.ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModConfigManager.preload();
		ModKeyBindings.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(OpenCardKeyHandler::onClientTick);
		ClientNetworkingInit.register();
		DevCommands.registerFabric();
		UnlockDotHudElement hudElement = new UnlockDotHudElement();
		//? if >=1.21.6 {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
			Compat.id("unusualachievements", "unlock_dot"),
			hudElement
		);
		//? } else {
		/*net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((graphics, delta) ->
			hudElement.extract(graphics));
		*///? }
		ModLog.info("Unusual Achievements client initialized (Fabric)");
	}
}
//? } elif forge {
/*public class UnusualAchievementsClient {
	private static final UnlockDotHudElement HUD = new UnlockDotHudElement();

	//? if >=1.21.4 {
	public static void initForge(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext ctx) {
		initCommonClient();
		//? if >=1.21.10 {
		net.minecraftforge.client.event.RegisterKeyMappingsEvent.BUS.addListener(e ->
			e.register(ModKeyBindings.OPEN_CARD));
		net.minecraftforge.client.event.AddGuiOverlayLayersEvent.BUS.addListener(e ->
			e.getLayeredDraw().add(Compat.id("unusualachievements", "unlock_dot"), (graphics, delta) -> HUD.extract(graphics)));
		//? } elif >=1.21.6 {
		net.minecraftforge.client.event.RegisterKeyMappingsEvent.getBus(ctx.getModBusGroup()).addListener(e ->
			e.register(ModKeyBindings.OPEN_CARD));
		net.minecraftforge.client.event.AddGuiOverlayLayersEvent.getBus(ctx.getModBusGroup()).addListener(e ->
			e.getLayeredDraw().add(Compat.id("unusualachievements", "unlock_dot"), (graphics, delta) -> HUD.extract(graphics)));
		//? } else {
		ctx.getModEventBus().addListener((net.minecraftforge.client.event.RegisterKeyMappingsEvent e) ->
			e.register(ModKeyBindings.OPEN_CARD));
		ctx.getModEventBus().addListener((net.minecraftforge.client.event.AddGuiOverlayLayersEvent e) ->
			e.getLayeredDraw().add(Compat.id("unusualachievements", "unlock_dot"), (graphics, delta) -> HUD.extract(graphics)));
		//? }
	}
	//? } else {
	public static void initForgeLegacy() {
		initCommonClient();
		net.minecraftforge.eventbus.api.IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
		//? if >=1.19.2 {
		modBus.addListener((net.minecraftforge.client.event.RegisterKeyMappingsEvent e) ->
			e.register(ModKeyBindings.OPEN_CARD));
		//? } else {
		modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) ->
			e.enqueueWork(() -> net.minecraftforge.client.ClientRegistry.registerKeyBinding(ModKeyBindings.OPEN_CARD)));
		//? }
		//? if >=1.21 {
		modBus.addListener((net.minecraftforge.client.event.AddGuiOverlayLayersEvent e) ->
			e.getLayeredDraw().add(Compat.id("unusualachievements", "unlock_dot"), (graphics, delta) -> HUD.extract(graphics)));
		//? } elif >=1.19.2 {
		modBus.addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent e) ->
			e.registerAboveAll("unlock_dot", (gui, graphics, partialTick, w, h) -> HUD.extract(graphics)));
		//? } else {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderGameOverlayEvent.Post e) -> {
			if (e.getType() == net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.ALL) {
				HUD.extract(e.getMatrixStack());
			}
		});
		//? }
	}
	//? }

	private static void initCommonClient() {
		ModConfigManager.preload();
		ClientNetworkingInit.register();
		//? if >=1.21.6 {
		net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(e ->
			OpenCardKeyHandler.onClientTick(Minecraft.getInstance()));
		net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(e ->
			ClientNetworkingInit.handleDisconnect());
		net.minecraftforge.client.event.RegisterClientCommandsEvent.BUS.addListener(e ->
			DevCommands.registerDispatcher(e.getDispatcher()));
		//? } else {
		//? if >=1.21 {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent.Post e) ->
			OpenCardKeyHandler.onClientTick(Minecraft.getInstance()));
		//? } else {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
			if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) {
				OpenCardKeyHandler.onClientTick(Minecraft.getInstance());
			}
		});
		//? }
		//? if >=1.19.2 {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) ->
			ClientNetworkingInit.handleDisconnect());
		//? } else {
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggedOutEvent e) ->
			ClientNetworkingInit.handleDisconnect());
		//? }
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RegisterClientCommandsEvent e) ->
			DevCommands.registerDispatcher(e.getDispatcher()));
		//? }
		ModLog.info("Unusual Achievements client initialized (Forge)");
	}
}
*///? } elif neoforge {
/*public class UnusualAchievementsClient {
	private static final UnlockDotHudElement HUD = new UnlockDotHudElement();

	public static void initNeoForge(net.neoforged.bus.api.IEventBus modBus) {
		ModConfigManager.preload();
		ClientNetworkingInit.register();
		modBus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent e) ->
			e.register(ModKeyBindings.OPEN_CARD));
		//? if >=26.4 {
		modBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent e) ->
			e.registerAboveAll(Compat.id("unusualachievements", "unlock_dot"), HUD::extract));
		//? } elif >=1.21 {
		modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent e) ->
			e.registerAboveAll(Compat.id("unusualachievements", "unlock_dot"), (graphics, delta) -> HUD.extract(graphics)));
		//? } else {
		modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent e) ->
			e.registerAboveAll(Compat.id("unusualachievements", "unlock_dot"), (gui, graphics, partialTick, w, h) -> HUD.extract(graphics)));
		//? }
		//? if >=1.21 {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) ->
			OpenCardKeyHandler.onClientTick(Minecraft.getInstance()));
		//? } else {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent e) -> {
			if (e.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
				OpenCardKeyHandler.onClientTick(Minecraft.getInstance());
			}
		});
		//? }
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) ->
			ClientNetworkingInit.handleDisconnect());
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RegisterClientCommandsEvent e) ->
			DevCommands.registerDispatcher(e.getDispatcher()));
		ModLog.info("Unusual Achievements client initialized (NeoForge)");
	}
}
*///? }
