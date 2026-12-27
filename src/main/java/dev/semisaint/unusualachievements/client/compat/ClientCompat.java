package dev.semisaint.unusualachievements.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

//? if >=26.4 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.resources.Identifier;
*///? } elif >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
//? } elif >=1.21.11 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
*///? } elif >=1.21.6 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderPipelines;
*///? } elif >=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.ResourceLocation;
*///? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.resources.ResourceLocation;
*///? }

/**
 * Client-side version- and loader-compat shims spanning MC 1.16.5 through 26.4.1.
 */
public final class ClientCompat {
	private ClientCompat() {
	}

	// ---- Screen navigation ----

	public static void setScreen(Minecraft minecraft, Screen screen) {
		//? if >=26.2 {
		minecraft.gui.setScreen(screen);
		//? } elif >=26.1 {
		/*try {
			minecraft.setScreen(screen);
		} catch (NoSuchMethodError e) {
			try {
				Object gui = Minecraft.class.getField("gui").get(minecraft);
				gui.getClass().getMethod("setScreen", Screen.class).invoke(gui, screen);
			} catch (Exception ignored) {
			}
		}
		*///? } else {
		/*minecraft.setScreen(screen);
		*///? }
	}

	// ---- String helpers (Java 8 compatible) ----

	public static String stripTrailing(String s) {
		int end = s.length();
		while (end > 0 && Character.isWhitespace(s.charAt(end - 1))) {
			end--;
		}
		return s.substring(0, end);
	}

	// ---- Button creation ----

	public static Button button(int x, int y, int w, int h, Component label, Button.OnPress onPress) {
		//? if >=1.19.3 {
		return Button.builder(label, onPress).bounds(x, y, w, h).build();
		//? } else {
		/*return new Button(x, y, w, h, label, onPress);
		*///? }
	}

	// ---- UI Sounds ----

	public static void playPageTurn(Minecraft mc, float pitch, float volume) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch, volume));
	}

	public static void playButtonClick(Minecraft mc, float pitch, float volume) {
		//? if >=26.4 {
		/*mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, volume));
		*///? } elif >=1.19.3 {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, volume));
		//? } else {
		/*mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, volume));
		*///? }
	}

	public static void playLoomSelect(Minecraft mc, float pitch, float volume) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, pitch, volume));
	}

	public static void playBellChime(Minecraft mc, float pitch, float volume) {
		//? if >=26.4 {
		/*mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, pitch, volume));
		*///? } elif >=1.19.3 {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitch, volume));
		//? } else {
		/*mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, pitch, volume));
		*///? }
	}

	// ---- Fill ----

	//? if >=26.1 {
	public static void fill(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
		graphics.fill(x1, y1, x2, y2, color);
	}
	//? } elif >=1.20.1 {
	/*public static void fill(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
		graphics.fill(x1, y1, x2, y2, color);
	}
	*///? } else {
	/*public static void fill(PoseStack graphics, int x1, int y1, int x2, int y2, int color) {
		GuiComponent.fill(graphics, x1, y1, x2, y2, color);
	}
	*///? }

	// ---- Text drawing ----

	//? if <1.21.6 {
	/*private static boolean invisible(int color) {
		return (color & 0xFC000000) == 0;
	}
	*///? }

	//? if >=26.1 {
	public static void text(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
		graphics.text(font, text, x, y, color, shadow);
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
		graphics.text(font, text, x, y, color);
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		graphics.text(font, text, x, y, color, shadow);
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int x, int y, int color) {
		graphics.text(font, text, x, y, color);
	}

	public static void centeredText(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
		graphics.centeredText(font, text, x, y, color);
	}
	//? } elif >=1.20.1 {
	/*public static void text(GuiGraphics graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
		//? if <1.21.6 {
		if (invisible(color)) return;
		//? }
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public static void text(GuiGraphics graphics, Font font, Component text, int x, int y, int color) {
		//? if <1.21.6 {
		if (invisible(color)) return;
		//? }
		graphics.drawString(font, text, x, y, color);
	}

	public static void text(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		//? if <1.21.6 {
		if (invisible(color)) return;
		//? }
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public static void text(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color) {
		//? if <1.21.6 {
		if (invisible(color)) return;
		//? }
		graphics.drawString(font, text, x, y, color);
	}

	public static void centeredText(GuiGraphics graphics, Font font, Component text, int x, int y, int color) {
		//? if <1.21.6 {
		if (invisible(color)) return;
		//? }
		graphics.drawCenteredString(font, text, x, y, color);
	}
	*///? } else {
	/*public static void text(PoseStack graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
		if (invisible(color)) return;
		if (shadow) font.drawShadow(graphics, text, x, y, color);
		else font.draw(graphics, text, x, y, color);
	}

	public static void text(PoseStack graphics, Font font, Component text, int x, int y, int color) {
		text(graphics, font, text, x, y, color, true);
	}

	public static void text(PoseStack graphics, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		if (invisible(color)) return;
		if (shadow) font.drawShadow(graphics, text, x, y, color);
		else font.draw(graphics, text, x, y, color);
	}

	public static void text(PoseStack graphics, Font font, FormattedCharSequence text, int x, int y, int color) {
		text(graphics, font, text, x, y, color, true);
	}

	public static void centeredText(PoseStack graphics, Font font, Component text, int x, int y, int color) {
		if (invisible(color)) return;
		GuiComponent.drawCenteredString(graphics, font, text, x, y, color);
	}
	*///? }

	// ---- Tinted texture blit ----

	//? if >=26.4 {
	/*public static void blitTinted(GuiGraphicsExtractor graphics, Identifier id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		graphics.blit(GuiPipeline.TEXTURED, id, x, y, u, v, w, h, uWidth, vHeight, texWidth, texHeight, tint);
	}
	*///? } elif >=26.1 {
	public static void blitTinted(GuiGraphicsExtractor graphics, Identifier id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, uWidth, vHeight, texWidth, texHeight, tint);
	}
	//? } elif >=1.21.11 {
	/*public static void blitTinted(GuiGraphics graphics, Identifier id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, uWidth, vHeight, texWidth, texHeight, tint);
	}
	*///? } elif >=1.21.6 {
	/*public static void blitTinted(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, uWidth, vHeight, texWidth, texHeight, tint);
	}
	*///? } elif >=1.21.3 {
	/*public static void blitTinted(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		graphics.blit(net.minecraft.client.renderer.RenderType::guiTextured, id, x, y, u, v, w, h, uWidth, vHeight, texWidth, texHeight, tint);
	}
	*///? } elif >=1.20.1 {
	/*public static void blitTinted(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		setShaderColorFromArgb(tint);
		graphics.blit(id, x, y, w, h, u, v, uWidth, vHeight, texWidth, texHeight);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? } elif >=1.18.2 {
	/*public static void blitTinted(PoseStack graphics, ResourceLocation id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
		RenderSystem.setShaderTexture(0, id);
		setShaderColorFromArgb(tint);
		GuiComponent.blit(graphics, x, y, w, h, u, v, uWidth, vHeight, texWidth, texHeight);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? } else {
	/*@SuppressWarnings("deprecation")
	public static void blitTinted(PoseStack graphics, ResourceLocation id, int x, int y, float u, float v,
	                              int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		Minecraft.getInstance().getTextureManager().bind(id);
		float a = ((tint >>> 24) & 0xFF) / 255f;
		float r = ((tint >> 16) & 0xFF) / 255f;
		float g = ((tint >> 8) & 0xFF) / 255f;
		float b = (tint & 0xFF) / 255f;
		RenderSystem.color4f(r, g, b, a);
		GuiComponent.blit(graphics, x, y, w, h, u, v, uWidth, vHeight, texWidth, texHeight);
		RenderSystem.color4f(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? }

	//? if >=1.18.2 && <1.21.2 {
	/*private static void setShaderColorFromArgb(int argb) {
		float a = ((argb >>> 24) & 0xFF) / 255f;
		float r = ((argb >> 16) & 0xFF) / 255f;
		float g = ((argb >> 8) & 0xFF) / 255f;
		float b = (argb & 0xFF) / 255f;
		RenderSystem.setShaderColor(r, g, b, a);
	}
	*///? }

	// ---- 2D transforms ----

	//? if >=26.1 {
	public static void pushTranslate(GuiGraphicsExtractor graphics, float x, float y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
	}

	public static void pop(GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}

	public static void pushTransform(GuiGraphicsExtractor graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(cx, cy);
		graphics.pose().rotate(radians);
		graphics.pose().scale(scaleX, scaleY);
	}
	//? } elif >=1.21.6 {
	/*public static void pushTranslate(GuiGraphics graphics, float x, float y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
	}

	public static void pop(GuiGraphics graphics) {
		graphics.pose().popMatrix();
	}

	public static void pushTransform(GuiGraphics graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(cx, cy);
		graphics.pose().rotate(radians);
		graphics.pose().scale(scaleX, scaleY);
	}
	*///? } elif >=1.20.1 {
	/*public static void pushTranslate(GuiGraphics graphics, float x, float y) {
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0f);
	}

	public static void pop(GuiGraphics graphics) {
		graphics.pose().popPose();
	}

	public static void pushTransform(GuiGraphics graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pose().pushPose();
		graphics.pose().translate(cx, cy, 0f);
		graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotation(radians));
		graphics.pose().scale(scaleX, scaleY, 1f);
	}
	*///? } else {
	/*public static void pushTranslate(PoseStack graphics, float x, float y) {
		graphics.pushPose();
		graphics.translate(x, y, 0.0);
	}

	public static void pop(PoseStack graphics) {
		graphics.popPose();
	}

	public static void pushTransform(PoseStack graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pushPose();
		graphics.translate(cx, cy, 0.0);
		graphics.mulPose(com.mojang.math.Vector3f.ZP.rotation(radians));
		graphics.scale(scaleX, scaleY, 1f);
	}
	*///? }

	// ---- Player face (avatar) drawing ----

	//? if >=26.1 {
	public static void drawPlayerFace(GuiGraphicsExtractor graphics, PlayerInfo info, int x, int y, int size, int tint) {
		PlayerFaceExtractor.extractRenderState(graphics, info.getSkin(), x, y, size, tint);
	}
	//? } elif >=1.21.3 {
	/*public static void drawPlayerFace(GuiGraphics graphics, PlayerInfo info, int x, int y, int size, int tint) {
		PlayerFaceRenderer.draw(graphics, info.getSkin(), x, y, size, tint);
	}
	*///? } elif >=1.20.4 {
	/*public static void drawPlayerFace(GuiGraphics graphics, PlayerInfo info, int x, int y, int size, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		setShaderColorFromArgb(tint);
		PlayerFaceRenderer.draw(graphics, info.getSkin(), x, y, size);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? } elif >=1.20.1 {
	/*public static void drawPlayerFace(GuiGraphics graphics, PlayerInfo info, int x, int y, int size, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		setShaderColorFromArgb(tint);
		PlayerFaceRenderer.draw(graphics, info.getSkinLocation(), x, y, size);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? } else {
	/*public static void drawPlayerFace(PoseStack graphics, PlayerInfo info, int x, int y, int size, int tint) {
		ResourceLocation skin = info.getSkinLocation();
		blitTinted(graphics, skin, x, y, 8f, 8f, size, size, 8, 8, 64, 64, tint);
		blitTinted(graphics, skin, x, y, 40f, 8f, size, size, 8, 8, 64, 64, tint);
	}
	*///? }
}
