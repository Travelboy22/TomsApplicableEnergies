package dev.travelboy.tomsapplicableenergies.api;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/** What happened when an order step asked a recipe to send ingredients. */
public sealed interface FireResult {
	/** Ingredients for this many batches went out. */
	record Sent(int batches) implements FireResult {}

	/** Not enough ingredients: these are short (the stack count is the amount missing). */
	record Missing(List<ItemStack> missing) implements FireResult {}

	/** The machine or sender cannot take more right now; try again later. */
	record Busy() implements FireResult {}

	/** Something is set up wrong; {@code reason} picks the status text ("storage", "target", "recipe", ...). */
	record Broken(String reason) implements FireResult {}
}
