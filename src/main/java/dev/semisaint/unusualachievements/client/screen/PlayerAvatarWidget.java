package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif >=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }
//? if >=1.18.2 {
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? }

import java.util.UUID;

public final class PlayerAvatarWidget extends AbstractWidget {
	private static final long FADE_IN_MS = 220;

	private final UUID playerId;
	private final long createdAtMs = System.currentTimeMillis();

	public PlayerAvatarWidget(int x, int y, int size, UUID playerId) {
		super(x, y, size, size, Compat.emptyText());
		this.playerId = playerId;
	}

	//? if >=26.4 {
	/*@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		renderAvatar(graphics);
	}
	*///? } elif >=26.1 {
	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		renderAvatar(graphics);
	}
	//? } elif >=1.20.1 {
	/*@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float a) {
		renderAvatar(graphics);
	}
	*///? } else {
	/*@Override
	public void renderButton(PoseStack graphics, int mouseX, int mouseY, float a) {
		renderAvatar(graphics);
	}
	*///? }

	//? if >=26.1 {
	private void renderAvatar(GuiGraphicsExtractor graphics) {
	//? } elif >=1.20.1 {
	/*private void renderAvatar(GuiGraphics graphics) {
	*///? } else {
	/*private void renderAvatar(PoseStack graphics) {
	*///? }
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		PlayerInfo info = connection != null ? connection.getPlayerInfo(playerId) : null;
		if (info != null) {
			float fade = Math.min(1f, (System.currentTimeMillis() - createdAtMs) / (float) FADE_IN_MS);
			int tint = ((int) (fade * 255) << 24) | 0xFFFFFF;
			//? if >=1.19.3 {
			int ax = getX();
			int ay = getY();
			//? } else {
			/*int ax = this.x;
			int ay = this.y;
			*///? }
			ClientCompat.drawPlayerFace(graphics, info, ax, ay, getWidth(), tint);
		}
	}

	//? if >=1.19.3 {
	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
	//? } elif >=1.18.2 {
	/*@Override
	public void updateNarration(NarrationElementOutput output) {
	}
	*///? }
}
