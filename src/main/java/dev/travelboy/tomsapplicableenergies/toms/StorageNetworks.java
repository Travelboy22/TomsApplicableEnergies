package dev.travelboy.tomsapplicableenergies.toms;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * A Tom's storage (one Inventory Connector) as a "network" for orders, next to Create's logistics networks. Its id is
 * derived from the connector's dimension and position, so it stays the same across restarts.
 */
public final class StorageNetworks {
	private static final Map<UUID, WeakReference<InventoryConnectorBlockEntity>> KNOWN = new HashMap<>();

	private StorageNetworks() {}

	public static UUID idOf(InventoryConnectorBlockEntity connector) {
		String key = "tomsapplicableenergies:storage:" + (connector.getLevel() == null ? "?" : connector.getLevel().dimension().location())
			+ ":" + connector.getBlockPos().asLong();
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
	public static InventoryConnectorBlockEntity get(UUID id) {
		synchronized (KNOWN) {
			WeakReference<InventoryConnectorBlockEntity> ref = KNOWN.get(id);
			InventoryConnectorBlockEntity c = ref == null ? null : ref.get();
			if (c == null || c.isRemoved())
				return null;
			return c;
		}
	}

	/** The merged storage of this network, or null if it is not loaded or has no inventories. */
	@Nullable
	public static IItemHandler access(UUID id) {
		return access(get(id));
	}

	/** The merged storage of a connector (all its inventories as one handler), or null if it has none. */
	@Nullable
	public static IItemHandler access(@Nullable InventoryConnectorBlockEntity c) {
		if (c == null || c.isRemoved())
			return null;
		IItemHandler h = c.getInventory().orElse(null);
		return h == null || h.getSlots() == 0 ? null : h;
	}

	/** Everything in the storage, counted per item. */
	public static dev.travelboy.tomsapplicableenergies.api.Stock summary(UUID id) {
		dev.travelboy.tomsapplicableenergies.api.Stock out = new dev.travelboy.tomsapplicableenergies.api.Stock();
		IItemHandler h = access(id);
		if (h == null)
			return out;
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (!s.isEmpty())
				out.add(s.copy());
		}
		return out;
	}

	/** How many of this item the storage holds. */
	public static int count(IItemHandler h, ItemStack item) {
		int n = 0;
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (ItemStack.isSameItemSameTags(s, item))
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
