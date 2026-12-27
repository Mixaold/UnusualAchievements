package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.client.config.ModConfigManager;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.core.CardTheme;
import dev.semisaint.unusualachievements.fabric.network.NetworkingInit;
import dev.semisaint.unusualachievements.fabric.network.SelectThemePayload;
import dev.semisaint.unusualachievements.util.Guard;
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
import net.minecraft.client.input.MouseButtonEvent;
//? }

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class ThemePickerScreen extends Screen {
	private static final int TILE_W = 78;
	private static final int TILE_H = 63;
	private static final int GAP = 8;
	private static final int COLUMNS = 5;

	private static final int PANEL_PAD = 14;
	private static final int TITLE_AREA = 28;
	private static final int FOOTER_AREA = 36;
	private static final int PANEL_BG_RGB = 0x101010;
	private static final int PANEL_BG_BASE_ALPHA = 0xC0;
	private static final int PANEL_EDGE_RGB = 0x3A3A3A;

	private static final int LOCKED_TINT = 0xFF4A4A4A;
	private static final int SELECTED_BORDER_RGB = 0xFFD700;
	private static final int HOVER_BORDER_RGB = 0xB8B8B8;
	private static final int IDLE_BORDER_RGB = 0x2A2A2A;

	private static final long FADE_IN_MS = 220;
	private static final long CLOSE_MS = 220;
	private static final long SELECT_ANIM_MS = 420;
	private static final int SELECT_RING_TRAVEL = 9;

	private static final Guard.Site SELECT_SITE = new Guard.Site("theme select click");

	private final Screen parent;
	private final Set<String> unlockedAchievements;
	private final Consumer<String> onThemeChosen;
	private final List<Tile> tiles = new ArrayList<>();
	private long openedAtMs = System.currentTimeMillis();
	private String selectedThemeId;
	private Tile hovered;
	private boolean closing;
	private long closeStartMs;
	private boolean openSoundPlayed;
	private Tile selectAnimTile;
	private long selectAnimStartMs;

	private int panelLeft;
	private int panelTop;
	private int panelWidth;
	private int panelHeight;

	public ThemePickerScreen(Screen parent, String selectedThemeId, Set<String> unlockedAchievements,
	                         Consumer<String> onThemeChosen) {
		super(Compat.tr("screen.unusualachievements.themes.title"));
		this.parent = parent;
		this.selectedThemeId = selectedThemeId;
		this.unlockedAchievements = unlockedAchievements;
		this.onThemeChosen = onThemeChosen;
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
		tiles.clear();
		List<Tile> pending = new ArrayList<>();
		pending.add(new Tile(CardTheme.NONE, true));
		for (CardTheme theme : CardTheme.all()) {
			pending.add(new Tile(theme.id(), unlockedAchievements.contains(theme.requiredAchievement().path())));
		}

		int rows = (pending.size() + COLUMNS - 1) / COLUMNS;
		int gridWidth = COLUMNS * TILE_W + (COLUMNS - 1) * GAP;
		int rowPitch = TILE_H + GAP + font.lineHeight;
		int gridHeight = rows * rowPitch - GAP;

		panelWidth = gridWidth + PANEL_PAD * 2;
		panelHeight = TITLE_AREA + gridHeight + FOOTER_AREA;
		panelLeft = Math.max(0, (width - panelWidth) / 2);
		panelTop = Math.max(0, (height - panelHeight) / 2);

		int gridLeft = panelLeft + PANEL_PAD;
		int gridTop = panelTop + TITLE_AREA;
		for (int i = 0; i < pending.size(); i++) {
			Tile tile = pending.get(i);
			tile.x = gridLeft + (i % COLUMNS) * (TILE_W + GAP);
			tile.y = gridTop + (i / COLUMNS) * rowPitch;
			tiles.add(tile);
		}

		markEarnedThemesSeen();

		//? if >=1.18.2 {
		addRenderableWidget(ClientCompat.button(panelLeft + panelWidth / 2 - 40,
			Math.min(panelTop + panelHeight - 28, height - 26), 80, 20,
			Compat.tr("screen.unusualachievements.card.close"), b -> onClose()));
		addRenderableWidget(ClientCompat.button(panelLeft + panelWidth - 20, panelTop + 4, 16, 16,
			Compat.lit("?"), b -> ClientCompat.setScreen(minecraft, AboutScreen.forThemes(this))));
		//? } else {
		/*addButton(ClientCompat.button(panelLeft + panelWidth / 2 - 40,
			Math.min(panelTop + panelHeight - 28, height - 26), 80, 20,
			Compat.tr("screen.unusualachievements.card.close"), b -> onClose()));
		addButton(ClientCompat.button(panelLeft + panelWidth - 20, panelTop + 4, 16, 16,
			Compat.lit("?"), b -> ClientCompat.setScreen(minecraft, AboutScreen.forThemes(this))));
		*///? }

		if (!openSoundPlayed) {
			openSoundPlayed = true;
			ClientCompat.playPageTurn(minecraft, 1.15f, 0.35f);
		}
	}

	private void markEarnedThemesSeen() {
		List<String> seen = ModConfigManager.get().seenThemes;
		boolean changed = false;
		for (Tile tile : tiles) {
			if (tile.unlocked && !CardTheme.NONE.equals(tile.themeId) && !seen.contains(tile.themeId)) {
				seen.add(tile.themeId);
				changed = true;
			}
		}
		if (changed) {
			ModConfigManager.save();
		}
	}

	@Override
	public void onClose() {
		if (closing) {
			return;
		}
		closing = true;
		closeStartMs = System.currentTimeMillis();
		ClientCompat.playPageTurn(minecraft, 0.85f, 0.35f);
	}

	@Override
	public void tick() {
		if (closing && System.currentTimeMillis() - closeStartMs >= CLOSE_MS) {
			ClientCompat.setScreen(minecraft, parent);
		}
	}

	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
	//? } else {
	/*@Override
	public boolean mouseClicked(double mx, double my, int button) {
	*///? }
		Guard.run(SELECT_SITE, () -> {
			if (closing) {
				return;
			}
			Tile tile = tileAt(mx, my);
			if (tile == null) {
				return;
			}
			if (!tile.unlocked) {
				ClientCompat.playButtonClick(minecraft, 0.5f, 0.5f);
				return;
			}
			if (tile.themeId.equals(selectedThemeId)) {
				ClientCompat.playButtonClick(minecraft, 1.0f, 0.35f);
				return;
			}
			selectedThemeId = tile.themeId;
			selectAnimTile = tile;
			selectAnimStartMs = System.currentTimeMillis();
			ClientCompat.playLoomSelect(minecraft, 1.0f, 0.9f);
			onThemeChosen.accept(tile.themeId);
			NetworkingInit.sendToServerSelectTheme(new SelectThemePayload(tile.themeId));
		});
		//? if >=1.21.9 {
		return super.mouseClicked(event, doubleClick);
		//? } else {
		/*return super.mouseClicked(mx, my, button);
		*///? }
	}

	private Tile tileAt(double mouseX, double mouseY) {
		for (Tile tile : tiles) {
			if (mouseX >= tile.x && mouseX < tile.x + TILE_W && mouseY >= tile.y && mouseY < tile.y + TILE_H) {
				return tile;
			}
		}
		return null;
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
		int alpha = (int) (alphaT * 255);

		ClientCompat.fill(graphics, panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight,
			((alpha * PANEL_BG_BASE_ALPHA / 255) << 24) | PANEL_BG_RGB);
		ClientCompat.fill(graphics, panelLeft, panelTop, panelLeft + panelWidth, panelTop + 1, (alpha << 24) | PANEL_EDGE_RGB);

		ClientCompat.centeredText(graphics, font, getTitle(), panelLeft + panelWidth / 2, panelTop + 10, (alpha << 24) | 0xE0E0E0);

		hovered = closing ? null : tileAt(mouseX, mouseY);
		for (Tile tile : tiles) {
			drawTile(graphics, tile, alpha);
		}
		//? if >=26.4 {
		/*super.extractRenderState(graphics);
		*///? } elif >=26.1 {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		//? } else {
		/*super.render(graphics, mouseX, mouseY, a);
		*///? }

		if (hovered != null) {
			drawTooltip(graphics, hovered, mouseX, mouseY, alpha);
		}
	}

	private static float easeOutCubic(float t) {
		float p = 1f - t;
		return 1f - p * p * p;
	}

	private static float easeInCubic(float t) {
		return t * t * t;
	}

	//? if >=26.1 {
	private void drawTooltip(GuiGraphicsExtractor graphics, Tile tile, int mouseX, int mouseY, int alpha) {
	//? } elif >=1.20.1 {
	/*private void drawTooltip(GuiGraphics graphics, Tile tile, int mouseX, int mouseY, int alpha) {
	*///? } else {
	/*private void drawTooltip(PoseStack graphics, Tile tile, int mouseX, int mouseY, int alpha) {
	*///? }
		List<Component> lines = new ArrayList<>(2);
		Component name = themeName(tile);
		if (font.width(name) > TILE_W) {
			lines.add(name);
		}
		if (!tile.unlocked) {
			lines.add(Compat.tr("screen.unusualachievements.themes.locked"));
		}
		if (lines.isEmpty()) {
			return;
		}

		int boxWidth = 0;
		for (Component line : lines) {
			boxWidth = Math.max(boxWidth, font.width(line));
		}
		int boxHeight = lines.size() * font.lineHeight;
		int tipX = Math.min(mouseX + 8, width - boxWidth - 6);
		int tipY = Math.max(mouseY - 4 - boxHeight, 2);

		ClientCompat.fill(graphics, tipX - 3, tipY - 3, tipX + boxWidth + 3, tipY + boxHeight + 2, (alpha * 0xE0 / 255) << 24);
		int y = tipY;
		for (int i = 0; i < lines.size(); i++) {
			int color = (!tile.unlocked && i == lines.size() - 1) ? 0xE8C46A : 0xE0E0E0;
			ClientCompat.text(graphics, font, lines.get(i), tipX, y, (alpha << 24) | color);
			y += font.lineHeight;
		}
	}

	private static Component themeName(Tile tile) {
		return CardTheme.NONE.equals(tile.themeId)
			? Compat.tr("screen.unusualachievements.themes.none")
			: Compat.tr("theme.unusualachievements." + tile.themeId);
	}

	//? if >=26.1 {
	private void drawTile(GuiGraphicsExtractor graphics, Tile tile, int alpha) {
	//? } elif >=1.20.1 {
	/*private void drawTile(GuiGraphics graphics, Tile tile, int alpha) {
	*///? } else {
	/*private void drawTile(PoseStack graphics, Tile tile, int alpha) {
	*///? }
		boolean selected = tile.themeId.equals(selectedThemeId);
		float pick = selectProgress(tile);

		int borderRgb = selected ? SELECTED_BORDER_RGB : (tile == hovered ? HOVER_BORDER_RGB : IDLE_BORDER_RGB);
		int inset = 2 + (pick > 0f ? Math.round(2f * (1f - easeOutCubic(pick))) : 0);
		ClientCompat.fill(graphics, tile.x - inset, tile.y - inset, tile.x + TILE_W + inset, tile.y + TILE_H + inset,
			(alpha << 24) | borderRgb);

		if (CardTheme.NONE.equals(tile.themeId)) {
			ClientCompat.fill(graphics, tile.x, tile.y, tile.x + TILE_W, tile.y + TILE_H, (alpha << 24) | 0x101010);
		} else {
			int artTint = tile.unlocked ? ((alpha << 24) | 0xFFFFFF) : ((alpha << 24) | (LOCKED_TINT & 0xFFFFFF));
			CardThemeArt.draw(graphics, tile.themeId, tile.x, tile.y, TILE_W, TILE_H, artTint);
		}

		if (!tile.unlocked) {
			ClientCompat.fill(graphics, tile.x, tile.y, tile.x + TILE_W, tile.y + TILE_H, (alpha * 0x70 / 255) << 24);
			drawLock(graphics, tile.x + TILE_W / 2, tile.y + TILE_H / 2, alpha);
		}

		if (pick > 0f) {
			drawPickFlourish(graphics, tile, pick, alpha);
		}

		ClientCompat.centeredText(graphics, font, ellipsized(themeName(tile)), tile.x + TILE_W / 2, tile.y + TILE_H + 3,
			(alpha << 24) | (tile.unlocked ? (selected ? SELECTED_BORDER_RGB : 0xD8D8D8) : 0x7A7A7A));
	}

	private Component ellipsized(Component name) {
		String text = name.getString();
		if (font.width(text) <= TILE_W) {
			return name;
		}
		String ellipsis = "...";
		String head = font.plainSubstrByWidth(text, TILE_W - font.width(ellipsis));
		return Compat.lit(ClientCompat.stripTrailing(head) + ellipsis);
	}

	private float selectProgress(Tile tile) {
		if (selectAnimTile != tile) {
			return 0f;
		}
		float t = (System.currentTimeMillis() - selectAnimStartMs) / (float) SELECT_ANIM_MS;
		if (t >= 1f) {
			selectAnimTile = null;
			return 0f;
		}
		return Math.max(t, 0.0001f);
	}

	//? if >=26.1 {
	private void drawPickFlourish(GuiGraphicsExtractor graphics, Tile tile, float progress, int alpha) {
	//? } elif >=1.20.1 {
	/*private void drawPickFlourish(GuiGraphics graphics, Tile tile, float progress, int alpha) {
	*///? } else {
	/*private void drawPickFlourish(PoseStack graphics, Tile tile, float progress, int alpha) {
	*///? }
		int flashAlpha = (int) (alpha * 0.45f * (1f - progress));
		if (flashAlpha > 0) {
			ClientCompat.fill(graphics, tile.x, tile.y, tile.x + TILE_W, tile.y + TILE_H, (flashAlpha << 24) | 0xFFFFFF);
		}

		int travel = Math.round(easeOutCubic(progress) * SELECT_RING_TRAVEL);
		int ringAlpha = (int) (alpha * (1f - progress));
		if (ringAlpha <= 0) {
			return;
		}
		int left = tile.x - 2 - travel;
		int top = tile.y - 2 - travel;
		int right = tile.x + TILE_W + 2 + travel;
		int bottom = tile.y + TILE_H + 2 + travel;
		int ring = (ringAlpha << 24) | SELECTED_BORDER_RGB;
		ClientCompat.fill(graphics, left, top, right, top + 1, ring);
		ClientCompat.fill(graphics, left, bottom - 1, right, bottom, ring);
		ClientCompat.fill(graphics, left, top, left + 1, bottom, ring);
		ClientCompat.fill(graphics, right - 1, top, right, bottom, ring);
	}

	//? if >=26.1 {
	private void drawLock(GuiGraphicsExtractor graphics, int cx, int cy, int alpha) {
	//? } elif >=1.20.1 {
	/*private void drawLock(GuiGraphics graphics, int cx, int cy, int alpha) {
	*///? } else {
	/*private void drawLock(PoseStack graphics, int cx, int cy, int alpha) {
	*///? }
		int metal = (alpha << 24) | 0xDCDCDC;
		int shadow = (alpha << 24) | 0x2A2A2A;
		ClientCompat.fill(graphics, cx - 5, cy - 9, cx + 5, cy - 7, metal);
		ClientCompat.fill(graphics, cx - 5, cy - 7, cx - 3, cy - 2, metal);
		ClientCompat.fill(graphics, cx + 3, cy - 7, cx + 5, cy - 2, metal);
		ClientCompat.fill(graphics, cx - 8, cy - 3, cx + 8, cy + 8, shadow);
		ClientCompat.fill(graphics, cx - 7, cy - 2, cx + 7, cy + 7, metal);
		ClientCompat.fill(graphics, cx - 1, cy + 1, cx + 1, cy + 5, shadow);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static final class Tile {
		private final String themeId;
		private final boolean unlocked;
		private int x;
		private int y;

		private Tile(String themeId, boolean unlocked) {
			this.themeId = themeId;
			this.unlocked = unlocked;
		}
	}
}
