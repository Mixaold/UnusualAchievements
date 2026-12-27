package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.client.config.ModConfigManager;
import dev.semisaint.unusualachievements.client.keybind.ModKeyBindings;
import dev.semisaint.unusualachievements.client.overlay.UnlockOverlayState;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.core.CardTheme;
import dev.semisaint.unusualachievements.fabric.network.CardResponsePayload;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif >=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//? }

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AchievementCardScreen extends Screen {
	private static final int CARD_CANVAS_WIDTH = 260;
	private static final int CARD_CANVAS_HEIGHT = 210;
	private static final int AVATAR_SIZE = 32;
	private static final int MARGIN = 8;
	private static final int TITLE_AREA_HEIGHT = 18;
	private static final int FOOTER_HEIGHT = 26;

	private static final int PANEL_BG_RGB = 0x101010;
	private static final int PANEL_BG_BASE_ALPHA = 0xC0;
	private static final int SCRIM_ALPHA = 0x70;
	private static final int THEMES_BUTTON_WIDTH = 58;
	private static final long FADE_IN_MS = 220;

	private final CardResponsePayload data;
	private long openedAtMs = System.currentTimeMillis();
	private int cardLeft;
	private int cardTop;
	private String themeId;
	private int unseenThemeCount;
	private int themesButtonX;
	private int themesButtonY;
	private boolean openSoundPlayed;
	//? if <=1.16.5 {
	/*private AchievementEntryListWidget legacyList;
	*///? }

	public AchievementCardScreen(CardResponsePayload data) {
		super(Compat.lit(data.nickname().isEmpty() ? "Achievements" : data.nickname()));
		this.data = data;
		this.themeId = data.themeId();
	}

	private boolean isOwnCard() {
		return minecraft.player != null && minecraft.player.getUUID().equals(data.playerId());
	}

	private Set<String> unlockedIds() {
		Set<String> set = new HashSet<>();
		for (CardResponsePayload.UnlockedEntry e : data.unlocked()) {
			set.add(e.id());
		}
		return set;
	}

	//? if >=1.20.1 {
	@Override
	public void added() {
		openedAtMs = System.currentTimeMillis();
	}
	//? }

	@Override
	protected void init() {
		//? if <1.20.1 {
		/*openedAtMs = System.currentTimeMillis();
		*///? }
		cardLeft = (width - CARD_CANVAS_WIDTH) / 2;
		cardTop = (height - CARD_CANVAS_HEIGHT) / 2;

		int avatarTop = cardTop + TITLE_AREA_HEIGHT;
		PlayerAvatarWidget avatar = new PlayerAvatarWidget(cardLeft + MARGIN, avatarTop, AVATAR_SIZE, data.playerId());
		//? if >=1.18.2 {
		addRenderableWidget(avatar);
		//? } else {
		/*addButton(avatar);
		*///? }

		if (!data.unknownPlayer()) {
			int listTop = avatarTop + AVATAR_SIZE + MARGIN;
			int listBottom = cardTop + CARD_CANVAS_HEIGHT - FOOTER_HEIGHT;
			int listHeight = listBottom - listTop;
			AchievementEntryListWidget list = new AchievementEntryListWidget(
				minecraft, cardLeft + MARGIN, listTop, CARD_CANVAS_WIDTH - MARGIN * 2, listHeight, data.unlocked(),
				data.totalPlayers()
			);
			//? if >=1.18.2 {
			addRenderableWidget(list);
			//? } else {
			/*legacyList = list;
			addWidget(list);
			*///? }
		}

		//? if >=1.18.2 {
		addRenderableWidget(ClientCompat.button(cardLeft + CARD_CANVAS_WIDTH - 60 - MARGIN,
			cardTop + CARD_CANVAS_HEIGHT - FOOTER_HEIGHT + 4, 52, 20,
			Compat.tr("screen.unusualachievements.card.close"), button -> onClose()));
		//? } else {
		/*addButton(ClientCompat.button(cardLeft + CARD_CANVAS_WIDTH - 60 - MARGIN,
			cardTop + CARD_CANVAS_HEIGHT - FOOTER_HEIGHT + 4, 52, 20,
			Compat.tr("screen.unusualachievements.card.close"), button -> onClose()));
		*///? }

		if (isOwnCard()) {
			Set<String> unlocked = unlockedIds();
			List<String> seen = ModConfigManager.get().seenThemes;
			unseenThemeCount = 0;
			for (CardTheme theme : CardTheme.all()) {
				if (unlocked.contains(theme.requiredAchievement().path()) && !seen.contains(theme.id())) {
					unseenThemeCount++;
				}
			}
			themesButtonX = cardLeft;
			themesButtonY = cardTop + CARD_CANVAS_HEIGHT - FOOTER_HEIGHT + 4;
			//? if >=1.18.2 {
			addRenderableWidget(ClientCompat.button(themesButtonX, themesButtonY, THEMES_BUTTON_WIDTH, 20,
				Compat.tr("screen.unusualachievements.card.themes"),
				button -> ClientCompat.setScreen(minecraft, new ThemePickerScreen(this, themeId, unlockedIds(), id -> themeId = id))));
			//? } else {
			/*addButton(ClientCompat.button(themesButtonX, themesButtonY, THEMES_BUTTON_WIDTH, 20,
				Compat.tr("screen.unusualachievements.card.themes"),
				button -> ClientCompat.setScreen(minecraft, new ThemePickerScreen(this, themeId, unlockedIds(), id -> themeId = id))));
			*///? }
		}

		//? if >=1.18.2 {
		addRenderableWidget(ClientCompat.button(cardLeft + CARD_CANVAS_WIDTH - 16, cardTop - 4, 16, 16,
			Compat.lit("?"), button -> ClientCompat.setScreen(minecraft, AboutScreen.forCard(this))));
		//? } else {
		/*addButton(ClientCompat.button(cardLeft + CARD_CANVAS_WIDTH - 16, cardTop - 4, 16, 16,
			Compat.lit("?"), button -> ClientCompat.setScreen(minecraft, AboutScreen.forCard(this))));
		*///? }

		UnlockOverlayState.clear();
		if (!openSoundPlayed) {
			openSoundPlayed = true;
			ClientCompat.playPageTurn(minecraft, 1.0f, 0.4f);
		}
	}

	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (ModKeyBindings.OPEN_CARD.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}
	//? } else {
	/*@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (ModKeyBindings.OPEN_CARD.matches(keyCode, scanCode)) {
			onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///? }

	@Override
	public void onClose() {
		ClientCompat.setScreen(minecraft, null);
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
		float t = Math.min(1f, (System.currentTimeMillis() - openedAtMs) / (float) FADE_IN_MS);
		renderContent(graphics, mouseX, mouseY, a, (int) (easeOutCubic(t) * 255));
	}

	private static float easeOutCubic(float t) {
		float p = 1f - t;
		return 1f - p * p * p;
	}

	//? if >=26.1 {
	private void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, int alpha) {
	//? } elif >=1.20.1 {
	/*private void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float a, int alpha) {
	*///? } else {
	/*private void renderContent(PoseStack graphics, int mouseX, int mouseY, float a, int alpha) {
	*///? }
		int panelAlpha = alpha * PANEL_BG_BASE_ALPHA / 255;

		int panelLeft = cardLeft - MARGIN;
		int panelTop = cardTop - MARGIN;
		int panelRight = cardLeft + CARD_CANVAS_WIDTH + MARGIN;
		int panelBottom = cardTop + CARD_CANVAS_HEIGHT + MARGIN;
		ClientCompat.fill(graphics, panelLeft, panelTop, panelRight, panelBottom, (panelAlpha << 24) | PANEL_BG_RGB);

		CardThemeArt.draw(graphics, themeId, panelLeft, panelTop, panelRight - panelLeft, panelBottom - panelTop,
			(alpha << 24) | 0xFFFFFF);
		if (CardThemeArt.hasArt(themeId)) {
			ClientCompat.fill(graphics, panelLeft, panelTop, panelRight, panelBottom, (alpha * SCRIM_ALPHA / 255) << 24);
		}

		ClientCompat.text(graphics, font, Compat.tr("screen.unusualachievements.card.title"),
			cardLeft, cardTop, (alpha << 24) | 0xE0E0E0, true);

		//? if <=1.16.5 {
		/*if (legacyList != null) {
			legacyList.render(graphics, mouseX, mouseY, a);
		}
		*///? }
		//? if >=26.4 {
		/*super.extractRenderState(graphics);
		*///? } elif >=26.1 {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		//? } else {
		/*super.render(graphics, mouseX, mouseY, a);
		*///? }

		int avatarTop = cardTop + TITLE_AREA_HEIGHT;
		CardThemeArt.drawFrame(graphics, themeId, cardLeft + MARGIN, avatarTop, AVATAR_SIZE,
			(alpha << 24) | 0xFFFFFF);
		drawThemesBadge(graphics, alpha);

		int nameX = cardLeft + MARGIN + AVATAR_SIZE + MARGIN;
		int nameY = avatarTop + AVATAR_SIZE / 2 - font.lineHeight / 2;
		String nickname = data.nickname().isEmpty() ? "?" : data.nickname();
		ClientCompat.text(graphics, font, Compat.lit(nickname), nameX, nameY, (alpha << 24) | 0xFFFFFF, true);

		int messageY = avatarTop + AVATAR_SIZE + MARGIN;
		if (data.unknownPlayer()) {
			ClientCompat.text(graphics, font, Compat.tr("screen.unusualachievements.card.unknown_player"),
				cardLeft + MARGIN, messageY, (alpha << 24) | 0xCCCCCC, true);
		} else if (data.unlocked().isEmpty()) {
			ClientCompat.text(graphics, font, Compat.tr("screen.unusualachievements.card.no_achievements"),
				cardLeft + MARGIN, messageY, (alpha << 24) | 0xCCCCCC, true);
		}
	}

	//? if >=26.1 {
	private void drawThemesBadge(GuiGraphicsExtractor graphics, int alpha) {
	//? } elif >=1.20.1 {
	/*private void drawThemesBadge(GuiGraphics graphics, int alpha) {
	*///? } else {
	/*private void drawThemesBadge(PoseStack graphics, int alpha) {
	*///? }
		if (unseenThemeCount <= 0) {
			return;
		}
		Component label = Compat.lit(Integer.toString(unseenThemeCount));
		int textWidth = font.width(label);
		int badgeWidth = Math.max(textWidth + 6, 11);
		int badgeHeight = 11;
		int left = themesButtonX + THEMES_BUTTON_WIDTH - badgeWidth + 3;
		int top = themesButtonY - 4;

		ClientCompat.fill(graphics, left - 1, top - 1, left + badgeWidth + 1, top + badgeHeight + 1, (alpha << 24) | 0x1A0A08);
		ClientCompat.fill(graphics, left, top, left + badgeWidth, top + badgeHeight, (alpha << 24) | 0xC42B22);
		ClientCompat.fill(graphics, left, top, left + badgeWidth, top + 1, (alpha << 24) | 0xE8574C);
		ClientCompat.text(graphics, font, label, left + (badgeWidth - textWidth) / 2, top + 2, (alpha << 24) | 0xFFFFFF, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
