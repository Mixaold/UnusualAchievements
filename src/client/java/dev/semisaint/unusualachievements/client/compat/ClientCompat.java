package dev.semisaint.unusualachievements.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

//? if >=26.4 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
*///? } elif >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
//? } elif >=1.21.11 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
*///? } elif >=1.21.6 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderPipelines;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
*///? } else {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
*///? }

/**
 * Client-side version-compat shims. See {@code dev.semisaint.unusualachievements.compat.Compat}
 * for the common/server-side ones and {@code docs/port-notes.md} for every verified boundary.
 *
 * <p>Two mostly-independent axes govern almost everything here (all verified via javap against
 * every node's mapped minecraft-clientonly.jar / fabric-api jars, see docs/port-notes.md):
 * <ul>
 *   <li><b>26.2's "extract render state" rename.</b> 26.2 renamed the whole GUI rendering split
 *   (GuiGraphics -&gt; GuiGraphicsExtractor, render -&gt; extractRenderState, renderWidget -&gt;
 *   extractWidgetRenderState, renderContent -&gt; extractContent, drawString -&gt; text,
 *   PlayerFaceRenderer -&gt; PlayerFaceExtractor). Every 1.21.x node (1.21.1 through 1.21.11) uses
 *   the older direct-render names and plain GuiGraphics - none have "extract"-named methods.</li>
 *   <li><b>1.21.6's 2D matrix stack + render pipeline.</b> GuiGraphics.pose() returns a 3D
 *   {@code PoseStack} (pushPose/translate(x,y,z)/popPose) on 1.21.1/1.21.3/1.21.4/1.21.5, and a 2D
 *   {@code Matrix3x2fStack} (pushMatrix/translate(x,y)/popMatrix) from 1.21.8 onward (already, before
 *   the 26.2 rename) - and blit() moved from RenderType/plain-ResourceLocation overloads to
 *   RenderPipeline-based ones at the same boundary.</li>
 * </ul>
 * A third, independent boundary (ResourceLocation -&gt; Identifier at the 1.21.11 node) is the same
 * one {@code Compat} documents.
 */
public final class ClientCompat {
	private ClientCompat() {
	}

	// ---- Screen navigation ----

	/**
	 * {@code Minecraft.setScreen(Screen)} moved to {@code Minecraft.gui.setScreen(Screen)} on 26.2
	 * (javap: 1.21.11's Minecraft still has setScreen directly and its Gui class has none; 26.2's
	 * Minecraft has no setScreen and its Gui class has one).
	 */
	public static void setScreen(Minecraft minecraft, Screen screen) {
		//? if >=26.2 {
		minecraft.gui.setScreen(screen);
		//? } else {
		/*minecraft.setScreen(screen);
		*///? }
	}

	// ---- Client command registration (DevCommands) ----

	/**
	 * Fabric API's client command builder entry point was renamed
	 * {@code ClientCommandManager} (every 1.21.x fabric-api build tested) -&gt;
	 * {@code ClientCommands} (26.2's fabric-command-api-v2 3.1.0) - identical API otherwise.
	 */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> literal(String name) {
		//? if >=26.1 {
		return ClientCommands.literal(name);
		//? } else {
		/*return ClientCommandManager.literal(name);
		*///? }
	}

	// ---- Text drawing: "text" (26.1+) / "drawString" (1.21.x, return value discarded) ----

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
	//? } else {
	/*public static void text(GuiGraphics graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
		if (invisible(color)) {
			return;
		}
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public static void text(GuiGraphics graphics, Font font, Component text, int x, int y, int color) {
		if (invisible(color)) {
			return;
		}
		graphics.drawString(font, text, x, y, color);
	}

	public static void text(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		if (invisible(color)) {
			return;
		}
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public static void text(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color) {
		if (invisible(color)) {
			return;
		}
		graphics.drawString(font, text, x, y, color);
	}
	*///? }

	//? if >=26.1 {
	public static void centeredText(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
		graphics.centeredText(font, text, x, y, color);
	}
	//? } else {
	/*public static void centeredText(GuiGraphics graphics, Font font, Component text, int x, int y, int color) {
		if (invisible(color)) {
			return;
		}
		graphics.drawCenteredString(font, text, x, y, color);
	}
	*///? }

	// Every fading text in this mod passes its alpha in the colour's top byte and fades it down to 0.
	// 26.2 and 1.21.6+ skip a string whose alpha is 0 (GuiGraphics.drawString: ARGB.alpha(color) == 0
	// -> return, javap on 1.21.8/1.21.11/26.2). 1.21.1-1.21.5 do the opposite: Font.adjustColor turns
	// any colour with (color & 0xFC000000) == 0 - alpha 0..3 - into fully OPAQUE (javap, 1.21.1 and
	// 1.21.5), so every fade-out flashed its text back to full brightness on the last frames (and for
	// the whole tick between "fade finished" and the screen switch). Skipping those draws is what
	// 26.2 shows: nothing (alpha 0) or a practically invisible 1-3/255.
	//? if <1.21.6 {
	/*private static boolean invisible(int color) {
		return (color & 0xFC000000) == 0;
	}
	*///? } elif <26.1 {
	/*private static boolean invisible(int color) {
		return false;
	}
	*///? }

	// ---- Tinted texture blit ----

	/**
	 * Draws {@code id}'s (u,v)-(uWidth,vHeight) region scaled to (w,h) at (x,y), tinted by the packed
	 * ARGB {@code tint}. Three generations (javap on every node's GuiGraphics):
	 * <ul>
	 *   <li>1.21.6+ and 26.2: RenderPipeline-based 13-arg blit with a tint argument.</li>
	 *   <li>1.21.2-1.21.5: {@code blit(Function<ResourceLocation,RenderType>, id, x, y, u, v, w, h, uW, vH,
	 *   texW, texH, int color)} - the colour is written into every vertex, so it is the same tint. These
	 *   draws are BATCHED (innerBlit only appends to GuiGraphics.bufferSource), so a
	 *   RenderSystem.setShaderColor wrapped around the call does nothing to this quad; it lands on
	 *   whatever batch the render-type switch happens to flush at that moment (review-1 finding 3).</li>
	 *   <li>1.21.1: no colour parameter at all; blit draws immediately (BufferUploader.drawWithShader,
	 *   POSITION_TEX shader), so a shader colour does apply - but the blit leaves blending as it finds it,
	 *   usually OFF after the preceding fill/text batch, so the alpha part of the tint (every fade) was
	 *   ignored. Blending is switched on for the draw, the way vanilla's own faded blits do it.</li>
	 * </ul>
	 */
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
		// 1.21.2-1.21.5: no RenderPipeline yet (1.21.6), and every blit() takes a
		// Function<ResourceLocation, RenderType> first (RenderType::guiTextured is vanilla's own GUI
		// factory). The trailing int is the vertex colour - the tint, natively.
		graphics.blit(net.minecraft.client.renderer.RenderType::guiTextured, id, x, y, u, v, w, h, uWidth, vHeight, texWidth, texHeight, tint);
	}
	*///? } else {
	/*public static void blitTinted(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
	                               int w, int h, int uWidth, int vHeight, int texWidth, int texHeight, int tint) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		setShaderColorFromArgb(tint);
		graphics.blit(id, x, y, w, h, u, v, uWidth, vHeight, texWidth, texHeight);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? }

	//? if <1.21.2 {
	/*private static void setShaderColorFromArgb(int argb) {
		float a = ((argb >>> 24) & 0xFF) / 255f;
		float r = ((argb >> 16) & 0xFF) / 255f;
		float g = ((argb >> 8) & 0xFF) / 255f;
		float b = (argb & 0xFF) / 255f;
		RenderSystem.setShaderColor(r, g, b, a);
	}
	*///? }

	// ---- 2D translate push/pop (used to slide/offset a row or dot during its animation) ----

	//? if >=26.1 {
	public static void pushTranslate(GuiGraphicsExtractor graphics, float x, float y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
	}

	public static void pop(GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}
	//? } elif >=1.21.6 {
	/*public static void pushTranslate(GuiGraphics graphics, float x, float y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
	}

	public static void pop(GuiGraphics graphics) {
		graphics.pose().popMatrix();
	}
	*///? } else {
	/*public static void pushTranslate(GuiGraphics graphics, float x, float y) {
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0f);
	}

	public static void pop(GuiGraphics graphics) {
		graphics.pose().popPose();
	}
	*///? }

	/**
	 * push + translate(cx,cy) + rotate(radians) + scale(sx,sy) in one call, for the HUD dot/exclaim
	 * animation (the only place this mod rotates as well as translates/scales). 1.21.6+'s
	 * Matrix3x2fStack takes a plain float radians and a 2-arg scale directly, matching 26.2 exactly;
	 * the older 3D PoseStack needs a Quaternionf (com.mojang.math.Axis.ZP.rotation(radians), confirmed
	 * present via javap on the 1.21.1 node's minecraft-common.jar) and a 3-arg translate/scale (z=0/1).
	 */
	//? if >=26.1 {
	public static void pushTransform(GuiGraphicsExtractor graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(cx, cy);
		graphics.pose().rotate(radians);
		graphics.pose().scale(scaleX, scaleY);
	}
	//? } elif >=1.21.6 {
	/*public static void pushTransform(GuiGraphics graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(cx, cy);
		graphics.pose().rotate(radians);
		graphics.pose().scale(scaleX, scaleY);
	}
	*///? } else {
	/*public static void pushTransform(GuiGraphics graphics, float cx, float cy, float radians, float scaleX, float scaleY) {
		graphics.pose().pushPose();
		graphics.pose().translate(cx, cy, 0f);
		graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotation(radians));
		graphics.pose().scale(scaleX, scaleY, 1f);
	}
	*///? }

	// ---- Player face (avatar) drawing ----

	/**
	 * {@code PlayerFaceRenderer.draw(GuiGraphics, PlayerSkin, x, y, size, tint)} (1.21.3+) /
	 * {@code PlayerFaceExtractor.extractRenderState(GuiGraphicsExtractor, PlayerSkin, x, y, size, tint)}
	 * (26.2). The 1.21.1 node's PlayerFaceRenderer has no tint-accepting overload at all (javap: only
	 * the 5-arg draw(graphics, skin, x, y, size) exists there) - faked the same way as blitTinted.
	 * {@code skin} is left as {@code Object} and cast internally so this file never has to name
	 * {@code PlayerSkin} itself - its package also moved (client.resources -&gt; world.entity.player)
	 * at a different boundary (the 1.21.10 node) that is otherwise irrelevant here.
	 */
	//? if >=26.1 {
	public static void drawPlayerFace(GuiGraphicsExtractor graphics, Object skin, int x, int y, int size, int tint) {
		PlayerFaceExtractor.extractRenderState(graphics, (net.minecraft.world.entity.player.PlayerSkin) skin, x, y, size, tint);
	}
	//? } elif >=1.21.10 {
	/*public static void drawPlayerFace(GuiGraphics graphics, Object skin, int x, int y, int size, int tint) {
		PlayerFaceRenderer.draw(graphics, (net.minecraft.world.entity.player.PlayerSkin) skin, x, y, size, tint);
	}
	*///? } elif >=1.21.3 {
	/*public static void drawPlayerFace(GuiGraphics graphics, Object skin, int x, int y, int size, int tint) {
		PlayerFaceRenderer.draw(graphics, (net.minecraft.client.resources.PlayerSkin) skin, x, y, size, tint);
	}
	*///? } else {
	/*public static void drawPlayerFace(GuiGraphics graphics, Object skin, int x, int y, int size, int tint) {
		// Immediate-mode blits (see blitTinted): the face layer is drawn with blending as found, so it
		// has to be on for the fade-in's alpha to show; the hat layer turns it on/off by itself.
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		setShaderColorFromArgb(tint);
		PlayerFaceRenderer.draw(graphics, (net.minecraft.client.resources.PlayerSkin) skin, x, y, size);
		RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}
	*///? }
}
