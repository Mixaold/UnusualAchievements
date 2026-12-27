package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.fabric.network.CardResponsePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif >=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///? } else {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///? }

import java.util.Collections;
import java.util.List;

public final class AchievementEntryListWidget
//? if >=1.21.10 {
	extends ObjectSelectionList<AchievementEntryListWidget.Entry> {
//? } else {
/*	extends VariableHeightSelectionList<AchievementEntryListWidget.Entry> {
*///? }
	private static final int SCROLL_RATE_BASIS = 24;

	//? if >=1.21.10 {
	public AchievementEntryListWidget(
		Minecraft minecraft, int x, int y, int width, int height,
		List<CardResponsePayload.UnlockedEntry> entries, int totalPlayers
	) {
		super(minecraft, width, height, y, SCROLL_RATE_BASIS);
		this.setX(x);
		int wrapWidth = getRowWidth() - 14;
		int index = 0;
		for (CardResponsePayload.UnlockedEntry entry : entries) {
			Entry e = new Entry(minecraft, entry, index, wrapWidth, totalPlayers);
			this.addEntry(e, e.height());
			index++;
		}
	}
	//? } else {
	/*public AchievementEntryListWidget(
		Minecraft minecraft, int x, int y, int width, int height,
		List<CardResponsePayload.UnlockedEntry> entries, int totalPlayers
	) {
		super(minecraft, width, height, y, SCROLL_RATE_BASIS);
		this.positionLeft(x);
		int wrapWidth = getRowWidth() - 14;
		int index = 0;
		for (CardResponsePayload.UnlockedEntry entry : entries) {
			this.addEntry(new Entry(minecraft, entry, index, wrapWidth, totalPlayers));
			index++;
		}
	}
	*///? }

	@Override
	public int getRowWidth() {
		//? if >=26.1 {
		return this.getWidth() - 4 * scrollbarWidth() - 8;
		//? } elif >=1.20.4 {
		/*return this.getWidth() - 4 * SCROLLBAR_WIDTH - 8;
		*///? } else {
		/*return this.listWidth() - 32;
		*///? }
	}

	//? if <1.20.4 {
	/*@Override
	protected int getScrollbarPosition() {
		return this.listX() + this.listWidth() - 6;
	}
	*///? }

	//? if <1.21.10 {
	/*@Override
	protected int rowHeight(Entry entry) {
		return entry.height();
	}
	*///? }

	public static final class Entry extends ObjectSelectionList.Entry<Entry> {
		private static final long STAGGER_DELAY_MS = 70L;
		private static final long FADE_DURATION_MS = 260L;
		private static final int SLIDE_DISTANCE = 10;
		private static final int PLATE_ALPHA = 0xB8;
		private static final int PLATE_EDGE_ALPHA = 0x66;
		private static final int TEXT_TOP_PAD = 5;
		private static final int TEXT_BOTTOM_PAD = 7;

		private final Minecraft minecraft;
		private final long createdAtMs = System.currentTimeMillis();
		private final int index;
		private final String name;

		private final List<FormattedCharSequence> nameLines;
		private final List<FormattedCharSequence> descLines;
		private final List<FormattedCharSequence> flavorLines;
		private final List<FormattedCharSequence> rarityLines;
		private final int rowHeight;

		Entry(Minecraft minecraft, CardResponsePayload.UnlockedEntry data, int index, int wrapWidth,
		      int totalPlayers) {
			this.minecraft = minecraft;
			this.index = index;
			this.name = data.secretName();

			this.nameLines = minecraft.font.split(Compat.lit(data.secretName()), wrapWidth);
			this.descLines = minecraft.font.split(Compat.lit(data.secretDescription()), wrapWidth);
			this.flavorLines = data.flavorText().isEmpty()
				? Collections.<FormattedCharSequence>emptyList()
				: minecraft.font.split(Compat.lit(data.flavorText()).copy().withStyle(ChatFormatting.ITALIC), wrapWidth);
			this.rarityLines = buildRarity(minecraft, data, wrapWidth, totalPlayers);

			int totalLines = nameLines.size() + descLines.size() + flavorLines.size() + rarityLines.size();
			this.rowHeight = totalLines * minecraft.font.lineHeight + TEXT_TOP_PAD + TEXT_BOTTOM_PAD;
		}

		private static List<FormattedCharSequence> buildRarity(Minecraft minecraft, CardResponsePayload.UnlockedEntry data,
		                                                       int wrapWidth, int totalPlayers) {
			if (data.rarityKey().isEmpty()) {
				return Collections.emptyList();
			}
			String line = Compat.tr(data.rarityKey(), formatCount(data.rarityValue())).getString();
			if (data.rarityPercentable()) {
				line += Compat.tr("rarity.unusualachievements.percent",
					formatPercent(100.0 / data.rarityValue())).getString();
			}
			if (totalPlayers > 1) {
				line += Compat.tr("rarity.unusualachievements.among_players",
					data.rarityCount(), totalPlayers).getString();
			}
			return minecraft.font.split(Compat.lit(line), wrapWidth);
		}

		private static String formatPercent(double percent) {
			String text;
			if (percent >= 10) {
				text = String.format("%.0f", percent);
			} else if (percent >= 1) {
				text = String.format("%.1f", percent);
			} else if (percent >= 0.1) {
				text = String.format("%.2f", percent);
			} else {
				text = String.format("%.3f", percent);
			}
			return text.replace('.', ',');
		}

		private static String formatCount(long value) {
			String digits = Long.toString(value);
			StringBuilder out = new StringBuilder();
			for (int i = 0; i < digits.length(); i++) {
				if (i > 0 && (digits.length() - i) % 3 == 0) {
					out.append('\u2009');
				}
				out.append(digits.charAt(i));
			}
			return out.toString();
		}

		int height() {
			return rowHeight;
		}

		//? if >=26.4 {
		/*@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			long elapsed = System.currentTimeMillis() - createdAtMs - index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) return;
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, getX(), getY(), getWidth(), getHeight(), alphaT, yOffset);
		}
		*///? } elif >=26.1 {
		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			long elapsed = System.currentTimeMillis() - createdAtMs - index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) return;
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, getX(), getY(), getWidth(), getHeight(), alphaT, yOffset);
		}
		//? } elif >=1.21.10 {
		/*@Override
		public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
			long elapsed = System.currentTimeMillis() - createdAtMs - index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) return;
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, getX(), getY(), getWidth(), getHeight(), alphaT, yOffset);
		}
		*///? } elif >=1.20.1 {
		/*@Override
		public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
		                   int mouseX, int mouseY, boolean hovered, float partialTick) {
			long elapsed = System.currentTimeMillis() - createdAtMs - this.index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) return;
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, left - 2, top - 2, width, height + 4, alphaT, yOffset);
		}
		*///? } else {
		/*@Override
		public void render(PoseStack graphics, int index, int top, int left, int width, int height,
		                   int mouseX, int mouseY, boolean hovered, float partialTick) {
			long elapsed = System.currentTimeMillis() - createdAtMs - this.index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) return;
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, left - 2, top - 2, width, height + 4, alphaT, yOffset);
		}
		*///? }

		//? if >=26.1 {
		private void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float alphaT, int yOffset) {
		//? } elif >=1.20.1 {
		/*private void draw(GuiGraphics graphics, int x, int y, int width, int height, float alphaT, int yOffset) {
		*///? } else {
		/*private void draw(PoseStack graphics, int x, int y, int width, int height, float alphaT, int yOffset) {
		*///? }
			int alpha = (int) (alphaT * 255);
			ClientCompat.pushTranslate(graphics, 0, yOffset);

			int left = x - 3;
			int right = x + width + 3;
			int top = y;
			int bottom = y + height - 2;
			ClientCompat.fill(graphics, left, top, right, bottom, (alpha * PLATE_ALPHA / 255) << 24);
			ClientCompat.fill(graphics, left, top, right, top + 1, (alpha * PLATE_EDGE_ALPHA / 255) << 24 | 0xFFFFFF);

			int contentX = x + 2;
			int contentY = y + TEXT_TOP_PAD;
			contentY = drawLines(graphics, nameLines, contentX, contentY, (alpha << 24) | 0xFFD700);
			contentY = drawLines(graphics, descLines, contentX, contentY, (alpha << 24) | 0xAAAAAA);
			contentY = drawLines(graphics, flavorLines, contentX, contentY, (alpha << 24) | 0x8FA8B8);
			drawLines(graphics, rarityLines, contentX, contentY, (alpha << 24) | 0x77A06B);
			ClientCompat.pop(graphics);
		}

		//? if >=26.1 {
		private int drawLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
		//? } elif >=1.20.1 {
		/*private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
		*///? } else {
		/*private int drawLines(PoseStack graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
		*///? }
			for (FormattedCharSequence line : lines) {
				ClientCompat.text(graphics, minecraft.font, line, x, y, color, true);
				y += minecraft.font.lineHeight;
			}
			return y;
		}

		private static float clamp01(float v) {
			return Math.max(0f, Math.min(1f, v));
		}

		private static float easeOutCubic(float t) {
			float p = 1f - t;
			return 1f - p * p * p;
		}

		//? if >=1.18.2 {
		@Override
		public Component getNarration() {
			return Compat.lit(name);
		}
		//? }
	}
}
