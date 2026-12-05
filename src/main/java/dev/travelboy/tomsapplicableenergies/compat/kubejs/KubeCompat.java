package dev.travelboy.tomsapplicableenergies.compat.kubejs;

import javax.annotation.Nullable;

import dev.travelboy.tomsapplicableenergies.order.CraftOrder;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * The only door from the mod into its KubeJS integration. It has no KubeJS imports, so it is safe to call without
 * KubeJS: every method returns at once when KubeJS is not installed, and only then touches {@link TaeKubeEvents}.
 */
public final class KubeCompat {
	private KubeCompat() {}

	public static final boolean ACTIVE = ModList.get() != null && ModList.get().isLoaded("kubejs");

	/** Lets scripts refuse an order. Returns null to allow it, or the reason shown to the player. */
	@Nullable
	public static Component orderPlaced(java.util.UUID owner, String ownerName, ItemStack item, int amount) {
		return ACTIVE ? TaeKubeEvents.placed(owner, ownerName, item, amount) : null;
	}

	public static void orderFinished(CraftOrder order) {
		if (ACTIVE)
			TaeKubeEvents.finished(order);
	}

	/** Lets scripts stop a provider before it pushes a batch. Returns false to stop it. */
	public static boolean patternRun(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, ItemStack output, String mode,
		int batches) {
		return !ACTIVE || TaeKubeEvents.patternRun(level, pos, output, mode, batches);
	}

	public static void orderCancelled(CraftOrder order) {
		if (ACTIVE)
			TaeKubeEvents.cancelled(order);
	}
}
