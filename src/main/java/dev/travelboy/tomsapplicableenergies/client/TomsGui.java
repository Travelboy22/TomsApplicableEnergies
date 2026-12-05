package dev.travelboy.tomsapplicableenergies.client;

import net.minecraft.client.gui.GuiGraphics;

/** Draws screens in the look of Tom's Simple Storage: the grey bevelled container panel, slots and inset areas. */
public final class TomsGui {
	public static final int TEXT = 0xFF404040;
	public static final int TEXT_RED = 0xFFA01818;
	public static final int TEXT_GREEN = 0xFF2E7A1E;
	public static final int TEXT_GOLD = 0xFF8A5A10;

	private static final int FILL = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, SHADE = 0xFF555555, OUTLINE = 0xFF000000;
	private static final int SLOT = 0xFF8B8B8B, SLOT_DARK = 0xFF373737;

	private TomsGui() {}

	/** The container panel with its rounded black outline and bevel. */
	public static void panel(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x + 2, y, x + w - 2, y + 1, OUTLINE);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, OUTLINE);
		g.fill(x, y + 2, x + 1, y + h - 2, OUTLINE);
		g.fill(x + w - 1, y + 2, x + w, y + h - 2, OUTLINE);
		g.fill(x + 1, y + 1, x + 2, y + 2, OUTLINE);
		g.fill(x + w - 2, y + 1, x + w - 1, y + 2, OUTLINE);
		g.fill(x + 1, y + h - 2, x + 2, y + h - 1, OUTLINE);
		g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, OUTLINE);
		g.fill(x + 1, y + 2, x + w - 1, y + h - 2, FILL);
		g.fill(x + 2, y + 1, x + w - 2, y + h - 1, FILL);
		g.fill(x + 2, y + 1, x + w - 3, y + 3, LIGHT);
		g.fill(x + 1, y + 2, x + 3, y + h - 3, LIGHT);
		g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, SHADE);
		g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, SHADE);
		g.fill(x + 3, y + 3, x + w - 3, y + h - 3, FILL);
	}

	/** A sunken area, like a slot but any size (16x16 inside for a normal slot at x, y). */
	public static void inset(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x - 1, y - 1, x + w, y, SLOT_DARK);
		g.fill(x - 1, y - 1, x, y + h, SLOT_DARK);
		g.fill(x, y + h, x + w + 1, y + h + 1, LIGHT);
		g.fill(x + w, y, x + w + 1, y + h + 1, LIGHT);
		g.fill(x, y, x + w, y + h, SLOT);
	}

	/** A normal item slot whose item sits at x, y. */
	public static void slot(GuiGraphics g, int x, int y) {
		inset(g, x, y, 16, 16);
	}

	/** A thin sunken progress bar. */
	public static void bar(GuiGraphics g, int x, int y, int w, float progress, int color) {
		inset(g, x, y, w, 3);
		int fillW = Math.round(w * Math.max(0f, Math.min(1f, progress)));
		if (fillW > 0)
			g.fill(x, y, x + fillW, y + 3, color);
	}
}
