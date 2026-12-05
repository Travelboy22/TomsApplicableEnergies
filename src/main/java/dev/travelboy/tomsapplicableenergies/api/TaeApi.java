package dev.travelboy.tomsapplicableenergies.api;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import dev.travelboy.tomsapplicableenergies.order.OrderManager;

import net.minecraft.world.item.ItemStack;

/**
 * Entry point for other mods. When Tom's Applicable Energies is installed it runs the terminal's orders, and other
 * mods add their recipes through a {@link SourceProvider}. Call {@link #register} during mod construction or common
 * setup.
 */
public final class TaeApi {
	private static final List<SourceProvider> PROVIDERS = new CopyOnWriteArrayList<>();

	private TaeApi() {}

	public static void register(SourceProvider provider) {
		PROVIDERS.add(provider);
	}

	public static List<SourceProvider> providers() {
		return PROVIDERS;
	}

	/** A finished item reached the storage of this network: counts it for running orders that wait for it. */
	public static void itemArrived(UUID network, ItemStack stack, int amount) {
		OrderManager.onArrival(network, stack, amount);
	}

	/** Items that running orders still wait for on this network. */
	public static List<ItemStack> awaited(UUID network) {
		return OrderManager.awaited(network);
	}
}
