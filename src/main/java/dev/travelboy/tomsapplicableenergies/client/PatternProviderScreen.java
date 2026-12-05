package dev.travelboy.tomsapplicableenergies.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlockEntity;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderMenu;
import dev.travelboy.tomsapplicableenergies.provider.ProviderEdit;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Edits the provider's patterns. Pattern cells are ghost slots: click with an item to set it, click with an empty
 * hand to add one, right-click to take one away (Shift: 10 at a time, or clear), or scroll over a cell. In
 * Mechanical mode the 3x3 area shows a small 9x9 preview; clicking it opens the {@link LargeGridScreen}.
 */
public class PatternProviderScreen extends AbstractContainerScreen<PatternProviderMenu> implements GhostTargets {
	static final int GRID_X = 8, GRID_Y = 62, OUT_X = 88, CELL = 18, SET_X = 110, SET_W = 60;
	/** Bottom of the settings buttons (Clear is the last). */
	private static final int SET_Y_END = 124;
	private static final int MINI = 6;

	public int selected;
	private Button modeButton, pullButton, blockingButton;
	/** Cells already painted in the current drag, so each is only sent once. */
	private final java.util.Set<Integer> painted = new java.util.HashSet<>();

	private static java.lang.ref.WeakReference<PatternProviderScreen> last = new java.lang.ref.WeakReference<>(null);

	/** The provider screen opened last (JEI and EMI check it is still the open container). */
	@Nullable
	public static PatternProviderScreen last() {
		return last.get();
	}

	public PatternProviderScreen(PatternProviderMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		imageWidth = 176;
		imageHeight = 232;
		inventoryLabelY = PatternProviderMenu.INV_Y - 11;
	}

	@Nullable
	PatternProviderBlockEntity be() {
		return minecraft != null && minecraft.level != null
			&& minecraft.level.getBlockEntity(menu.pos) instanceof PatternProviderBlockEntity p ? p : null;
	}

	@Nullable
	Pattern pattern() {
		PatternProviderBlockEntity be = be();
		return be == null ? null : be.patterns[selected];
	}

	@Override
	protected void init() {
		super.init();
		last = new java.lang.ref.WeakReference<>(this);
		// left click: next mode; right click (see mouseClicked): the one before
		modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> cycleMode(1)).bounds(leftPos + 8, topPos + 40, 80, 18).build());
		pullButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
			PatternProviderBlockEntity be = be();
			if (be != null)
				send(ProviderEdit.SET_PULL, 0, ItemStack.EMPTY, be.pullResults ? 0 : 1);
		}).bounds(leftPos + SET_X, topPos + 62, SET_W, 18).build());
		blockingButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
			PatternProviderBlockEntity be = be();
			if (be != null)
				send(ProviderEdit.SET_BLOCKING, 0, ItemStack.EMPTY, be.blocking ? 0 : 1);
		}).bounds(leftPos + SET_X, topPos + 84, SET_W, 18).build());
		addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.provider.clear"),
			b -> send(ProviderEdit.CLEAR, 0, ItemStack.EMPTY, 0)).bounds(leftPos + SET_X, topPos + 106, SET_W, 18).build());
	}

	/** Processing, Crafting, Mechanical (with Create) and round again; {@code step} -1 goes the other way. */
	private void cycleMode(int step) {
		Pattern p = pattern();
		if (p == null)
			return;
		int modes = dev.travelboy.tomsapplicableenergies.Config.mechanicalPatterns() ? 3 : 2;
		send(ProviderEdit.SET_MODE, 0, ItemStack.EMPTY, Math.floorMod(p.mode.ordinal() + step, modes));
	}

	void send(int op, int slot, ItemStack stack, int amount) {
		PacketDistributor.sendToServer(new ProviderEdit(menu.pos, op, selected, slot, stack, amount));
	}

	private static String modeKey(Pattern.Mode mode) {
		return "tomsapplicableenergies.provider.mode." + mode.name().toLowerCase(java.util.Locale.ROOT);
	}

	@Override
	public void containerTick() {
		super.containerTick();
		PatternProviderBlockEntity be = be();
		Pattern p = pattern();
		if (be == null || p == null)
			return;
		modeButton.setMessage(Component.translatable(modeKey(p.mode)));
		modeButton.setTooltip(Tooltip.create(Component.translatable(modeKey(p.mode) + ".tip")));
		pullButton.setMessage(Component.translatable(be.pullResults ? "tomsapplicableenergies.provider.pull.on" : "tomsapplicableenergies.provider.pull.off"));
		pullButton.setTooltip(Tooltip.create(Component.translatable("tomsapplicableenergies.provider.pull.tip")));
		blockingButton.setMessage(Component.translatable(be.blocking ? "tomsapplicableenergies.provider.blocking.on" : "tomsapplicableenergies.provider.blocking.off"));
		blockingButton.setTooltip(Tooltip.create(Component.translatable("tomsapplicableenergies.provider.blocking.tip")));
	}

	// ------------------------------------------------------------------------------------------- layout helpers

	private int tabX(int i) { return leftPos + 8 + i * CELL; }
	private int tabY() { return topPos + 18; }
	private int inX(int i) { return leftPos + GRID_X + (i % 3) * CELL; }
	private int inY(int i) { return topPos + GRID_Y + (i / 3) * CELL; }
	private int outX() { return leftPos + OUT_X; }
	private int outY(int i) { return topPos + GRID_Y + i * CELL; }

	/** Output slots shown for this mode: 3 for processing, 1 (set by hand) for mechanical, 1 (worked out) for crafting. */
	private static int outputs(Pattern p) {
		return p.mode == Pattern.Mode.PROCESSING ? Pattern.OUTPUTS : 1;
	}

	private int outSlotY(Pattern p, int i) {
		return p.mode == Pattern.Mode.PROCESSING ? outY(i) : outY(1);
	}

	private static boolean in(double mx, double my, int x, int y) {
		return mx >= x && my >= y && mx < x + 16 && my < y + 16;
	}

	private boolean inMini(double mx, double my) {
		int x = leftPos + GRID_X, y = topPos + GRID_Y;
		return mx >= x && my >= y && mx < x + 9 * MINI && my < y + 9 * MINI;
	}

	// ------------------------------------------------------------------------------------------- drawing

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
		TomsGui.panel(g, leftPos, topPos, imageWidth, imageHeight);
		for (net.minecraft.world.inventory.Slot s : menu.slots)
			TomsGui.slot(g, leftPos + s.x, topPos + s.y);

		PatternProviderBlockEntity be = be();
		if (be == null)
			return;
		for (int i = 0; i < PatternProviderBlockEntity.PATTERNS; i++) {
			TomsGui.slot(g, tabX(i), tabY());
			if (i == selected)
				g.fill(tabX(i), tabY(), tabX(i) + 16, tabY() + 16, 0xFFB08C50);
			ItemStack out = be.patterns[i].mainOutput();
			if (!out.isEmpty())
				g.renderItem(out, tabX(i), tabY());
			else
				g.drawString(font, String.valueOf(i + 1), tabX(i) + 5, tabY() + 4, 0xFF404040, false);
		}
		Pattern p = be.patterns[selected];
		if (p.mode == Pattern.Mode.MECHANICAL) {
			// a small 9x9 preview; click it to edit the full grid
			int x0 = leftPos + GRID_X, y0 = topPos + GRID_Y;
			TomsGui.inset(g, x0, y0, 9 * MINI, 9 * MINI);
			for (int i = 0; i < Pattern.INPUTS; i++) {
				int x = x0 + (i % 9) * MINI, y = y0 + (i / 9) * MINI;
				boolean outside = be.crafterRows > 0 && (i / 9 >= be.crafterRows || i % 9 >= be.crafterCols);
				g.fill(x, y, x + MINI - 1, y + MINI - 1, !p.inputs[i].isEmpty() ? 0xFF4A3418 : outside ? 0xFF6E6E6E : 0xFFB4B4B4);
			}
			if (inMini(mx, my))
				g.fill(x0, y0, x0 + 9 * MINI, y0 + 9 * MINI, 0x40FFFFFF);
		} else {
			for (int i = 0; i < Pattern.SMALL; i++) {
				TomsGui.slot(g, inX(i), inY(i));
				if (!p.inputs[i].isEmpty()) {
					g.renderItem(p.inputs[i], inX(i), inY(i));
					if (p.mode == Pattern.Mode.PROCESSING)
						g.renderItemDecorations(font, p.inputs[i], inX(i), inY(i), String.valueOf(p.inputAmounts[i]));
				}
			}
		}
		// arrow
		int ax = leftPos + 64, ay = topPos + GRID_Y + 20;
		g.fill(ax, ay + 3, ax + 16, ay + 7, 0xFF8B8B8B);
		for (int k = 0; k < 6; k++)
			g.fill(ax + 16 + k, ay + k - 1, ax + 17 + k, ay + 11 - k, 0xFF8B8B8B);
		for (int i = 0; i < outputs(p); i++) {
			int y = outSlotY(p, i);
			TomsGui.slot(g, outX(), y);
			if (!p.outputs[i].isEmpty()) {
				g.renderItem(p.outputs[i], outX(), y);
				g.renderItemDecorations(font, p.outputs[i], outX(), y, String.valueOf(p.outputAmounts[i]));
			}
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
		g.drawString(font, Component.translatable("tomsapplicableenergies.provider.settings"), SET_X, 50, 0xFF404040, false);
		PatternProviderBlockEntity be = be();
		if (be != null && minecraft != null && minecraft.level != null) {
			BlockState target = minecraft.level.getBlockState(be.targetPos());
			Component name = target.isAir() ? Component.translatable("tomsapplicableenergies.provider.target.none")
				: target.getBlock().getName();
			// below the Clear button, cut short with "..." when the block's name is too long for the panel
			Component line = Component.translatable("tomsapplicableenergies.provider.target", name);
			int room = imageWidth - 16;
			String text = line.getString();
			if (font.width(text) > room)
				text = font.plainSubstrByWidth(text, room - font.width("...")) + "...";
			g.drawString(font, text, 8, SET_Y_END + 3, 0xFF404040, false);
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		renderTooltip(g, mx, my);
		Pattern p = pattern();
		PatternProviderBlockEntity be = be();
		if (p == null || be == null)
			return;
		for (int i = 0; i < PatternProviderBlockEntity.PATTERNS; i++) {
			if (in(mx, my, tabX(i), tabY())) {
				ItemStack out = be.patterns[i].mainOutput();
				g.renderTooltip(font, out.isEmpty() ? Component.translatable("tomsapplicableenergies.provider.pattern_empty", i + 1)
					: Component.translatable("tomsapplicableenergies.provider.pattern", i + 1, out.getHoverName()), mx, my);
				return;
			}
		}
		if (p.mode == Pattern.Mode.MECHANICAL && inMini(mx, my)) {
			int[] size = p.largeSize();
			g.renderComponentTooltip(font, List.of(Component.translatable("tomsapplicableenergies.provider.large.open"),
				Component.translatable("tomsapplicableenergies.provider.large.size", size[0], size[1]).withStyle(ChatFormatting.GRAY)), mx, my);
			return;
		}
		ItemStack hovered = ItemStack.EMPTY;
		boolean editable = false;
		if (p.mode != Pattern.Mode.MECHANICAL)
			for (int i = 0; i < Pattern.SMALL; i++)
				if (in(mx, my, inX(i), inY(i))) {
					hovered = p.inputs[i];
					editable = true;
				}
		for (int i = 0; i < outputs(p); i++) {
			if (in(mx, my, outX(), outSlotY(p, i))) {
				hovered = p.outputs[i];
				editable = p.mode != Pattern.Mode.CRAFTING;
			}
		}
		if (!editable && hovered.isEmpty())
			return;
		List<Component> lines = new ArrayList<>();
		if (!hovered.isEmpty())
			lines.addAll(getTooltipFromContainerItem(hovered));
		if (editable)
			lines.add(Component.translatable(p.mode == Pattern.Mode.CRAFTING ? "tomsapplicableenergies.provider.cell_hint.crafting"
				: "tomsapplicableenergies.provider.cell_hint").withStyle(ChatFormatting.GRAY));
		g.renderComponentTooltip(font, lines, mx, my);
	}

	// ------------------------------------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		painted.clear();
		if (button == 1 && modeButton.isMouseOver(mx, my)) {
			modeButton.playDownSound(minecraft.getSoundManager());
			cycleMode(-1);
			return true;
		}
		for (int i = 0; i < PatternProviderBlockEntity.PATTERNS; i++) {
			if (in(mx, my, tabX(i), tabY())) {
				selected = i;
				return true;
			}
		}
		Pattern p = pattern();
		if (p != null) {
			if (p.mode == Pattern.Mode.MECHANICAL) {
				if (inMini(mx, my)) {
					minecraft.setScreen(new LargeGridScreen(this));
					return true;
				}
			} else {
				for (int i = 0; i < Pattern.SMALL; i++)
					if (in(mx, my, inX(i), inY(i))) {
						clickCell(ProviderEdit.SET_INPUT, i, p.inputs[i], p.inputAmounts[i], button);
						painted.add(i);
						return true;
					}
			}
			if (p.mode != Pattern.Mode.CRAFTING)
				for (int i = 0; i < outputs(p); i++)
					if (in(mx, my, outX(), outSlotY(p, i))) {
						clickCell(ProviderEdit.SET_OUTPUT, i, p.outputs[i], p.outputAmounts[i], button);
						return true;
					}
		}
		return super.mouseClicked(mx, my, button);
	}

	private void clickCell(int op, int slot, ItemStack current, int amount, int button) {
		ItemStack carried = menu.getCarried();
		boolean shift = Screen.hasShiftDown();
		if (!carried.isEmpty() && button == 0) {
			send(op, slot, carried.copyWithCount(1), carried.getCount());
		} else if (!current.isEmpty()) {
			int step = shift ? 10 : 1;
			if (button == 0)
				send(op, slot, current, amount + step);
			else if (button == 1)
				send(op, slot, current, shift ? 0 : amount - 1);
		}
	}

	/** Dragging with an item held paints it into every cell passed over. */
	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		Pattern p = pattern();
		ItemStack carried = menu.getCarried();
		if (p != null && button == 0 && !carried.isEmpty() && p.mode != Pattern.Mode.MECHANICAL) {
			for (int i = 0; i < Pattern.SMALL; i++)
				if (in(mx, my, inX(i), inY(i))) {
					if (painted.add(i))
						send(ProviderEdit.SET_INPUT, i, carried.copyWithCount(1), p.mode == Pattern.Mode.PROCESSING ? carried.getCount() : 1);
					return true;
				}
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public java.util.List<Target> ghostTargets() {
		java.util.List<Target> out = new ArrayList<>();
		Pattern p = pattern();
		if (p == null)
			return out;
		if (p.mode != Pattern.Mode.MECHANICAL)
			for (int i = 0; i < Pattern.SMALL; i++) {
				int cell = i;
				out.add(new Target(new net.minecraft.client.renderer.Rect2i(inX(i), inY(i), 16, 16),
					s -> send(ProviderEdit.SET_INPUT, cell, s.copyWithCount(1), 1)));
			}
		if (p.mode != Pattern.Mode.CRAFTING)
			for (int i = 0; i < outputs(p); i++) {
				int cell = i;
				out.add(new Target(new net.minecraft.client.renderer.Rect2i(outX(), outSlotY(p, i), 16, 16),
					s -> send(ProviderEdit.SET_OUTPUT, cell, s.copyWithCount(1), 1)));
			}
		return out;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		Pattern p = pattern();
		if (p != null && sy != 0) {
			int d = sy > 0 ? 1 : -1;
			if (p.mode == Pattern.Mode.PROCESSING)
				for (int i = 0; i < Pattern.SMALL; i++)
					if (in(mx, my, inX(i), inY(i)) && !p.inputs[i].isEmpty()) {
						send(ProviderEdit.SET_INPUT, i, p.inputs[i], p.inputAmounts[i] + d);
						return true;
					}
			if (p.mode != Pattern.Mode.CRAFTING)
				for (int i = 0; i < outputs(p); i++)
					if (in(mx, my, outX(), outSlotY(p, i)) && !p.outputs[i].isEmpty()) {
						send(ProviderEdit.SET_OUTPUT, i, p.outputs[i], p.outputAmounts[i] + d);
						return true;
					}
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}
}
