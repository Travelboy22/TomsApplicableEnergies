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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Edits the provider's patterns. Pattern cells are ghost slots: click with an item to set it, click with an empty
 * hand to add one, right-click to take one away (Shift: 10 at a time, or clear), or scroll over a cell.
 */
public class PatternProviderScreen extends AbstractContainerScreen<PatternProviderMenu> {
	private static final int GRID_X = 8, GRID_Y = 62, OUT_X = 98, CELL = 18;

	private int selected;
	private Button modeButton, pullButton, blockingButton;

	public PatternProviderScreen(PatternProviderMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		imageWidth = 176;
		imageHeight = 232;
		inventoryLabelY = PatternProviderMenu.INV_Y - 11;
	}

	@Nullable
	private PatternProviderBlockEntity be() {
		return minecraft != null && minecraft.level != null
			&& minecraft.level.getBlockEntity(menu.pos) instanceof PatternProviderBlockEntity p ? p : null;
	}

	@Nullable
	private Pattern pattern() {
		PatternProviderBlockEntity be = be();
		return be == null ? null : be.patterns[selected];
	}

	@Override
	protected void init() {
		super.init();
		modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
			Pattern p = pattern();
			if (p != null)
				send(ProviderEdit.SET_MODE, 0, ItemStack.EMPTY, p.mode == Pattern.Mode.CRAFTING ? 0 : 1);
		}).bounds(leftPos + 8, topPos + 40, 80, 18).build());
		pullButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
			PatternProviderBlockEntity be = be();
			if (be != null)
				send(ProviderEdit.SET_PULL, 0, ItemStack.EMPTY, be.pullResults ? 0 : 1);
		}).bounds(leftPos + 120, topPos + 62, 50, 18).build());
		blockingButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
			PatternProviderBlockEntity be = be();
			if (be != null)
				send(ProviderEdit.SET_BLOCKING, 0, ItemStack.EMPTY, be.blocking ? 0 : 1);
		}).bounds(leftPos + 120, topPos + 84, 50, 18).build());
		addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.provider.clear"),
			b -> send(ProviderEdit.CLEAR, 0, ItemStack.EMPTY, 0)).bounds(leftPos + 120, topPos + 106, 50, 18).build());
	}

	private void send(int op, int slot, ItemStack stack, int amount) {
		PacketDistributor.sendToServer(new ProviderEdit(menu.pos, op, selected, slot, stack, amount));
	}

	@Override
	public void containerTick() {
		super.containerTick();
		PatternProviderBlockEntity be = be();
		Pattern p = pattern();
		if (be == null || p == null)
			return;
		modeButton.setMessage(Component.translatable(p.mode == Pattern.Mode.CRAFTING
			? "tomsapplicableenergies.provider.mode.crafting" : "tomsapplicableenergies.provider.mode.processing"));
		modeButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(
			p.mode == Pattern.Mode.CRAFTING ? "tomsapplicableenergies.provider.mode.crafting.tip" : "tomsapplicableenergies.provider.mode.processing.tip")));
		pullButton.setMessage(Component.translatable(be.pullResults ? "tomsapplicableenergies.provider.pull.on" : "tomsapplicableenergies.provider.pull.off"));
		pullButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("tomsapplicableenergies.provider.pull.tip")));
		blockingButton.setMessage(Component.translatable(be.blocking ? "tomsapplicableenergies.provider.blocking.on" : "tomsapplicableenergies.provider.blocking.off"));
		blockingButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("tomsapplicableenergies.provider.blocking.tip")));
	}

	// ------------------------------------------------------------------------------------------- layout helpers

	private int tabX(int i) { return leftPos + 8 + i * CELL; }
	private int tabY() { return topPos + 18; }
	private int inX(int i) { return leftPos + GRID_X + (i % 3) * CELL; }
	private int inY(int i) { return topPos + GRID_Y + (i / 3) * CELL; }
	private int outX() { return leftPos + OUT_X; }
	private int outY(int i) { return topPos + GRID_Y + i * CELL; }

	private static boolean in(double mx, double my, int x, int y) {
		return mx >= x && my >= y && mx < x + 16 && my < y + 16;
	}

	private void slot(GuiGraphics g, int x, int y) {
		TomsGui.slot(g, x, y);
	}

	// ------------------------------------------------------------------------------------------- drawing

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
		TomsGui.panel(g, leftPos, topPos, imageWidth, imageHeight);
		for (Slot s : slotsList())
			slot(g, leftPos + s.x, topPos + s.y);

		PatternProviderBlockEntity be = be();
		if (be == null)
			return;
		for (int i = 0; i < PatternProviderBlockEntity.PATTERNS; i++) {
			slot(g, tabX(i), tabY());
			if (i == selected)
				g.fill(tabX(i), tabY(), tabX(i) + 16, tabY() + 16, 0xFFB08C50);
			ItemStack out = be.patterns[i].mainOutput();
			if (!out.isEmpty())
				g.renderItem(out, tabX(i), tabY());
			else
				g.drawString(font, String.valueOf(i + 1), tabX(i) + 5, tabY() + 4, 0xFF404040, false);
		}
		Pattern p = be.patterns[selected];
		for (int i = 0; i < Pattern.INPUTS; i++) {
			slot(g, inX(i), inY(i));
			if (!p.inputs[i].isEmpty()) {
				g.renderItem(p.inputs[i], inX(i), inY(i));
				if (p.mode == Pattern.Mode.PROCESSING)
					g.renderItemDecorations(font, p.inputs[i], inX(i), inY(i), String.valueOf(p.inputAmounts[i]));
			}
		}
		// arrow
		int ax = leftPos + 66, ay = topPos + GRID_Y + 20;
		g.fill(ax, ay + 3, ax + 20, ay + 7, 0xFF8B8B8B);
		for (int k = 0; k < 6; k++)
			g.fill(ax + 20 + k, ay + k - 1, ax + 21 + k, ay + 11 - k, 0xFF8B8B8B);
		int outs = p.mode == Pattern.Mode.CRAFTING ? 1 : Pattern.OUTPUTS;
		for (int i = 0; i < outs; i++) {
			int y = p.mode == Pattern.Mode.CRAFTING ? outY(1) : outY(i);
			slot(g, outX(), y);
			if (!p.outputs[i].isEmpty()) {
				g.renderItem(p.outputs[i], outX(), y);
				g.renderItemDecorations(font, p.outputs[i], outX(), y, String.valueOf(p.outputAmounts[i]));
			}
		}
	}

	private List<Slot> slotsList() {
		List<Slot> out = new ArrayList<>();
		for (net.minecraft.world.inventory.Slot s : menu.slots)
			out.add(new Slot(s.x, s.y));
		return out;
	}

	private record Slot(int x, int y) {}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
		g.drawString(font, Component.translatable("tomsapplicableenergies.provider.settings"), 120, 50, 0xFF404040, false);
		PatternProviderBlockEntity be = be();
		if (be != null && minecraft != null && minecraft.level != null) {
			BlockState target = minecraft.level.getBlockState(be.targetPos());
			Component name = target.isAir() ? Component.translatable("tomsapplicableenergies.provider.target.none")
				: target.getBlock().getName();
			g.drawString(font, Component.translatable("tomsapplicableenergies.provider.target", name), 8, GRID_Y + 3 * CELL + 6,
				0xFF404040, false);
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
		ItemStack hovered = ItemStack.EMPTY;
		boolean editable = false;
		for (int i = 0; i < Pattern.INPUTS; i++)
			if (in(mx, my, inX(i), inY(i))) {
				hovered = p.inputs[i];
				editable = true;
			}
		int outs = p.mode == Pattern.Mode.CRAFTING ? 1 : Pattern.OUTPUTS;
		for (int i = 0; i < outs; i++) {
			int y = p.mode == Pattern.Mode.CRAFTING ? outY(1) : outY(i);
			if (in(mx, my, outX(), y)) {
				hovered = p.outputs[i];
				editable = p.mode == Pattern.Mode.PROCESSING;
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
		for (int i = 0; i < PatternProviderBlockEntity.PATTERNS; i++) {
			if (in(mx, my, tabX(i), tabY())) {
				selected = i;
				return true;
			}
		}
		Pattern p = pattern();
		if (p != null) {
			for (int i = 0; i < Pattern.INPUTS; i++)
				if (in(mx, my, inX(i), inY(i))) {
					clickCell(ProviderEdit.SET_INPUT, i, p.inputs[i], p.inputAmounts[i], button);
					return true;
				}
			if (p.mode == Pattern.Mode.PROCESSING)
				for (int i = 0; i < Pattern.OUTPUTS; i++)
					if (in(mx, my, outX(), outY(i))) {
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

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		Pattern p = pattern();
		if (p != null && sy != 0) {
			int d = sy > 0 ? 1 : -1;
			for (int i = 0; i < Pattern.INPUTS; i++)
				if (in(mx, my, inX(i), inY(i)) && !p.inputs[i].isEmpty()) {
					send(ProviderEdit.SET_INPUT, i, p.inputs[i], p.inputAmounts[i] + d);
					return true;
				}
			if (p.mode == Pattern.Mode.PROCESSING)
				for (int i = 0; i < Pattern.OUTPUTS; i++)
					if (in(mx, my, outX(), outY(i)) && !p.outputs[i].isEmpty()) {
						send(ProviderEdit.SET_OUTPUT, i, p.outputs[i], p.outputAmounts[i] + d);
						return true;
					}
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}
}
