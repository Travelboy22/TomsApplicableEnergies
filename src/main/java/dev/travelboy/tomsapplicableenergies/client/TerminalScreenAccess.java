package dev.travelboy.tomsapplicableenergies.client;

import net.minecraft.world.item.ItemStack;

/** Implemented on Tom's terminal screens by AbstractStorageTerminalScreenMixin. */
public interface TerminalScreenAccess {
	/** The stack in the terminal slot under the mouse, or empty. */
	ItemStack tcc$hoveredStack();
}
