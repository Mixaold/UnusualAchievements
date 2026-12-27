package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.core.AchievementDefinition;
import dev.semisaint.unusualachievements.core.AchievementRegistry;
import dev.semisaint.unusualachievements.core.AchievementRule;
import dev.semisaint.unusualachievements.core.CustomEventRule;
import dev.semisaint.unusualachievements.core.LocalizedText;
import dev.semisaint.unusualachievements.core.StatThresholdRule;
import dev.semisaint.unusualachievements.fabric.network.DevForceUnlockPayload;
import dev.semisaint.unusualachievements.fabric.network.NetworkingInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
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
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//? }

import java.util.Collection;
import java.util.List;

public final class DevAchievementListScreen extends Screen {
	private static final int MARGIN = 20;
	private static final int LIST_TOP = MARGIN + 14;
	private static final int FOOTER_HEIGHT = 24;
	//? if <=1.16.5 {
	/*private EntryList legacyList;
	*///? }

	public DevAchievementListScreen() {
		super(Compat.lit("Achievement Pool (dev)"));
	}

	@Override
	protected void init() {
		String locale = minecraft.options.languageCode;
		int listHeight = height - LIST_TOP - FOOTER_HEIGHT;
		EntryList list = new EntryList(minecraft, width, listHeight, LIST_TOP, AchievementRegistry.all(), locale);
		//? if >=1.18.2 {
		addRenderableWidget(list);
		addRenderableWidget(ClientCompat.button(width / 2 - 40, height - MARGIN, 80, 20,
			Compat.tr("screen.unusualachievements.card.close"), button -> onClose()));
		//? } else {
		/*legacyList = list;
		addWidget(list);
		addButton(ClientCompat.button(width / 2 - 40, height - MARGIN, 80, 20,
			Compat.tr("screen.unusualachievements.card.close"), button -> onClose()));
		*///? }
	}

	//? if >=26.4 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
	*///? } elif >=26.1 {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
	//? } elif >=1.20.1 {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float a) {
		super.render(graphics, mouseX, mouseY, a);
	*///? } else {
	/*@Override
	public void render(PoseStack graphics, int mouseX, int mouseY, float a) {
		renderBackground(graphics);
		//? if <=1.16.5 {
		if (legacyList != null) legacyList.render(graphics, mouseX, mouseY, a);
		//? }
		super.render(graphics, mouseX, mouseY, a);
	*///? }
		ClientCompat.text(graphics, font, getTitle(), MARGIN, MARGIN, 0xFFFFFFFF);
	}

	private static String conditionText(AchievementRule rule) {
		if (rule instanceof StatThresholdRule) {
			StatThresholdRule stat = (StatThresholdRule) rule;
			return "condition: vanilla stat \"" + stat.vanillaCustomStatPath() + "\" >= " + stat.threshold();
		}
		if (rule instanceof CustomEventRule) {
			CustomEventRule custom = (CustomEventRule) rule;
			return "condition: " + custom.description();
		}
		return "condition: unknown";
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static final class EntryList
	//? if >=1.21.10 {
		extends ObjectSelectionList<EntryList.Row> {
	//? } else {
	/*	extends VariableHeightSelectionList<EntryList.Row> {
	*///? }
		private static final int SCROLL_RATE_BASIS = 24;

		//? if >=1.21.10 {
		EntryList(Minecraft minecraft, int width, int height, int y, Collection<AchievementDefinition> definitions, String locale) {
			super(minecraft, width, height, y, SCROLL_RATE_BASIS);
			int wrapWidth = getRowWidth() - 4;
			for (AchievementDefinition definition : definitions) {
				Row row = new Row(minecraft, definition, locale, wrapWidth);
				addEntry(row, row.height());
			}
		}
		//? } else {
		/*EntryList(Minecraft minecraft, int width, int height, int y, Collection<AchievementDefinition> definitions, String locale) {
			super(minecraft, width, height, y, SCROLL_RATE_BASIS);
			int wrapWidth = getRowWidth() - 4;
			for (AchievementDefinition definition : definitions) {
				addEntry(new Row(minecraft, definition, locale, wrapWidth));
			}
		}

		@Override
		protected int rowHeight(Row row) {
			return row.height();
		}
		*///? }

		@Override
		public int getRowWidth() {
			//? if >=26.1 {
			return getWidth() - 4 * scrollbarWidth() - 8;
			//? } elif >=1.20.4 {
			/*return getWidth() - 4 * SCROLLBAR_WIDTH - 8;
			*///? } else {
			/*return listWidth() - 32;
			*///? }
		}

		final class Row extends ObjectSelectionList.Entry<Row> {
			private final Minecraft minecraft;
			private final String achievementId;
			private final List<FormattedCharSequence> titleLines;
			private final List<FormattedCharSequence> descLines;
			private final List<FormattedCharSequence> conditionLines;
			private final int rowHeight;

			Row(Minecraft minecraft, AchievementDefinition definition, String locale, int wrapWidth) {
				this.minecraft = minecraft;
				this.achievementId = definition.id().path();
				LocalizedText text = definition.textFor(locale);
				this.titleLines = minecraft.font.split(Compat.lit("[" + achievementId + "] " + text.name()), wrapWidth);
				this.descLines = minecraft.font.split(Compat.lit(text.description()), wrapWidth);
				this.conditionLines = minecraft.font.split(Compat.lit(conditionText(definition.rule())), wrapWidth);
				int totalLines = titleLines.size() + descLines.size() + conditionLines.size();
				this.rowHeight = totalLines * minecraft.font.lineHeight + 10;
			}

			int height() {
				return rowHeight;
			}

			//? if >=26.4 {
			/*@Override
			public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
				int titleColor = hovered ? 0xFFFFFFFF : 0xFFFFD700;
				int y = getContentY();
				y = drawLines(graphics, titleLines, getContentX(), y, titleColor);
				y = drawLines(graphics, descLines, getContentX(), y, 0xFFAAAAAA);
				drawLines(graphics, conditionLines, getContentX(), y, 0xFF77CCFF);
			}
			*///? } elif >=26.1 {
			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
				int titleColor = hovered ? 0xFFFFFFFF : 0xFFFFD700;
				int y = getContentY();
				y = drawLines(graphics, titleLines, getContentX(), y, titleColor);
				y = drawLines(graphics, descLines, getContentX(), y, 0xFFAAAAAA);
				drawLines(graphics, conditionLines, getContentX(), y, 0xFF77CCFF);
			}
			//? } elif >=1.21.10 {
			/*@Override
			public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
				int titleColor = hovered ? 0xFFFFFFFF : 0xFFFFD700;
				int y = getContentY();
				y = drawLines(graphics, titleLines, getContentX(), y, titleColor);
				y = drawLines(graphics, descLines, getContentX(), y, 0xFFAAAAAA);
				drawLines(graphics, conditionLines, getContentX(), y, 0xFF77CCFF);
			}
			*///? } elif >=1.20.1 {
			/*@Override
			public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
			                   int mouseX, int mouseY, boolean hovered, float partialTick) {
				int titleColor = EntryList.this.getHovered() == this ? 0xFFFFFFFF : 0xFFFFD700;
				int y = top;
				y = drawLines(graphics, titleLines, left, y, titleColor);
				y = drawLines(graphics, descLines, left, y, 0xFFAAAAAA);
				drawLines(graphics, conditionLines, left, y, 0xFF77CCFF);
			}
			*///? } else {
			/*@Override
			public void render(PoseStack graphics, int index, int top, int left, int width, int height,
			                   int mouseX, int mouseY, boolean hovered, float partialTick) {
				int titleColor = EntryList.this.getHovered() == this ? 0xFFFFFFFF : 0xFFFFD700;
				int y = top;
				y = drawLines(graphics, titleLines, left, y, titleColor);
				y = drawLines(graphics, descLines, left, y, 0xFFAAAAAA);
				drawLines(graphics, conditionLines, left, y, 0xFF77CCFF);
			}
			*///? }

			//? if >=26.1 {
			private int drawLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
			//? } elif >=1.20.1 {
			/*private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
			*///? } else {
			/*private int drawLines(PoseStack graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
			*///? }
				for (FormattedCharSequence line : lines) {
					ClientCompat.text(graphics, minecraft.font, line, x, y, color);
					y += minecraft.font.lineHeight;
				}
				return y;
			}

			//? if >=1.21.9 {
			@Override
			public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
			//? } else {
			/*@Override
			public boolean mouseClicked(double mouseX, double mouseY, int button) {
			*///? }
				NetworkingInit.sendToServerDevForceUnlock(new DevForceUnlockPayload(achievementId));
				return true;
			}

			//? if >=1.18.2 {
			@Override
			public Component getNarration() {
				return Compat.lit(achievementId);
			}
			//? }
		}
	}
}
