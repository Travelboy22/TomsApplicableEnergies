package dev.travelboy.tomsapplicableenergies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Draws the craft marks on terminal slots. */
public final class TerminalOverlay {
	public static final int ACCENT = 0xFFFFC447;

	private TerminalOverlay() {}

	/**
	 * Out of stock: the item is dimmed and labelled "Craft". In stock: a small "+" in the corner
	 * (middle-click to order more).
	 */
	public static void drawBadge(GuiGraphics g, int x, int y, boolean outOfStock) {
		Font font = Minecraft.getInstance().font;
		g.pose().pushPose();
		g.pose().translate(0, 0, 300);
		if (outOfStock) {
			g.fill(x, y, x + 16, y + 16, 0x90202020);
			Component label = Component.translatable("tomsapplicableenergies.badge.craft");
			float scale = 0.5f;
			g.pose().pushPose();
			g.pose().translate(x + 8 - font.width(label) * scale / 2f, y + 11.5f, 0);
			g.pose().scale(scale, scale, 1);
			g.drawString(font, label, 0, 0, ACCENT, true);
			g.pose().popPose();
		} else {
			g.pose().pushPose();
			g.pose().translate(x - 0.5f, y - 1.5f, 0);
			g.pose().scale(0.75f, 0.75f, 1);
			g.drawString(font, "+", 0, 0, ACCENT, true);
			g.pose().popPose();
		}
		g.pose().popPose();
	}
}
