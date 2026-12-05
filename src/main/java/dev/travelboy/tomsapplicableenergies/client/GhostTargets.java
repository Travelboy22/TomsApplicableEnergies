package dev.travelboy.tomsapplicableenergies.client;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;

/** A screen with pattern cells that items can be dropped on from JEI or EMI. */
public interface GhostTargets {
	List<Target> ghostTargets();

	/** One cell, in screen coordinates, and what dropping an item on it does. */
	record Target(Rect2i area, Consumer<ItemStack> accept) {}

	/** The target under a point, or null. */
	static Target at(GhostTargets screen, int x, int y) {
		for (Target t : screen.ghostTargets())
			if (t.area.contains(x, y))
				return t;
		return null;
	}
}
