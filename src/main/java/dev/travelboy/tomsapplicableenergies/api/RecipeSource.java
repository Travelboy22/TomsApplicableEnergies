package dev.travelboy.tomsapplicableenergies.api;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.world.item.ItemStack;

/**
 * Something an order can run: a pattern in a Pattern Provider, or a recipe another mod adds through a
 * {@link SourceProvider} (Tom's Creative Crafting adds Create factory gauges this way).
 */
public interface RecipeSource {
	/** Where this recipe lives, to find it again later (saved with orders). */
	StepKey key();

	/** The network whose stock feeds this recipe and where its output is counted. */
	UUID network();

	/** One of the item it makes. */
	ItemStack output();

	/** How many items one batch makes. */
	int perBatch();

	/** Ingredients per batch, or null if the recipe cannot be read right now. */
	@Nullable
	List<Ingredient> ingredients();

	/** Whether this is still a complete recipe that can take orders. */
	boolean valid();

	/** Sends ingredients for up to this many batches. */
	FireResult fire(int batches);

	/** Text for the order status when this recipe is not loaded or changed ("Pattern Provider", "Gauge"). */
	default String kind() {
		return "provider";
	}

	/** One ingredient: an item from a network, this many per batch, and the recipe that makes it, if it is known. */
	record Ingredient(UUID network, ItemStack item, int perBatch, @Nullable RecipeSource madeBy) {}
}
