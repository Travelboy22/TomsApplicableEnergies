package dev.travelboy.tomsapplicableenergies.provider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import dev.travelboy.tomsapplicableenergies.api.RecipeSource;

/** Loaded Pattern Providers (server side), found by the storage network they are cabled to. */
public final class ProviderRegistry {
	private static final Set<PatternProviderBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

	private ProviderRegistry() {}

	public static synchronized void add(PatternProviderBlockEntity be) {
		LOADED.add(be);
	}

	public static synchronized void remove(PatternProviderBlockEntity be) {
		LOADED.remove(be);
	}

	public static synchronized void clear() {
		LOADED.clear();
	}

	private static synchronized List<PatternProviderBlockEntity> on(UUID storage) {
		List<PatternProviderBlockEntity> out = new ArrayList<>();
		for (PatternProviderBlockEntity be : LOADED)
			if (!be.isRemoved() && storage.equals(be.storageId()))
				out.add(be);
		out.sort((a, b) -> a.getBlockPos().compareTo(b.getBlockPos()));
		return out;
	}

	public static boolean hasProviders(UUID storage) {
		return !on(storage).isEmpty();
	}

	/** Every complete pattern of the providers on this storage network. */
	public static List<RecipeSource> sources(UUID storage) {
		List<RecipeSource> out = new ArrayList<>();
		for (PatternProviderBlockEntity be : on(storage))
			out.addAll(be.sources());
		return out;
	}
}
