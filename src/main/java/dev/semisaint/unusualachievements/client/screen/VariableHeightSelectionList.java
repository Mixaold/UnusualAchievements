package dev.semisaint.unusualachievements.client.screen;

//? if <1.21.10 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
//? if >=1.20.1 {
import net.minecraft.client.gui.GuiGraphics;
//? } else {
import com.mojang.blaze3d.vertex.PoseStack;
//? }

abstract class VariableHeightSelectionList<E extends ObjectSelectionList.Entry<E>> extends ObjectSelectionList<E> {
	private E hoveredEntry;

	VariableHeightSelectionList(Minecraft minecraft, int width, int height, int y, int scrollRateBasis) {
		//? if >=1.20.4 {
		super(minecraft, width, height, y, scrollRateBasis);
		//? } else {
		super(minecraft, width, height, y, y + height, scrollRateBasis);
		setRenderBackground(false);
		setRenderTopAndBottom(false);
		//? }
	}

	protected void positionLeft(int x) {
		//? if >=1.20.4 {
		this.setX(x);
		//? } else {
		this.setLeftPos(x);
		//? }
	}

	protected int listX() {
		//? if >=1.20.4 {
		return getX();
		//? } else {
		return this.x0;
		//? }
	}

	protected int listY() {
		//? if >=1.20.4 {
		return getY();
		//? } else {
		return this.y0;
		//? }
	}

	protected int listWidth() {
		//? if >=1.20.4 {
		return getWidth();
		//? } else {
		return this.width;
		//? }
	}

	protected int listBottom() {
		//? if >=1.20.4 {
		return getBottom();
		//? } else {
		return this.y1;
		//? }
	}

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
		return listY() + 4 - (int) scrollOffset() + rowOffset(index) + headerHeight;
	}

	//? if >=1.20.4 {
	@Override
	public int getRowBottom(int index) {
		return getRowTop(index) + rowHeight(getEntry(index));
	}
	//? } else {
	protected int rowBottom(int index) {
		return getRowTop(index) + rowHeight(getEntry(index));
	}
	//? }

	//? if >=1.21 {
	@Override
	protected void renderListItems(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.hoveredEntry = isMouseOver(mouseX, mouseY) ? entryAtPosition(mouseX, mouseY) : null;
		int left = getRowLeft();
		int rw = getRowWidth();
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			int top = getRowTop(i);
			int bottom = getRowBottom(i);
			if (bottom >= listY() && top <= listBottom()) {
				renderItem(graphics, mouseX, mouseY, partialTick, i, left, top, rw, rowHeight(getEntry(i)) - 4);
			}
		}
	}
	//? } elif >=1.20.1 {
	@Override
	protected void renderList(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.hoveredEntry = isMouseOver(mouseX, mouseY) ? entryAtPosition(mouseX, mouseY) : null;
		int left = getRowLeft();
		int rw = getRowWidth();
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			int top = getRowTop(i);
			int bottom = top + rowHeight(getEntry(i));
			if (bottom >= listY() && top <= listBottom()) {
				renderItem(graphics, mouseX, mouseY, partialTick, i, left, top, rw, rowHeight(getEntry(i)) - 4);
			}
		}
	}
	//? } elif >=1.19.2 {
	@Override
	protected void renderList(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
		this.hoveredEntry = isMouseOver(mouseX, mouseY) ? entryAtPosition(mouseX, mouseY) : null;
		int left = getRowLeft();
		int rw = getRowWidth();
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			int top = getRowTop(i);
			int bottom = rowBottom(i);
			if (bottom >= listY() && top <= listBottom()) {
				E entry = getEntry(i);
				entry.render(graphics, i, top, left, rw, rowHeight(entry) - 4, mouseX, mouseY,
					hoveredEntry == entry, partialTick);
			}
		}
	}
	//? } else {
	@Override
	protected void renderList(PoseStack graphics, int x, int y, int mouseX, int mouseY, float partialTick) {
		this.hoveredEntry = isMouseOver(mouseX, mouseY) ? entryAtPosition(mouseX, mouseY) : null;
		int left = getRowLeft();
		int rw = getRowWidth();
		int count = getItemCount();
		for (int i = 0; i < count; i++) {
			int top = getRowTop(i);
			int bottom = rowBottom(i);
			if (bottom >= listY() && top <= listBottom()) {
				E entry = getEntry(i);
				entry.render(graphics, i, top, left, rw, rowHeight(entry) - 4, mouseX, mouseY,
					hoveredEntry == entry, partialTick);
			}
		}
	}
	//? }

	//? if >=1.18.2 {
	@Override
	//? }
	protected E getHovered() {
		return hoveredEntry;
	}

	@Override
	protected void ensureVisible(E entry) {
		int index = children().indexOf(entry);
		if (index < 0) {
			return;
		}
		int above = getRowTop(index) - listY() - 4;
		if (above < 0) {
			setScrollAmount(scrollOffset() + above);
		}
		int below = listBottom() - getRowTop(index) - rowHeight(entry);
		if (below < 0) {
			setScrollAmount(scrollOffset() - below);
		}
	}

	protected E entryAtPosition(double mouseX, double mouseY) {
		int halfRow = getRowWidth() / 2;
		int center = listX() + listWidth() / 2;
		if (mouseX < center - halfRow || mouseX > center + halfRow) {
			return null;
		}
		int y = (int) Math.floor(mouseY - listY()) - headerHeight + (int) scrollOffset() - 4;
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

	//? if <1.21.4 {
	private double scrollOffset() {
		return getScrollAmount();
	}

	@Override
	protected int getMaxPosition() {
		return rowOffset(getItemCount()) + headerHeight;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != 0 || !isMouseOver(mouseX, mouseY)
			|| getEntryAtPosition(mouseX, mouseY) == null && entryAtPosition(mouseX, mouseY) == null) {
			return super.mouseClicked(mouseX, mouseY, button);
		}
		updateScrollingState(mouseX, mouseY, button);
		E hit = entryAtPosition(mouseX, mouseY);
		if (hit != null && hit.mouseClicked(mouseX, mouseY, button)) {
			E focused = getFocused();
			if (focused != hit && focused instanceof ContainerEventHandler) {
				((ContainerEventHandler) focused).setFocused(null);
			}
			setFocused(hit);
			setDragging(true);
			return true;
		}
		return false;
	}
	//? } else {
	private double scrollOffset() {
		return scrollAmount();
	}

	@Override
	protected int contentHeight() {
		return rowOffset(getItemCount()) + headerHeight + 4;
	}

	@Override
	public java.util.Optional<net.minecraft.client.gui.components.events.GuiEventListener> getChildAt(double mouseX, double mouseY) {
		return java.util.Optional.ofNullable(entryAtPosition(mouseX, mouseY));
	}
	//? }
}
*///? }
