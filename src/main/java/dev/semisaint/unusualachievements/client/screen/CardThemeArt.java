package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.core.CardTheme;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif >=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }

public final class CardThemeArt {
	public static final int TEX_WIDTH = 260;
	public static final int TEX_HEIGHT = 210;
	public static final int FRAME_SIZE = 48;
	public static final int FRAME_OVERHANG = 8;

	private CardThemeArt() {
	}

	public static boolean hasArt(String themeId) {
		return themeId != null && !CardTheme.NONE.equals(themeId) && CardTheme.byId(themeId).isPresent();
	}

	//? if >=26.1 {
	public static void draw(GuiGraphicsExtractor graphics, String themeId, int x, int y, int width, int height, int tint) {
	//? } elif >=1.20.1 {
	/*public static void draw(GuiGraphics graphics, String themeId, int x, int y, int width, int height, int tint) {
	*///? } else {
	/*public static void draw(PoseStack graphics, String themeId, int x, int y, int width, int height, int tint) {
	*///? }
		if (!hasArt(themeId)) {
			return;
		}
		ClientCompat.blitTinted(graphics, Compat.id(UnusualAchievementsMod.MOD_ID, "textures/gui/theme/" + themeId + ".png"),
			x, y, 0f, 0f, width, height, TEX_WIDTH, TEX_HEIGHT, TEX_WIDTH, TEX_HEIGHT, tint);
	}

	//? if >=26.1 {
	public static void drawFrame(GuiGraphicsExtractor graphics, String themeId, int avatarX, int avatarY,
	                             int avatarSize, int tint) {
	//? } elif >=1.20.1 {
	/*public static void drawFrame(GuiGraphics graphics, String themeId, int avatarX, int avatarY,
	                             int avatarSize, int tint) {
	*///? } else {
	/*public static void drawFrame(PoseStack graphics, String themeId, int avatarX, int avatarY,
	                             int avatarSize, int tint) {
	*///? }
		if (!hasArt(themeId)) {
			return;
		}
		int scaled = avatarSize + FRAME_OVERHANG * 2;
		ClientCompat.blitTinted(graphics, Compat.id(UnusualAchievementsMod.MOD_ID, "textures/gui/frame/" + themeId + ".png"),
			avatarX - FRAME_OVERHANG, avatarY - FRAME_OVERHANG, 0f, 0f, scaled, scaled, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, tint);
	}
}
