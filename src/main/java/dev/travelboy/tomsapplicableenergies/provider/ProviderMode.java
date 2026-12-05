package dev.travelboy.tomsapplicableenergies.provider;

import net.minecraft.util.StringRepresentable;

/** What a Pattern Provider's patterns do, shown on the back of the block. */
public enum ProviderMode implements StringRepresentable {
	NONE, PROCESSING, CRAFTING, MIXED;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}
}
