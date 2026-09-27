package dev.semisaint.unusualachievements.client.screen;

import dev.semisaint.unusualachievements.client.compat.ClientCompat;
import dev.semisaint.unusualachievements.fabric.network.CardResponsePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.2 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } else {
/*import net.minecraft.client.gui.GuiGraphics;
*///? }

import java.util.List;

/**
 * <b>Row-height model differs by node (see docs/port-notes.md):</b> {@code ObjectSelectionList.Entry}
 * was redesigned at the 1.21.10 node. 1.21.10/1.21.11/26.2 support a per-entry height
 * ({@code addEntry(entry, height)}) and content-relative accessors (getX/getY/getContentX/
 * getContentY on the Entry itself). 1.21.1-1.21.8 (confirmed via javap on all of them) only have
 * {@code addEntry(entry)} - one fixed {@code itemHeight} for the WHOLE list, baked into
 * {@code AbstractSelectionList}'s constructor and used directly by row-position math
 * ({@code getRowTop(index) = getY()+4-scroll+index*itemHeight}), content height, hit-testing,
 * scroll-into-view and, per Guard G6, wheel-scroll distance ({@code itemHeight/2}) - all
 * bytecode-verified.
 *
 * <p>The port first gave every row on those nodes the tallest entry's height. That left an empty
 * line under every entry without a rarity line - visibly different from 26.2 on the rig's card
 * screenshots (docs/fix-2.md). Now those nodes pass {@link #SCROLL_RATE_BASIS} as itemHeight, as
 * 1.21.10+ does, so it only sets the scroll rate, and the {@code <1.21.10} overrides below lay rows out
 * by their own heights exactly like 1.21.10+ does. That covers row position, content height,
 * rendering, scroll-into-view and hit-testing for hover and click.
 */
public final class AchievementEntryListWidget extends ObjectSelectionList<AchievementEntryListWidget.Entry> {
	/**
	 * Rows size themselves (every addEntry() below passes its own height), so this only exists for the
	 * one other thing the superclass derives from it: the scrollbar settings are built as
	 * defaultSettings(defaultEntryHeight / 2), and that half becomes scrollRate - the pixels-per-notch
	 * the wheel moves. Passing 0 here left scrollRate at 0, so mouseScrolled() scrolled by zero while
	 * still reporting the event as handled: the bar rendered, arrow keys worked (they scroll via
	 * scrollToEntry(), not scrollRate), and the wheel did nothing at all. On 1.21.1-1.21.8 it is the
	 * list's itemHeight, and the overrides below leave it the same single use there (scroll rate =
	 * itemHeight / 2), so the wheel moves 12 px per notch on every node.
	 */
	private static final int SCROLL_RATE_BASIS = 24;

	//? if >=1.21.10 {
	public AchievementEntryListWidget(
		Minecraft minecraft, int x, int y, int width, int height,
		List<CardResponsePayload.UnlockedEntry> entries, int totalPlayers
	) {
		super(minecraft, width, height, y, SCROLL_RATE_BASIS);
		// addEntry() bakes in the row's x from getRowLeft() (which reads this.getX()) at the moment
		// each entry is added - setX() must happen before that or every row ends up positioned as if
		// the list were still at its default x=0, and gets scissor-clipped away entirely.
		this.setX(x);
		// Text is wrapped well short of the row so it sits clearly inside the dark plate drawn behind
		// it, instead of running right up to - and visually past - its edge.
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
		this.setX(x);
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
		// AbstractSelectionList/AbstractScrollArea centers rows, then puts the scrollbar OUTSIDE them,
		// at getRowRight() + scrollbarWidth() + 2. Vanilla lists keep rows well narrower than the
		// widget, so that still lands inside; with near-full-width rows it landed past our own right
		// edge, where isMouseOver() rejects the click outright - the bar drew but could never be
		// grabbed (the wheel kept working, since the cursor is over the list body when you use it).
		// 26.2 exposes this as an instance method scrollbarWidth(); every 1.21.x node only has the
		// constant SCROLLBAR_WIDTH (protected on 1.21.1, public from ~1.21.8) - confirmed via javap,
		// no 1.21.x node has a scrollbarWidth() method.
		//? if >=26.2 {
		return this.getWidth() - 4 * scrollbarWidth() - 8;
		//? } else {
		/*return this.getWidth() - 4 * SCROLLBAR_WIDTH - 8;
		*///? }
	}

	// Variable row heights on the old list API, 1.21.1-1.21.8 nodes only (see the class javadoc).
	// Everything vanilla derives from the fixed itemHeight is re-derived from the rows' own heights,
	// with 1.21.10's geometry (javap, 1.21.10 getFirstEntryY / repositionEntries / contentHeight /
	// scrollToEntry): row i starts at getY() + 2 + (heights of rows 0..i-1) - scroll. That is
	// getRowTop(i) - 2 here, because the old API's getRowTop is 2 px lower and Entry.render() undoes
	// that. Content height is the sum of the heights + 4. Each override keeps vanilla's own formula
	// (javap 1.21.1 / 1.21.3 / 1.21.4 / 1.21.5 / 1.21.8) with itemHeight swapped out.
	//? if <1.21.10 {
	/*private Entry hoveredEntry;

	private int rowOffset(int index) {
		int offset = 0;
		for (int i = 0; i < index; i++) {
			offset += getEntry(i).height();
		}
		return offset;
	}

	@Override
	public int getRowTop(int index) {
		return getY() + 4 - (int) scrollOffset() + rowOffset(index) + headerHeight;
	}

	@Override
	public int getRowBottom(int index) {
		return getRowTop(index) + getEntry(index).height();
	}

	@Override
	protected void renderListItems(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// getEntryAtPosition() is final and fixed-pitch, so the hovered row (read by narration via
		// getHovered()) is worked out here, from the same variable-height lookup clicks use.
		this.hoveredEntry = isMouseOver(mouseX, mouseY) ? entryAtPosition(mouseX, mouseY) : null;
		int left = getRowLeft();
		int width = getRowWidth();
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			int top = getRowTop(i);
			int bottom = getRowBottom(i);
			if (bottom >= getY() && top <= getBottom()) {
				renderItem(graphics, mouseX, mouseY, partialTick, i, left, top, width, getEntry(i).height() - 4);
			}
		}
	}

	@Override
	protected Entry getHovered() {
		return hoveredEntry;
	}

	// Keyboard focus (arrow keys) scrolls the focused row into view - 1.21.10's scrollToEntry(): fully
	// visible, minimal scroll.
	@Override
	protected void ensureVisible(Entry entry) {
		int index = children().indexOf(entry);
		if (index < 0) {
			return;
		}
		int above = getRowTop(index) - getY() - 4;
		if (above < 0) {
			setScrollAmount(scrollOffset() + above);
		}
		int below = getBottom() - getRowTop(index) - entry.height();
		if (below < 0) {
			setScrollAmount(scrollOffset() - below);
		}
	}

	private Entry entryAtPosition(double mouseX, double mouseY) {
		int halfRow = getRowWidth() / 2;
		int center = getX() + getWidth() / 2;
		if (mouseX < center - halfRow || mouseX > center + halfRow) {
			return null;
		}
		int y = (int) Math.floor(mouseY - getY()) - headerHeight + (int) scrollOffset() - 4;
		if (y < 0) {
			return null;
		}
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			Entry entry = getEntry(i);
			y -= entry.height();
			if (y < 0) {
				return entry;
			}
		}
		return null;
	}
	*///? }

	//? if <1.21.4 {
	/*private double scrollOffset() {
		return getScrollAmount();
	}

	@Override
	protected int getMaxPosition() {
		return rowOffset(getItemCount()) + headerHeight;
	}

	// 1.21.1/1.21.3: mouseClicked() itself hit-tests with the fixed pitch (javap), and since
	// ObjectSelectionList.Entry.mouseClicked() returns true it focuses and selects that row. Vanilla
	// still runs first (it also owns the scrollbar-drag state); focus then moves to the row that is
	// really under the cursor.
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		boolean handled = super.mouseClicked(mouseX, mouseY, button);
		if (!isValidMouseClick(button) || !isMouseOver(mouseX, mouseY)) {
			return handled;
		}
		Entry hit = entryAtPosition(mouseX, mouseY);
		if (hit != null && getFocused() != hit) {
			setFocused(hit);
			setDragging(true);
			return true;
		}
		return handled;
	}
	*///? } elif <1.21.10 {
	/*private double scrollOffset() {
		return scrollAmount();
	}

	@Override
	protected int contentHeight() {
		return rowOffset(getItemCount()) + headerHeight + 4;
	}

	// 1.21.4-1.21.8: mouse events find their row through getChildAt(), which calls the final,
	// fixed-pitch getEntryAtPosition() (javap) - answered from the variable-height lookup instead.
	@Override
	public java.util.Optional<net.minecraft.client.gui.components.events.GuiEventListener> getChildAt(double mouseX, double mouseY) {
		return java.util.Optional.ofNullable(entryAtPosition(mouseX, mouseY));
	}
	*///? }

	public static final class Entry extends ObjectSelectionList.Entry<Entry> {
		private static final long STAGGER_DELAY_MS = 70L;
		private static final long FADE_DURATION_MS = 260L;
		private static final int SLIDE_DISTANCE = 10;
		/** Opacity of the plate each row sits on, so text never has to compete with the theme art. */
		private static final int PLATE_ALPHA = 0xB8;
		private static final int PLATE_EDGE_ALPHA = 0x66;
		/**
		 * Breathing room between the plate's edge and the first line of text. The entry's own
		 * getContentY() only leaves 2px, which put the title hard against the plate's lit top edge and
		 * made it read as sticking out of the panel.
		 */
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

			this.nameLines = minecraft.font.split(Component.literal(data.secretName()), wrapWidth);
			this.descLines = minecraft.font.split(Component.literal(data.secretDescription()), wrapWidth);
			this.flavorLines = data.flavorText().isEmpty()
				? List.of()
				: minecraft.font.split(Component.literal(data.flavorText()).withStyle(ChatFormatting.ITALIC), wrapWidth);
			this.rarityLines = buildRarity(minecraft, data, wrapWidth, totalPlayers);

			int totalLines = nameLines.size() + descLines.size() + flavorLines.size() + rarityLines.size();
			this.rowHeight = totalLines * minecraft.font.lineHeight + TEXT_TOP_PAD + TEXT_BOTTOM_PAD;
		}

		/**
		 * "One time in 3418 kills" - the achievement's own frequency inside this player's game, taken
		 * from the vanilla counters, plus how many players on the server hold it once there is more
		 * than one player for that to mean anything.
		 */
		private static List<FormattedCharSequence> buildRarity(Minecraft minecraft, CardResponsePayload.UnlockedEntry data,
		                                                       int wrapWidth, int totalPlayers) {
			if (data.rarityKey().isEmpty()) {
				return List.of();
			}
			String line = Component.translatable(data.rarityKey(), formatCount(data.rarityValue())).getString();
			if (data.rarityPercentable()) {
				line += Component.translatable("rarity.unusualachievements.percent",
					formatPercent(100.0 / data.rarityValue())).getString();
			}
			if (totalPlayers > 1) {
				line += Component.translatable("rarity.unusualachievements.among_players",
					data.rarityCount(), totalPlayers).getString();
			}
			return minecraft.font.split(Component.literal(line), wrapWidth);
		}

		/**
		 * Keeps enough decimals for the number to stay meaningful as it gets small - a flat "%.1f"
		 * would render every rare achievement as a uniform, useless "0,0%".
		 */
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

		/** Thin spaces every three digits: five-figure kill counts are unreadable as one run. */
		private static String formatCount(long value) {
			String digits = Long.toString(value);
			StringBuilder out = new StringBuilder();
			for (int i = 0; i < digits.length(); i++) {
				if (i > 0 && (digits.length() - i) % 3 == 0) {
					out.append(' ');
				}
				out.append(digits.charAt(i));
			}
			return out.toString();
		}

		int height() {
			return rowHeight;
		}

		/**
		 * Stagger-in only. The rows used to mirror it as a stagger-out while the card faded away, but
		 * the card now leaves the moment you ask it to, so there is no fade left to play that over.
		 */
		//? if >=26.2 {
		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			long elapsed = System.currentTimeMillis() - createdAtMs - index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) {
				return;
			}
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, getX(), getY(), getWidth(), getHeight(), alphaT, yOffset);
		}
		//? } elif >=1.21.10 {
		/*@Override
		public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
			long elapsed = System.currentTimeMillis() - createdAtMs - index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) {
				return;
			}
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			draw(graphics, getX(), getY(), getWidth(), getHeight(), alphaT, yOffset);
		}
		*///? } else {
		/*@Override
		public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
		                    int mouseX, int mouseY, boolean hovered, float partialTick) {
			long elapsed = System.currentTimeMillis() - createdAtMs - this.index * STAGGER_DELAY_MS;
			float t = clamp01(elapsed / (float) FADE_DURATION_MS);
			if (t <= 0f) {
				return;
			}
			float alphaT = easeOutCubic(t);
			int yOffset = (int) ((1f - alphaT) * SLIDE_DISTANCE);
			// Old-API geometry mapped onto the new one (javap 1.21.1/1.21.8 vs 1.21.10): here left =
			// getRowLeft() = the new Entry.getX() + 2, top = the list's getRowTop(i) = the new
			// Entry.getY() + 2, and height = this row's height - 4 (the list's renderListItems override
			// passes it the way vanilla passes itemHeight - 4) while the new Entry.getHeight() is the
			// full row height. Undone here so plate and text land on the same pixels as on 1.21.10+/26.2.
			draw(graphics, left - 2, top - 2, width, height + 4, alphaT, yOffset);
		}
		*///? }

		//? if >=26.2 {
		private void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float alphaT, int yOffset) {
		//? } else {
		/*private void draw(GuiGraphics graphics, int x, int y, int width, int height, float alphaT, int yOffset) {
		*///? }
			int alpha = (int) (alphaT * 255);
			ClientCompat.pushTranslate(graphics, 0, yOffset);

			// One plate behind the whole achievement - title, description and flavour together - rather
			// than a strip per line. The theme art underneath is busy enough that unbacked text sinks
			// into it, and per-line strips would read as a barcode.
			int left = x - 3;
			int right = x + width + 3;
			int top = y;
			int bottom = y + height - 2;
			graphics.fill(left, top, right, bottom, (alpha * PLATE_ALPHA / 255) << 24);
			graphics.fill(left, top, right, top + 1, (alpha * PLATE_EDGE_ALPHA / 255) << 24 | 0xFFFFFF);

			int contentX = x + 2;
			int contentY = y + TEXT_TOP_PAD;
			contentY = drawLines(graphics, nameLines, contentX, contentY, (alpha << 24) | 0xFFD700);
			contentY = drawLines(graphics, descLines, contentX, contentY, (alpha << 24) | 0xAAAAAA);
			contentY = drawLines(graphics, flavorLines, contentX, contentY, (alpha << 24) | 0x8FA8B8);
			drawLines(graphics, rarityLines, contentX, contentY, (alpha << 24) | 0x77A06B);
			ClientCompat.pop(graphics);
		}

		//? if >=26.2 {
		private int drawLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
		//? } else {
		/*private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
		*///? }
			for (FormattedCharSequence line : lines) {
				// Shadowed: rows sit directly on the card's theme art, and unshadowed text disappears
				// into the busier ones (the bookshelf and the copper plate especially).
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

		@Override
		public Component getNarration() {
			return Component.literal(name);
		}
	}
}
