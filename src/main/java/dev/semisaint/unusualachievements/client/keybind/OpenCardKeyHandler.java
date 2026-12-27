package dev.semisaint.unusualachievements.client.keybind;

import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.fabric.network.CardRequestPayload;
import dev.semisaint.unusualachievements.fabric.network.NetworkingInit;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class OpenCardKeyHandler {
	private static final Guard.Site TICK_SITE = new Guard.Site("open card key tick");
	private static final double LOOKUP_REACH = 32.0;

	private OpenCardKeyHandler() {
	}

	public static void onClientTick(Minecraft client) {
		Guard.run(TICK_SITE, () -> {
			while (ModKeyBindings.OPEN_CARD.consumeClick()) {
				requestCard(client);
			}
		});
	}

	private static void requestCard(Minecraft client) {
		if (client.player == null || client.getConnection() == null) {
			return;
		}
		Player targetPlayer = playerUnderCrosshair(client);
		UUID target = targetPlayer != null ? targetPlayer.getUUID() : client.player.getUUID();
		NetworkingInit.sendToServerCardRequest(new CardRequestPayload(target));
	}

	private static Player playerUnderCrosshair(Minecraft client) {
		LocalPlayer self = client.player;
		Vec3 eye = self.getEyePosition(1.0f);
		Vec3 look = self.getViewVector(1.0f);
		Vec3 end = eye.add(look.scale(LOOKUP_REACH));

		BlockHitResult blocks = Compat.level(self).clip(new ClipContext(
			eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
		if (blocks.getType() != HitResult.Type.MISS) {
			end = blocks.getLocation();
		}

		AABB search = self.getBoundingBox().expandTowards(look.scale(LOOKUP_REACH)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(self, eye, end, search,
			entity -> entity instanceof Player && entity != self && !entity.isSpectator(),
			LOOKUP_REACH * LOOKUP_REACH);
		return hit != null && hit.getEntity() instanceof Player ? (Player) hit.getEntity() : null;
	}
}
