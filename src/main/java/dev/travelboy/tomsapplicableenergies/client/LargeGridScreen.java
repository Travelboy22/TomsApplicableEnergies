package dev.travelboy.tomsapplicableenergies.client;

import java.util.ArrayList;
import java.util.List;

import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.ProviderEdit;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The full 9x9 grid of a Mechanical pattern, for a large grid of Mechanical Crafters. Pick an item from your
 * inventory on the right, then click cells to place it; right-click a cell to clear it. The pattern is laid out from
 * the top-left corner, as the crafters are seen from the front.
 */
public class LargeGridScreen extends Screen {
	private static final int CELL = 18, W = 8 + 9 * CELL + 10 + 4 * CELL + 8, H = 20 + 9 * CELL + 34;

	private final PatternProviderScreen parent;
	private ItemStack chosen = ItemStack.EMPTY;
	private int left, top;

	public LargeGridScreen(PatternProviderScreen parent) {
		super(Component.translatable("tomsapplicableenergies.provider.large.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
			.bounds(left + W - 68, top + H - 26, 60, 18).build());
		addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.provider.clear"), b -> {
			Pattern p = parent.pattern();
			if (p != null)
				for (int i = 0; i < Pattern.INPUTS; i++)
					if (!p.inputs[i].isEmpty())
						parent.send(ProviderEdit.SET_INPUT, i, ItemStack.EMPTY, 0);
		}).bounds(left + 8, top + H - 26, 60, 18).build());
	}

	private int cellX(int i) { return left + 8 + (i % 9) * CELL; }
	private int cellY(int i) { return top + 20 + (i / 9) * CELL; }
	private int palX(int i) { return left + 8 + 9 * CELL + 10 + (i % 4) * CELL; }
	private int palY(int i) { return top + 20 + (i / 4) * CELL; }

	private static boolean in(double mx, double my, int x, int y) {
		return mx >= x && my >= y && mx < x + 16 && my < y + 16;
	}

	/** Distinct items in the player's inventory, to pick from. */
	private List<ItemStack> palette() {
		List<ItemStack> out = new ArrayList<>();
		if (minecraft == null || minecraft.player == null)
			return out;
		for (ItemStack s : minecraft.player.getInventory().items) {
			if (s.isEmpty() || out.stream().anyMatch(o -> ItemStack.isSameItemSameComponents(o, s)))
				continue;
			out.add(s.copyWithCount(1));
			if (out.size() == 36)
				break;
		}
		return out;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
		super.renderBackground(g, mx, my, partial);
		TomsGui.panel(g, left, top, W, H);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		g.drawString(font, title, left + 8, top + 7, TomsGui.TEXT, false);
		Pattern p = parent.pattern();
		if (p == null)
			return;
		ItemStack hover = ItemStack.EMPTY;
		for (int i = 0; i < Pattern.INPUTS; i++) {
			TomsGui.slot(g, cellX(i), cellY(i));
			if (!p.inputs[i].isEmpty())
				g.renderItem(p.inputs[i], cellX(i), cellY(i));
			if (in(mx, my, cellX(i), cellY(i))) {
				g.fill(cellX(i), cellY(i), cellX(i) + 16, cellY(i) + 16, 0x50FFFFFF);
				hover = p.inputs[i];
			}
		}
		List<ItemStack> pal = palette();
		for (int i = 0; i < 36; i++) {
			TomsGui.slot(g, palX(i), palY(i));
			if (i >= pal.size())
				continue;
			g.renderItem(pal.get(i), palX(i), palY(i));
			if (ItemStack.isSameItemSameComponents(pal.get(i), chosen))
				g.fill(palX(i), palY(i), palX(i) + 16, palY(i) + 16, 0x60E0C060);
			if (in(mx, my, palX(i), palY(i)))
				hover = pal.get(i);
		}
		int[] size = p.largeSize();
		g.drawString(font, Component.translatable("tomsapplicableenergies.provider.large.size", size[0], size[1]), left + 76, top + H - 21,
			TomsGui.TEXT, false);
		if (!hover.isEmpty()) {
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, hover));
			lines.add(Component.translatable("tomsapplicableenergies.provider.large.hint").withStyle(ChatFormatting.GRAY));
			g.renderComponentTooltip(font, lines, mx, my);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		List<ItemStack> pal = palette();
		for (int i = 0; i < pal.size(); i++)
			if (in(mx, my, palX(i), palY(i))) {
				chosen = pal.get(i);
				return true;
			}
		for (int i = 0; i < Pattern.INPUTS; i++)
			if (in(mx, my, cellX(i), cellY(i))) {
				if (button == 1)
					parent.send(ProviderEdit.SET_INPUT, i, ItemStack.EMPTY, 0);
				else if (!chosen.isEmpty())
					parent.send(ProviderEdit.SET_INPUT, i, chosen, 1);
				return true;
			}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
