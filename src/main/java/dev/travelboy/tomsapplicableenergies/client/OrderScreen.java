package dev.travelboy.tomsapplicableenergies.client;

import java.util.ArrayList;
import java.util.List;

import com.tom.storagemod.util.IDataReceiver;

import dev.travelboy.tomsapplicableenergies.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Popup over a Tom's terminal: choose an amount, see what it takes, place the order. */
public class OrderScreen extends Screen implements IDataReceiver {
	private static final int W = 176, H = 216;
	private static final int LIST_X = 8, LIST_Y = 56, PER_ROW = 9;
	private final Screen parent;
	private final ItemStack item;
	private EditBox amountBox;
	private Button orderButton;
	private int amount = 1;
	private int requestedAmount = -1;
	private int requestDelay;
	private int left, top;
	private final List<Hover> hovers = new ArrayList<>();

	private record Hover(int x, int y, ItemStack stack, int count) {}

	public OrderScreen(Screen parent, ItemStack item) {
		super(Component.translatable("tomsapplicableenergies.order.title"));
		this.parent = parent;
		this.item = item.copyWithCount(1);
		ClientState.plan = null;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		// minus buttons on the left, the amount in the middle, plus buttons on the right
		int y = top + 30;
		int x = left + 7;
		for (int delta : new int[] { -64, -16, -1 }) {
			int w = delta == -1 ? 18 : 22;
			addRenderableWidget(amountButton(delta, x, y, w));
			x += w + 1;
		}
		amountBox = new EditBox(font, left + 74, y + 2, 28, 14, Component.translatable("tomsapplicableenergies.order.amount"));
		amountBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,7}"));
		amountBox.setValue(Integer.toString(amount));
		amountBox.setResponder(s -> {
			try {
				amount = s.isEmpty() ? 0 : Integer.parseInt(s);
			} catch (NumberFormatException e) {
				amount = 0;
			}
			requestDelay = 4;
		});
		addRenderableWidget(amountBox);
		setInitialFocus(amountBox);
		x = left + 105;
		for (int delta : new int[] { 1, 16, 64 }) {
			int w = delta == 1 ? 18 : 22;
			addRenderableWidget(amountButton(delta, x, y, w));
			x += w + 1;
		}
		orderButton = addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.order.confirm"), b -> confirm())
			.bounds(left + 7, top + H - 27, 79, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.order.back"), b -> onClose())
			.bounds(left + W - 86, top + H - 27, 79, 20).build());
	}

	private Button amountButton(int delta, int x, int y, int w) {
		return Button.builder(Component.literal((delta > 0 ? "+" : "") + delta), b -> setAmount(amount + delta))
			.bounds(x, y, w, 18).build();
	}

	private void setAmount(int a) {
		amount = Math.max(1, Math.min(a, 1_000_000));
		amountBox.setValue(Integer.toString(amount));
		requestDelay = 0;
	}

	private void confirm() {
		if (amount < 1 || ClientState.plan == null || !ClientState.plan.craftable())
			return;
		PacketDistributor.sendToServer(new Payloads.PlaceOrder(item, amount));
		onClose();
	}

	@Override
	public void tick() {
		if (amount >= 1 && amount != requestedAmount && requestDelay-- <= 0) {
			requestedAmount = amount;
			PacketDistributor.sendToServer(new Payloads.PlanRequest(item, amount));
		}
		Payloads.PlanView plan = ClientState.plan;
		orderButton.active = amount >= 1 && plan != null && plan.craftable() && plan.amount() == amount;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if ((key == 257 || key == 335) && orderButton.active) {
			confirm();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		hovers.clear();
		TomsGui.slot(g, left + 8, top + 8);
		g.renderItem(item, left + 8, top + 8);
		g.drawString(font, trim(Component.translatable("tomsapplicableenergies.order.heading", item.getHoverName()), W - 40), left + 30,
			top + 9, TomsGui.TEXT, false);
		g.drawString(font, Component.translatable("tomsapplicableenergies.order.amount"), left + 30, top + 19, 0xFF707070, false);

		int y = top + LIST_Y;
		Payloads.PlanView plan = ClientState.plan;
		if (plan == null || plan.amount() != amount) {
			g.drawString(font, Component.translatable("tomsapplicableenergies.order.checking"), left + LIST_X, y, 0xFF707070, false);
		} else if (!plan.craftable()) {
			g.drawWordWrap(font, Component.translatable("tomsapplicableenergies.order.not_craftable"), left + LIST_X, y, W - 16, TomsGui.TEXT_RED);
		} else {
			y = section(g, Component.translatable("tomsapplicableenergies.order.crafts"), plan.crafts(), y, TomsGui.TEXT_GREEN, 2);
			y = section(g, Component.translatable("tomsapplicableenergies.order.uses"), plan.uses(), y, TomsGui.TEXT, 2);
			if (!plan.missing().isEmpty()) {
				y = section(g, Component.translatable("tomsapplicableenergies.order.missing"), plan.missing(), y, TomsGui.TEXT_RED, 1);
				g.drawWordWrap(font, Component.translatable("tomsapplicableenergies.order.missing_note"), left + LIST_X, y, W - 16, 0xFF707070);
			}
		}
		for (Hover h : hovers) {
			if (mouseX >= h.x && mouseY >= h.y && mouseX < h.x + 16 && mouseY < h.y + 16) {
				List<Component> tip = new ArrayList<>(getTooltipFromItem(minecraft, h.stack));
				tip.add(Component.translatable("tomsapplicableenergies.order.count", h.count).withStyle(ChatFormatting.GRAY));
				g.renderComponentTooltip(font, tip, mouseX, mouseY);
			}
		}
	}

	private net.minecraft.util.FormattedCharSequence trim(Component c, int width) {
		List<net.minecraft.util.FormattedCharSequence> lines = font.split(c, width);
		return lines.isEmpty() ? net.minecraft.util.FormattedCharSequence.EMPTY : lines.get(0);
	}

	/** A titled row of item slots, like the terminal's grid. */
	private int section(GuiGraphics g, Component title, List<Payloads.Line> lines, int y, int color, int maxRows) {
		if (lines.isEmpty())
			return y;
		g.drawString(font, title, left + LIST_X, y, color, false);
		y += 10;
		int shown = Math.min(lines.size(), PER_ROW * maxRows);
		int rows = (shown + PER_ROW - 1) / PER_ROW;
		for (int i = 0; i < rows * PER_ROW; i++)
			TomsGui.slot(g, left + LIST_X + (i % PER_ROW) * 18, y + (i / PER_ROW) * 18);
		for (int i = 0; i < shown; i++) {
			Payloads.Line l = lines.get(i);
			int x = left + LIST_X + (i % PER_ROW) * 18;
			int iy = y + (i / PER_ROW) * 18;
			g.renderItem(l.stack(), x, iy);
			g.renderItemDecorations(font, l.stack(), x, iy, compact(l.count()));
			hovers.add(new Hover(x, iy, l.stack(), l.count()));
		}
		return y + rows * 18 + 4;
	}

	private static String compact(int n) {
		if (n < 1000)
			return Integer.toString(n);
		if (n < 1_000_000)
			return (n / 100) / 10f + "k";
		return (n / 100_000) / 10f + "M";
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.renderBackground(g, mouseX, mouseY, partial);
		TomsGui.panel(g, left, top, W, H);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Tom's sends terminal updates to the open screen; pass them on so the terminal stays in sync. */
	@Override
	public void receive(CompoundTag tag) {
		if (parent instanceof IDataReceiver r)
			r.receive(tag);
	}
}
