package dev.travelboy.tomsapplicableenergies.client;

import java.util.List;

import com.tom.storagemod.util.IDataReceiver;

import dev.travelboy.tomsapplicableenergies.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lists the orders of the terminal's networks, with progress, status and a cancel button. */
public class OrdersScreen extends Screen implements IDataReceiver {
	private static final int W = 230, ROW = 26, ROWS = 6;
	private static final int H = 34 + ROW * ROWS + 30;
	private final Screen parent;
	private int left, top, scroll, refresh;
	private List<Payloads.OrderView> shownFor;
	private int shownScroll = -1;

	public OrdersScreen(Screen parent) {
		super(Component.translatable("tomsapplicableenergies.orders.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		PacketDistributor.sendToServer(new Payloads.OrdersRequest());
		rebuild();
	}

	private void rebuild() {
		clearWidgets();
		List<Payloads.OrderView> orders = ClientState.orders;
		shownFor = orders;
		shownScroll = scroll;
		for (int i = 0; i < ROWS; i++) {
			int idx = scroll + i;
			if (idx >= orders.size())
				break;
			Payloads.OrderView o = orders.get(idx);
			if (o.state() != 0)
				continue;
			int y = top + 30 + i * ROW;
			addRenderableWidget(Button.builder(Component.literal("×"), b -> PacketDistributor.sendToServer(new Payloads.CancelOrder(o.id())))
				.bounds(left + W - 25, y + 4, 16, 16)
				.tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("tomsapplicableenergies.orders.cancel")))
				.build());
		}
		addRenderableWidget(Button.builder(Component.translatable("tomsapplicableenergies.order.back"), b -> onClose())
			.bounds(left + W / 2 - 50, top + H - 26, 100, 20).build());
	}

	@Override
	public void tick() {
		if (refresh-- <= 0) {
			refresh = 20;
			PacketDistributor.sendToServer(new Payloads.OrdersRequest());
		}
		int max = Math.max(0, ClientState.orders.size() - ROWS);
		scroll = Math.min(scroll, max);
		if (shownFor != ClientState.orders || shownScroll != scroll)
			rebuild();
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		int max = Math.max(0, ClientState.orders.size() - ROWS);
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
		return true;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		g.drawString(font, title, left + 8, top + 8, TomsGui.TEXT, false);
		List<Payloads.OrderView> orders = ClientState.orders;
		if (orders.isEmpty()) {
			g.drawWordWrap(font, Component.translatable("tomsapplicableenergies.orders.none"), left + 10, top + 34, W - 20, 0xFF707070);
			return;
		}
		for (int i = 0; i < ROWS; i++) {
			int idx = scroll + i;
			if (idx >= orders.size())
				break;
			Payloads.OrderView o = orders.get(idx);
			int y = top + 30 + i * ROW;
			TomsGui.slot(g, left + 9, y + 4);
			g.renderItem(o.item(), left + 9, y + 4);
			Component name = Component.literal(o.amount() + " x ").append(o.item().getHoverName());
			String progress = o.delivered() + "/" + o.amount();
			int progressX = left + W - 30 - font.width(progress);
			// the bar sits just left of the count, however wide it is, and the name stops short of the bar
			int barX = progressX - 30;
			g.drawString(font, trim(name, barX - 4 - (left + 30)), left + 30, y + 2, TomsGui.TEXT, false);
			int color = o.state() == 1 ? TomsGui.TEXT_GREEN : o.state() == 2 ? 0xFF707070 : TomsGui.TEXT_GOLD;
			g.drawString(font, trim(o.status(), W - 62), left + 30, y + 13, color, false);
			g.drawString(font, progress, progressX, y + 2, TomsGui.TEXT, false);
			float done = o.delivered() / (float) Math.max(1, o.amount());
			TomsGui.bar(g, barX, y + 5, 26, done, o.state() == 1 ? 0xFF5FB33A : 0xFFC08A2A);
			if (i < ROWS - 1)
				g.fill(left + 7, y + ROW - 2, left + W - 7, y + ROW - 1, 0xFFA0A0A0);
			if (mouseX >= left + 30 && mouseX < left + W - 30 && mouseY >= y && mouseY < y + ROW - 2) {
				// the whole status, wrapped, for when the line above is cut short
				List<FormattedCharSequence> tip = new java.util.ArrayList<>();
				tip.add(o.item().getHoverName().getVisualOrderText());
				tip.add(Component.translatable("tomsapplicableenergies.orders.owner", o.owner()).withStyle(ChatFormatting.GRAY).getVisualOrderText());
				tip.add(Component.translatable("tomsapplicableenergies.orders.batches", o.batchesSent(), o.batchesTotal()).withStyle(ChatFormatting.GRAY)
					.getVisualOrderText());
				tip.addAll(font.split(o.status().copy().withStyle(st -> st.withColor(color)), 200));
				g.renderTooltip(font, tip, mouseX, mouseY);
			}
		}
	}

	/** The text, cut short with "..." when it does not fit (hover the row to read all of it). */
	private FormattedCharSequence trim(Component c, int width) {
		if (font.width(c) <= width)
			return c.getVisualOrderText();
		net.minecraft.network.chat.FormattedText cut = font.substrByWidth(c, width - font.width("..."));
		return net.minecraft.locale.Language.getInstance().getVisualOrder(
			net.minecraft.network.chat.FormattedText.composite(cut, net.minecraft.network.chat.FormattedText.of("...", c.getStyle())));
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

	@Override
	public void receive(CompoundTag tag) {
		if (parent instanceof IDataReceiver r)
			r.receive(tag);
	}
}
