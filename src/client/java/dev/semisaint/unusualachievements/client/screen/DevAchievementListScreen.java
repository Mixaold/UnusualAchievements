package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.core.AchievementDefinition;
import dev.semisaint.unusualachievements.core.AchievementRegistry;
import dev.semisaint.unusualachievements.core.AchievementRule;
import dev.semisaint.unusualachievements.core.CustomEventRule;
import dev.semisaint.unusualachievements.core.LocalizedText;
import dev.semisaint.unusualachievements.core.StatThresholdRule;
import dev.semisaint.unusualachievements.fabric.network.DevForceUnlockPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.2 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } else {
/*import net.minecraft.client.gui.GuiGraphics;
*///? }
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//? }

import java.util.List;

/**
 * Dev-only cheat screen - dumps every registered achievement (locked or not) with its unlock
 * condition, reading straight from the local AchievementRegistry. Only reachable via the client
 * command in DevCommands; never shown to a regular player through normal play.
 *
 * <p>Built on ObjectSelectionList - the same widget AchievementEntryListWidget already uses for
 * the real card - rather than hand-rolled scroll/click math like the first version of this screen.
 * That first version's manual mouseScrolled override compiled fine but silently never fixed
 * anything real: the list needs proper scroll (and picks up whatever scroll-smoothing the
 * player's other UI mods already apply to standard list widgets) for free this way instead.
 *
 * <p>Click a row to force-unlock that achievement for QA (requires operator permission
 * server-side - see DevForceUnlockPayload).
 *
 * <p>See AchievementEntryListWidget's class javadoc for the row-height model split at the 1.21.10
 * node (single fixed itemHeight pre-1.21.10 vs a real per-entry height from then on) - EntryList
 * below follows the exact same pattern.
 */
public final class DevAchievementListScreen extends Screen {
	private static final int MARGIN = 20;
	private static final int LIST_TOP = MARGIN + 14;
	private static final int FOOTER_HEIGHT = 24;

	public DevAchievementListScreen() {
		super(Component.literal("Achievement Pool (dev)"));
	}

	@Override
	protected void init() {
		String locale = minecraft.options.languageCode;
		int listHeight = height - LIST_TOP - FOOTER_HEIGHT;
		EntryList list = new EntryList(minecraft, width, listHeight, LIST_TOP, AchievementRegistry.all(), locale);
		addRenderableWidget(list);

		addRenderableWidget(Button.builder(Component.translatable("screen.unusualachievements.card.close"), button -> onClose())
			.pos(width / 2 - 40, height - MARGIN)
			.width(80)
			.build());
	}

	//? if >=26.2 {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
	//? } else {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float a) {
		super.render(graphics, mouseX, mouseY, a);
	*///? }
		ClientCompat.text(graphics, font, getTitle(), MARGIN, MARGIN, 0xFFFFFFFF);
	}

	private static String conditionText(AchievementRule rule) {
		if (rule instanceof StatThresholdRule stat) {
			return "condition: vanilla stat \"" + stat.vanillaCustomStatPath() + "\" >= " + stat.threshold();
		}
		if (rule instanceof CustomEventRule custom) {
			return "condition: " + custom.description();
		}
		return "condition: unknown";
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static final class EntryList extends ObjectSelectionList<EntryList.Row> {
		/** See AchievementEntryListWidget.SCROLL_RATE_BASIS - a 0 here silently disables wheel scrolling. */
		private static final int SCROLL_RATE_BASIS = 24;

		//? if >=1.21.10 {
		EntryList(Minecraft minecraft, int width, int height, int y, java.util.Collection<AchievementDefinition> definitions, String locale) {
			super(minecraft, width, height, y, SCROLL_RATE_BASIS);
			int wrapWidth = getRowWidth() - 4;
			for (AchievementDefinition definition : definitions) {
				Row row = new Row(minecraft, definition, locale, wrapWidth);
				addEntry(row, row.height());
			}
		}
		//? } else {
		/*EntryList(Minecraft minecraft, int width, int height, int y, java.util.Collection<AchievementDefinition> definitions, String locale) {
			super(minecraft, width, height, y, Row.maxHeight(minecraft, definitions, width, locale));
			int wrapWidth = getRowWidth() - 4;
			for (AchievementDefinition definition : definitions) {
				addEntry(new Row(minecraft, definition, locale, wrapWidth));
			}
		}
		*///? }

		@Override
		public int getRowWidth() {
			// See AchievementEntryListWidget.getRowWidth() - full-width rows push the scrollbar
			// outside the widget rectangle, where clicks on it are never dispatched.
			//? if >=26.2 {
			return getWidth() - 4 * scrollbarWidth() - 8;
			//? } else {
			/*return getWidth() - 4 * SCROLLBAR_WIDTH - 8;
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
				this.titleLines = minecraft.font.split(Component.literal("[" + achievementId + "] " + text.name()), wrapWidth);
				this.descLines = minecraft.font.split(Component.literal(text.description()), wrapWidth);
				this.conditionLines = minecraft.font.split(Component.literal(conditionText(definition.rule())), wrapWidth);
				int totalLines = titleLines.size() + descLines.size() + conditionLines.size();
				this.rowHeight = totalLines * minecraft.font.lineHeight + 10;
			}

			int height() {
				return rowHeight;
			}

			// Only needed pre-1.21.10 (see AchievementEntryListWidget's class javadoc): the list's
			// single itemHeight must be known before super(...) runs.
			//? if <1.21.10 {
			/*static int maxHeight(Minecraft minecraft, java.util.Collection<AchievementDefinition> definitions, int listWidth, String locale) {
				int wrapWidth = listWidth - 4 * SCROLLBAR_WIDTH - 8 - 4;
				int max = 1;
				for (AchievementDefinition definition : definitions) {
					LocalizedText text = definition.textFor(locale);
					String achievementId = definition.id().path();
					int titleLines = minecraft.font.split(Component.literal("[" + achievementId + "] " + text.name()), wrapWidth).size();
					int descLines = minecraft.font.split(Component.literal(text.description()), wrapWidth).size();
					int conditionLines = minecraft.font.split(Component.literal(conditionText(definition.rule())), wrapWidth).size();
					int total = titleLines + descLines + conditionLines;
					max = Math.max(max, total * minecraft.font.lineHeight + 10);
				}
				return max;
			}
			*///? }

			//? if >=26.2 {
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
			*///? } else {
			/*@Override
			public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
			                    int mouseX, int mouseY, boolean hovered, float partialTick) {
				int titleColor = hovered ? 0xFFFFFFFF : 0xFFFFD700;
				// Old-API (left, top) are exactly the new API's (getContentX(), getContentY()) - see
				// AchievementEntryListWidget.Entry.render.
				int y = top;
				y = drawLines(graphics, titleLines, left, y, titleColor);
				y = drawLines(graphics, descLines, left, y, 0xFFAAAAAA);
				drawLines(graphics, conditionLines, left, y, 0xFF77CCFF);
			}
			*///? }

			//? if >=26.2 {
			private int drawLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
			//? } else {
			/*private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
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
				if (!ClientPlayNetworking.canSend(DevForceUnlockPayload.TYPE)) {
					return false;
				}
				ClientPlayNetworking.send(new DevForceUnlockPayload(achievementId));
				return true;
			}

			@Override
			public Component getNarration() {
				return Component.literal(achievementId);
			}
		}
	}
}
