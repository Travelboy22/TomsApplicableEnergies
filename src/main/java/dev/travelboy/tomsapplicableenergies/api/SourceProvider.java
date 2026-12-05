package dev.travelboy.tomsapplicableenergies.api;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/**
 * Adds recipes from another mod to the terminal's orders. Register one with {@link TaeApi#register}. A network is
 * any id the provider chooses; recipes, stock and order arrivals are all matched by it.
 */
public interface SourceProvider {
	/** Networks a Tom's terminal at this position reaches through this provider (none if it reaches nothing). */
	Set<UUID> networksFor(Level level, BlockPos terminalPos);

	/** Recipes on this network that can take orders, or an empty list if the network is not this provider's. */
	List<RecipeSource> sources(UUID network);

	/** What this network holds, or null if it is not one of this provider's networks. */
	@Nullable
	Stock stock(UUID network);

	/** Reads back a key this provider's recipes wrote, or null if {@code type} is not one of its keys. */
	@Nullable
	StepKey loadKey(String type, CompoundTag data);
}
