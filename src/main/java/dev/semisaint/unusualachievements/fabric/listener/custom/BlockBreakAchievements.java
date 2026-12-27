package dev.semisaint.unusualachievements.fabric.listener.custom;

import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.fabric.listener.UnlockDispatcher;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class BlockBreakAchievements {
	//? if <=1.16.5 {
	/*private static final long WORLD_BOTTOM_Y = 4;
	*///? } else {
	private static final long WORLD_BOTTOM_Y = -60;
	//? }
	private static final long ANVIL_WINDOW_TICKS = 100; // 5s

	private static final Guard.Site AFTER_BREAK_SITE = new Guard.Site("block break listener");

	private BlockBreakAchievements() {
	}

	public static void register() {
		PlatformEvents.onBlockBreak((level, player, pos) -> Guard.run(AFTER_BREAK_SITE, () ->
			onBlockBroken(level, player, pos)));
	}

	private static void onBlockBroken(Level level, Player player, BlockPos pos) {
		if (Compat.isClientSide(level) || !(player instanceof ServerPlayer) || !(level instanceof ServerLevel)) {
			return;
		}
		ServerPlayer serverPlayer = (ServerPlayer) player;
		ServerLevel serverLevel = (ServerLevel) level;
		if (level.dimension() == Level.OVERWORLD && pos.getY() <= WORLD_BOTTOM_Y
			&& serverLevel.getServer().getPlayerList().getPlayers().size() == 1) {
			UnlockDispatcher.unlock(serverPlayer, AchievementDefinitions.WORLD_BOTTOM);
		}
		if (Compat.isAnvil(level.getBlockState(pos.above()))) {
			CombatDeathAchievements.ANVIL_ARMED.mark(serverPlayer.getUUID(), serverLevel.getServer().getTickCount(), ANVIL_WINDOW_TICKS);
		}
	}
}
