package dev.travelboy.tomsapplicableenergies.provider;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

import dev.travelboy.tomsapplicableenergies.api.RecipeSource;
import dev.travelboy.tomsapplicableenergies.api.SourceProvider;
import dev.travelboy.tomsapplicableenergies.api.StepKey;
import dev.travelboy.tomsapplicableenergies.api.Stock;
import dev.travelboy.tomsapplicableenergies.toms.StorageNetworks;
import dev.travelboy.tomsapplicableenergies.toms.TerminalLinks;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/** The mod's own recipes: patterns in Pattern Providers, on the Tom's storage they are cabled to. */
public final class PatternSources implements SourceProvider {
	@Override
	public Set<UUID> networksFor(Level level, BlockPos terminalPos) {
		Set<UUID> out = new LinkedHashSet<>();
		for (InventoryConnectorBlockEntity c : TerminalLinks.connectorsFor(level, terminalPos)) {
			UUID id = StorageNetworks.idOf(c);
			if (ProviderRegistry.hasProviders(id))
				out.add(id);
		}
		return out;
	}

	@Override
	public List<RecipeSource> sources(UUID network) {
		return StorageNetworks.isStorage(network) ? ProviderRegistry.sources(network) : List.of();
	}

	@Override
	@Nullable
	public Stock stock(UUID network) {
		return StorageNetworks.isStorage(network) ? StorageNetworks.summary(network) : null;
	}

	@Override
	@Nullable
	public StepKey loadKey(String type, CompoundTag data) {
		return PatternKey.TYPE.equals(type) ? PatternKey.load(data) : null;
	}
}
