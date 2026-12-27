package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.compat.Compat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif >=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }

import java.util.List;

public final class AboutScreen extends Screen {
	private static final int CONTENT_WIDTH = 260;
	private static final int PANEL_MARGIN = 12;
	private static final int PANEL_BG_RGB = 0x101010;
	private static final int PANEL_BG_BASE_ALPHA = 0xC0;
	private static final long FADE_IN_MS = 220;
	private static final long CLOSE_MS = 220;

	private static final String[] CARD_BODY_KEYS = {
		"screen.unusualachievements.about.line1",
		"screen.unusualachievements.about.line2",
		"screen.unusualachievements.about.line3",
		"screen.unusualachievements.about.line4"
	};

	private static final String[] THEMES_BODY_KEYS = {
		"screen.unusualachievements.themes.about.line1",
		"screen.unusualachievements.themes.about.line2",
		"screen.unusualachievements.themes.about.line3"
	};

	private final Screen parent;
	private final String[] bodyKeys;
	private final long openedAtMs = System.currentTimeMillis();
	private boolean closing;
	private long closeStartMs;
	private int panelHeight;

	private AboutScreen(Screen parent, String titleKey, String[] bodyKeys) {
		super(Compat.tr(titleKey));
		this.parent = parent;
		this.bodyKeys = bodyKeys;
	}

	public static AboutScreen forCard(Screen parent) {
		return new AboutScreen(parent, "screen.unusualachievements.about.title", CARD_BODY_KEYS);
	}

	public static AboutScreen forThemes(Screen parent) {
		return new AboutScreen(parent, "screen.unusualachievements.themes.about.title", THEMES_BODY_KEYS);
	}

	@Override
	protected void init() {
		panelHeight = measurePanelHeight();
		//? if >=1.18.2 {
		addRenderableWidget(ClientCompat.button(width / 2 - 40, contentTop() + panelHeight - 30, 80, 20,
			Compat.tr("screen.unusualachievements.card.close"), button -> onClose()));
		//? } else {
		/*addButton(ClientCompat.button(width / 2 - 40, contentTop() + panelHeight - 30, 80, 20,
			Compat.tr("screen.unusualachievements.card.close"), button -> onClose()));
		*///? }
	}

	private int contentTop() {
		return (height - panelHeight) / 2;
	}

	private int measurePanelHeight() {
		int y = 16;
		for (String key : bodyKeys) {
			y += font.split(Compat.tr(key), CONTENT_WIDTH).size() * font.lineHeight + 6;
		}
		return y + 34;
	}

	@Override
	public void onClose() {
		if (closing) {
			return;
		}
		closing = true;
		closeStartMs = System.currentTimeMillis();
	}

	@Override
	public void tick() {
		if (closing && System.currentTimeMillis() - closeStartMs >= CLOSE_MS) {
			ClientCompat.setScreen(minecraft, parent);
		}
	}

	//? if >=1.20.4 && <1.21.6 {
	/*@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float a) {
	}
	*///? }

	//? if >=26.4 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float a = graphics.partialTicks();
	*///? } elif >=26.1 {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
	//? } elif >=1.20.1 {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float a) {
	*///? } else {
	/*@Override
	public void render(PoseStack graphics, int mouseX, int mouseY, float a) {
	*///? }
		//? if >=1.20.4 && <1.21.6 {
		/*super.renderBackground(graphics, mouseX, mouseY, a);
		*///? } elif <1.20.4 {
		/*renderBackground(graphics);
		*///? }
		float alphaT;
		if (closing) {
			float t = Math.min(1f, (System.currentTimeMillis() - closeStartMs) / (float) CLOSE_MS);
			alphaT = 1f - easeInCubic(t);
		} else {
			float t = Math.min(1f, (System.currentTimeMillis() - openedAtMs) / (float) FADE_IN_MS);
			alphaT = easeOutCubic(t);
		}
		renderContent(graphics, mouseX, mouseY, a, (int) (alphaT * 255));
	}

	private static float easeOutCubic(float t) {
		float p = 1f - t;
		return 1f - p * p * p;
	}

	private static float easeInCubic(float t) {
		return t * t * t;
	}

	//? if >=26.1 {
	private void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, int alpha) {
	//? } elif >=1.20.1 {
	/*private void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float a, int alpha) {
	*///? } else {
	/*private void renderContent(PoseStack graphics, int mouseX, int mouseY, float a, int alpha) {
	*///? }
		int centerX = width / 2;
		int contentLeft = centerX - CONTENT_WIDTH / 2;
		int top = contentTop();
		int panelAlpha = alpha * PANEL_BG_BASE_ALPHA / 255;

		ClientCompat.fill(graphics, contentLeft - PANEL_MARGIN, top - PANEL_MARGIN,
			contentLeft + CONTENT_WIDTH + PANEL_MARGIN, top + panelHeight, (panelAlpha << 24) | PANEL_BG_RGB);

		ClientCompat.centeredText(graphics, font, getTitle(), centerX, top, (alpha << 24) | 0xE0E0E0);

		int y = top + 16;
		for (String key : bodyKeys) {
			y = drawWrapped(graphics, font, Compat.tr(key), contentLeft, y, CONTENT_WIDTH, (alpha << 24) | 0xCCCCCC);
			y += 6;
		}

		//? if >=26.4 {
		/*super.extractRenderState(graphics);
		*///? } elif >=26.1 {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		//? } else {
		/*super.render(graphics, mouseX, mouseY, a);
		*///? }
	}

	//? if >=26.1 {
	private static int drawWrapped(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
	//? } elif >=1.20.1 {
	/*private static int drawWrapped(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
	*///? } else {
	/*private static int drawWrapped(PoseStack graphics, Font font, Component text, int x, int y, int width, int color) {
	*///? }
		List<FormattedCharSequence> lines = font.split(text, width);
		for (FormattedCharSequence line : lines) {
			ClientCompat.text(graphics, font, line, x, y, color);
			y += font.lineHeight;
		}
		return y;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
