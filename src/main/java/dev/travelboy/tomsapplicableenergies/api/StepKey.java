package dev.travelboy.tomsapplicableenergies.api;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;

/**
 * Where an order step's recipe lives, saved with the order. Each kind writes a {@code type} so the
 * {@link SourceProvider} that made it can read it back.
 */
public interface StepKey {
	/** The recipe if it is loaded, else null. */
	@Nullable
	RecipeSource source(MinecraftServer server);

	/** A short id for this kind of key, unique across mods (for example "tomsapplicableenergies:pattern"). */
	String type();

	/** The key's own data (the type is added by the caller). */
	CompoundTag save();
}
