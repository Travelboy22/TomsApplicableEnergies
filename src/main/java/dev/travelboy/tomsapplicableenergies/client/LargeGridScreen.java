package dev.travelboy.tomsapplicableenergies.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlockEntity;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderMenu;
import dev.travelboy.tomsapplicableenergies.provider.ProviderEdit;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The full 9x9 grid of a Mechanical pattern, for a larger grid of Mechanical Crafters. It shares the provider's
 * container, so the inventory below is the real one: pick up an item and click or drag over cells to paint it in,
 * right-click or right-drag to clear; items can also be dragged in from JEI or EMI. The grid is read from the
 * top-left corner, as the crafters are seen from the front. When the provider faces a crafter grid its size is
 * shown and the cells outside it are greyed out.
 */
public class LargeGridScreen extends AbstractContainerScreen<PatternProviderMenu> implements GhostTargets {
	/**
	 * Layout in the menu's coordinates (the inventory sits at x 8, y 150 as the menu places it): the 9x9 grid to the
	 * left of the inventory, the result, sizes and buttons above it. Low enough for any GUI scale.
	 */
	private static final int CELL = 18, LEFT = -172, TOP = 50, BOTTOM = 234, GRID_X = -164, GRID_Y = 66, OUT_X = 8, OUT_Y = 68,
		TEXT_X = 32, TEXT_W = 136;

	private final PatternProviderScreen parent;
	/** Cells already changed during the current drag. */
	private final Set<Integer> painted = new HashSet<>();
	private int dragButton = -1;

	public LargeGridScreen(PatternProviderScreen parent) {
		super(parent.getMenu(), net.minecraft.client.Minecraft.getInstance().player.getInventory(), Component.translatable("tomsapplicableenergies.provider.large.title"));
		this.parent = parent;
		imageWidth = 176;
		imageHeight = 232;
		inventoryLabelY = PatternProviderMenu.INV_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		// the panel reaches left of the menu's own area (the inventory stays where the menu puts it)
		leftPos = (width - (imageWidth - LEFT)) / 2 - LEFT;
		topPos = (height - (BOTTOM - TOP)) / 2 - TOP;
		addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.provider.clear"), b -> {
			Pattern p = pattern();
			if (p != null)
				for (int i = 0; i < Pattern.INPUTS; i++)
					if (!p.inputs[i].isEmpty())
						parent.send(ProviderEdit.SET_INPUT, i, ItemStack.EMPTY, 0);
		}).bounds(leftPos + 8, topPos + 114, 78, 18).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
			.bounds(leftPos + 92, topPos + 114, 78, 18).build());
	}

	@Nullable
	private Pattern pattern() {
		return parent.pattern();
	}

	@Nullable
	private PatternProviderBlockEntity be() {
		return parent.be();
	}

	private int cellX(int i) { return leftPos + GRID_X + (i % 9) * CELL; }
	private int cellY(int i) { return topPos + GRID_Y + (i / 9) * CELL; }

	private static boolean in(double mx, double my, int x, int y) {
		return mx >= x && my >= y && mx < x + 16 && my < y + 16;
	}

	/** Whether a cell lies outside the crafter grid in front (always false when there is none). */
	private boolean outside(int i) {
		PatternProviderBlockEntity be = be();
		return be != null && be.crafterRows > 0 && (i / 9 >= be.crafterRows || i % 9 >= be.crafterCols);
	}

	private int cellAt(double mx, double my) {
		for (int i = 0; i < Pattern.INPUTS; i++)
			if (in(mx, my, cellX(i), cellY(i)))
				return i;
		return -1;
	}

	// ------------------------------------------------------------------------------------------------ drawing

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
		TomsGui.panel(g, leftPos + LEFT, topPos + TOP, imageWidth - LEFT, BOTTOM - TOP);
		for (Slot s : menu.slots)
			TomsGui.slot(g, leftPos + s.x, topPos + s.y);
		Pattern p = pattern();
		if (p == null)
			return;
		for (int i = 0; i < Pattern.INPUTS; i++) {
			TomsGui.slot(g, cellX(i), cellY(i));
			if (outside(i))
				g.fill(cellX(i), cellY(i), cellX(i) + 16, cellY(i) + 16, 0xFF5E5E5E);
			if (!p.inputs[i].isEmpty())
				g.renderItem(p.inputs[i], cellX(i), cellY(i));
		}
		TomsGui.slot(g, leftPos + OUT_X, topPos + OUT_Y);
		if (!p.outputs[0].isEmpty()) {
			g.renderItem(p.outputs[0], leftPos + OUT_X, topPos + OUT_Y);
			g.renderItemDecorations(font, p.outputs[0], leftPos + OUT_X, topPos + OUT_Y, String.valueOf(p.outputAmounts[0]));
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, title, GRID_X, TOP + 5, TomsGui.TEXT, false);
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TomsGui.TEXT, false);
		g.drawString(font, Component.translatable("tomsapplicableenergies.provider.large.result"), OUT_X, TOP + 5, TomsGui.TEXT, false);
		Pattern p = pattern();
		PatternProviderBlockEntity be = be();
		if (p == null || be == null)
			return;
		int[] used = p.largeSize();
		int y = OUT_Y;
		y = wrapped(g, Component.translatable("tomsapplicableenergies.provider.large.uses").append(": " + used[0] + " x " + used[1]), y,
			TomsGui.TEXT) + 4;
		MutableComponent shape;
		int color;
		if (be.crafterRows == 0) {
			shape = Component.translatable("tomsapplicableenergies.provider.large.none");
			color = TomsGui.TEXT;
		} else if (!be.crafterRect) {
			shape = Component.translatable("tomsapplicableenergies.provider.large.not_rect");
			color = TomsGui.TEXT_RED;
		} else {
			shape = Component.literal(be.crafterRows + " x " + be.crafterCols);
			color = used[0] > be.crafterRows || used[1] > be.crafterCols ? TomsGui.TEXT_RED : TomsGui.TEXT_GREEN;
		}
		final int c = color;
		wrapped(g, Component.translatable("tomsapplicableenergies.provider.large.crafters").append(": ")
			.append(shape.withStyle(st -> st.withColor(c))), y, TomsGui.TEXT);
	}

	/** Draws text in the side column, wrapped to its width; returns the y below it. */
	private int wrapped(GuiGraphics g, Component text, int y, int color) {
		for (var line : font.split(text, TEXT_W)) {
			g.drawString(font, line, TEXT_X, y, color, false);
			y += 10;
		}
		return y;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		renderBackground(g);
		super.render(g, mx, my, partial);
		renderTooltip(g, mx, my);
		Pattern p = pattern();
		if (p == null || !menu.getCarried().isEmpty())
			return;
		int i = cellAt(mx, my);
		List<Component> lines = new ArrayList<>();
		if (i >= 0) {
			if (!p.inputs[i].isEmpty())
				lines.addAll(getTooltipFromContainerItem(p.inputs[i]));
			lines.add(Component.translatable(outside(i) ? "tomsapplicableenergies.provider.large.outside"
				: "tomsapplicableenergies.provider.large.hint").withStyle(ChatFormatting.GRAY));
		} else if (in(mx, my, leftPos + OUT_X, topPos + OUT_Y)) {
			if (!p.outputs[0].isEmpty())
				lines.addAll(getTooltipFromContainerItem(p.outputs[0]));
			lines.add(Component.translatable("tomsapplicableenergies.provider.cell_hint").withStyle(ChatFormatting.GRAY));
		}
		if (!lines.isEmpty())
			g.renderComponentTooltip(font, lines, mx, my);
	}

	// ------------------------------------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		painted.clear();
		dragButton = -1;
		Pattern p = pattern();
		if (p != null) {
			int i = cellAt(mx, my);
			if (i >= 0) {
				dragButton = button;
				paint(i, button);
				return true;
			}
			if (in(mx, my, leftPos + OUT_X, topPos + OUT_Y)) {
				ItemStack carried = menu.getCarried();
				if (button == 0 && !carried.isEmpty())
					parent.send(ProviderEdit.SET_OUTPUT, 0, carried.copyWithCount(1), carried.getCount());
				else if (!p.outputs[0].isEmpty()) {
					int step = Screen.hasShiftDown() ? 10 : 1;
					if (button == 0)
						parent.send(ProviderEdit.SET_OUTPUT, 0, p.outputs[0], p.outputAmounts[0] + step);
					else if (button == 1)
						parent.send(ProviderEdit.SET_OUTPUT, 0, p.outputs[0], Screen.hasShiftDown() ? 0 : p.outputAmounts[0] - 1);
				}
				return true;
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragButton >= 0) {
			int i = cellAt(mx, my);
			if (i >= 0)
				paint(i, dragButton);
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		if (dragButton >= 0) {
			dragButton = -1;
			painted.clear();
			return true;
		}
		return super.mouseReleased(mx, my, button);
	}

	/** Left: the held item goes in; right: the cell is cleared. Each cell once per drag. */
	private void paint(int i, int button) {
		if (!painted.add(i))
			return;
		Pattern p = pattern();
		if (p == null)
			return;
		ItemStack carried = menu.getCarried();
		if (button == 1) {
			if (!p.inputs[i].isEmpty())
				parent.send(ProviderEdit.SET_INPUT, i, ItemStack.EMPTY, 0);
		} else if (button == 0 && !carried.isEmpty() && !outside(i)) {
			if (!ItemStack.isSameItemSameTags(p.inputs[i], carried))
				parent.send(ProviderEdit.SET_INPUT, i, carried.copyWithCount(1), 1);
		}
	}

	@Override
	public List<Target> ghostTargets() {
		List<Target> out = new ArrayList<>();
		for (int i = 0; i < Pattern.INPUTS; i++) {
			if (outside(i))
				continue;
			int cell = i;
			out.add(new Target(new Rect2i(cellX(i), cellY(i), 16, 16), s -> parent.send(ProviderEdit.SET_INPUT, cell, s.copyWithCount(1), 1)));
		}
		out.add(new Target(new Rect2i(leftPos + OUT_X, topPos + OUT_Y, 16, 16),
			s -> parent.send(ProviderEdit.SET_OUTPUT, 0, s.copyWithCount(1), Math.max(1, s.getCount()))));
		return out;
	}

	/** The part of the panel above the menu's own area, for JEI and EMI to keep clear of. */
	public Rect2i extraArea() {
		return new Rect2i(leftPos + LEFT, topPos + TOP, -LEFT, BOTTOM - TOP);
	}

	/** Back to the provider screen; the container stays open. */
	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
