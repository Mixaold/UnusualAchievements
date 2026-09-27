package dev.semisaint.unusualachievements.client.screen;

// Old list API only: the 1.21.1 / 1.21.3 / 1.21.4 / 1.21.5 / 1.21.8 nodes (Minecraft 1.21-1.21.8).
// On 1.21.10+ ObjectSelectionList supports per-entry heights itself (addEntry(entry, height)), and this
// class does not exist on those nodes. AchievementEntryListWidget and the /uadev list extend it only
// under //? if <1.21.10.
//
// Up to 1.21.8, AbstractSelectionList uses the one fixed itemHeight for everything (javap on all 5
// old nodes): row position (getRowTop = getY() + 4 - scroll + i*itemHeight + headerHeight), content
// height, rendering (renderListItems passes itemHeight - 4), hit-testing (getEntryAtPosition, which
// is final), scroll-into-view (ensureVisible) and the wheel step (itemHeight / 2). The port first
// passed the tallest row as itemHeight, which left blank space under every shorter row (runtime
// test 1 screenshots; docs/fix-2.md, P1 and P2). Subclasses now pass their scroll-rate basis as
// itemHeight, as 1.21.10+ does, so its only remaining use is the wheel step. Everything else is
// re-derived here from each row's own height with 1.21.10's geometry (javap 1.21.10:
// getFirstEntryY() = getY() + 2, repositionEntries, contentHeight() = sum + 4, scrollToEntry). Row i
// starts at getY() + 2 + (heights of rows 0..i-1) - scroll, i.e. getRowTop(i) - 2 on this API. Each
// override keeps vanilla's own formula with itemHeight swapped out.
//? if <1.21.10 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.events.ContainerEventHandler;

abstract class VariableHeightSelectionList<E extends ObjectSelectionList.Entry<E>> extends ObjectSelectionList<E> {
	private E hoveredEntry;

	VariableHeightSelectionList(Minecraft minecraft, int width, int height, int y, int scrollRateBasis) {
		super(minecraft, width, height, y, scrollRateBasis);
	}

	// The row's full height - what 1.21.10+ is given through addEntry(entry, height).
	protected abstract int rowHeight(E entry);

	private int rowOffset(int index) {
		int offset = 0;
		for (int i = 0; i < index; i++) {
			offset += rowHeight(getEntry(i));
		}
		return offset;
	}

	@Override
	public int getRowTop(int index) {
		return getY() + 4 - (int) scrollOffset() + rowOffset(index) + headerHeight;
	}

	@Override
	public int getRowBottom(int index) {
		return getRowTop(index) + rowHeight(getEntry(index));
	}

	@Override
	protected void renderListItems(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Vanilla's renderWidget() sets its own hovered row from the fixed-pitch lookup just before this;
		// getHovered() below answers from this one instead (narration, and /uadev's title colour).
		this.hoveredEntry = isMouseOver(mouseX, mouseY) ? entryAtPosition(mouseX, mouseY) : null;
		int left = getRowLeft();
		int width = getRowWidth();
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			int top = getRowTop(i);
			int bottom = getRowBottom(i);
			if (bottom >= getY() && top <= getBottom()) {
				renderItem(graphics, mouseX, mouseY, partialTick, i, left, top, width, rowHeight(getEntry(i)) - 4);
			}
		}
	}

	@Override
	protected E getHovered() {
		return hoveredEntry;
	}

	// Keyboard focus (arrow keys) scrolls the focused row into view - 1.21.10's scrollToEntry(): fully
	// visible, minimal scroll.
	@Override
	protected void ensureVisible(E entry) {
		int index = children().indexOf(entry);
		if (index < 0) {
			return;
		}
		int above = getRowTop(index) - getY() - 4;
		if (above < 0) {
			setScrollAmount(scrollOffset() + above);
		}
		int below = getBottom() - getRowTop(index) - rowHeight(entry);
		if (below < 0) {
			setScrollAmount(scrollOffset() - below);
		}
	}

	// Vanilla's getEntryAtPosition() with the fixed pitch replaced by the rows' own heights: same row
	// column, same "- headerHeight + scroll - 4" origin.
	protected E entryAtPosition(double mouseX, double mouseY) {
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
			E entry = getEntry(i);
			y -= rowHeight(entry);
			if (y < 0) {
				return entry;
			}
		}
		return null;
	}
*///? }

//? if <1.21.4 {
/*	private double scrollOffset() {
		return getScrollAmount();
	}

	@Override
	protected int getMaxPosition() {
		return rowOffset(getItemCount()) + headerHeight;
	}

	// 1.21.1/1.21.3: mouseClicked() itself picks the row, by the fixed pitch (javap), and calls that
	// row's mouseClicked(). A /uadev row sends a force-unlock from there, so vanilla must never be
	// handed a click that lands on a row: whenever either lookup finds a row, the click is handled here
	// instead, with vanilla's own steps for that branch. Anything else (the scrollbar, outside the
	// list, below the last row) still goes to vanilla untouched.
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!isValidMouseClick(button) || !isMouseOver(mouseX, mouseY)
			|| getEntryAtPosition(mouseX, mouseY) == null && entryAtPosition(mouseX, mouseY) == null) {
			return super.mouseClicked(mouseX, mouseY, button);
		}
		updateScrollingState(mouseX, mouseY, button);
		E hit = entryAtPosition(mouseX, mouseY);
		if (hit != null && hit.mouseClicked(mouseX, mouseY, button)) {
			E focused = getFocused();
			if (focused != hit && focused instanceof ContainerEventHandler handler) {
				handler.setFocused(null);
			}
			setFocused(hit);
			setDragging(true);
			return true;
		}
		// Vanilla returns its scrollbar-drag flag here, and that flag is always false inside the row
		// column, where every click in this branch lands (the scrollbar sits to the right of the rows).
		return false;
	}
*///? } elif <1.21.10 {
/*	private double scrollOffset() {
		return scrollAmount();
	}

	@Override
	protected int contentHeight() {
		return rowOffset(getItemCount()) + headerHeight + 4;
	}

	// 1.21.4-1.21.8: mouse events find their row only through getChildAt() (javap:
	// AbstractContainerWidget.mouseClicked -> updateScrolling, then ContainerEventHandler.mouseClicked ->
	// getChildAt), which vanilla answers with the final, fixed-pitch getEntryAtPosition().
	@Override
	public java.util.Optional<net.minecraft.client.gui.components.events.GuiEventListener> getChildAt(double mouseX, double mouseY) {
		return java.util.Optional.ofNullable(entryAtPosition(mouseX, mouseY));
	}
*///? }

//? if <1.21.10 {
/*}
*///? }
