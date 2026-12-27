package dev.semisaint.unusualachievements.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.client.screen.DevAchievementListScreen;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class DevCommands {
	private DevCommands() {
	}

	private static boolean canUseDevScreen() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && Compat.isGamemaster(player);
	}

	private static int openDevScreen() {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> ClientCompat.setScreen(mc, new DevAchievementListScreen()));
		return 1;
	}

	//? if fabric {
	public static void registerFabric() {
		//? if >=26.1 {
		net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("uadev")
				.requires(source -> canUseDevScreen())
				.executes(context -> openDevScreen())));
		//? } elif >=1.19.2 {
		/*net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("uadev")
				.requires(source -> canUseDevScreen())
				.executes(context -> openDevScreen())));
		*///? } elif >=1.18.2 {
		/*net.fabricmc.fabric.api.client.command.v1.ClientCommandManager.DISPATCHER.register(
			net.fabricmc.fabric.api.client.command.v1.ClientCommandManager.literal("uadev")
				.requires(source -> canUseDevScreen())
				.executes(context -> openDevScreen()));
		*///? }
	}
	//? } else {
	/*public static void registerDispatcher(CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher) {
		dispatcher.register(LiteralArgumentBuilder.<net.minecraft.commands.CommandSourceStack>literal("uadev")
			.requires(source -> canUseDevScreen())
			.executes(context -> openDevScreen()));
	}
	*///? }
}
