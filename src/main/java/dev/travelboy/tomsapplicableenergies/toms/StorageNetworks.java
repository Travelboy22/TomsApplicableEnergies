package dev.travelboy.tomsapplicableenergies.toms;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tom.storagemod.block.entity.IInventoryConnector;
import com.tom.storagemod.inventory.IInventoryAccess;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Tom's storage (one Inventory Connector) as a "network" for orders, next to Create's logistics networks. Its id is
 * derived from the connector's dimension and position, so it stays the same across restarts.
 */
public final class StorageNetworks {
	private static final Map<UUID, WeakReference<IInventoryConnector>> KNOWN = new HashMap<>();

	private StorageNetworks() {}

	public static UUID idOf(IInventoryConnector connector) {
		BlockEntity be = (BlockEntity) connector;
		String key = "tomsapplicableenergies:storage:" + (be.getLevel() == null ? "?" : be.getLevel().dimension().location())
			+ ":" + be.getBlockPos().asLong();
		UUID id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
		synchronized (KNOWN) {
			KNOWN.put(id, new WeakReference<>(connector));
		}
		return id;
	}

	public static boolean isStorage(UUID id) {
		synchronized (KNOWN) {
			return KNOWN.containsKey(id);
		}
	}

	@Nullable
	public static IInventoryConnector get(UUID id) {
		synchronized (KNOWN) {
			WeakReference<IInventoryConnector> ref = KNOWN.get(id);
			IInventoryConnector c = ref == null ? null : ref.get();
			if (c == null || ((BlockEntity) c).isRemoved())
				return null;
			return c;
		}
	}

	/** The merged storage of this network, or null if it is not loaded or has no inventories. */
	@Nullable
	public static IInventoryAccess access(UUID id) {
		IInventoryConnector c = get(id);
		return c == null || !c.hasConnectedInventories() ? null : c.getMergedHandler();
	}

	/** Everything in the storage, counted per item. */
	public static dev.travelboy.tomsapplicableenergies.api.Stock summary(UUID id) {
		dev.travelboy.tomsapplicableenergies.api.Stock out = new dev.travelboy.tomsapplicableenergies.api.Stock();
		IInventoryAccess access = access(id);
		if (access == null)
			return out;
		IItemHandler h = access.getPlatformHandler();
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (!s.isEmpty())
				out.add(s.copy());
		}
		return out;
	}

	/** How many of this item the storage holds. */
	public static int count(IInventoryAccess access, ItemStack item) {
		IItemHandler h = access.getPlatformHandler();
		int n = 0;
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (ItemStack.isSameItemSameComponents(s, item))
				n += s.getCount();
		}
		return n;
	}

	public static void clear() {
		synchronized (KNOWN) {
			KNOWN.clear();
		}
	}
}
