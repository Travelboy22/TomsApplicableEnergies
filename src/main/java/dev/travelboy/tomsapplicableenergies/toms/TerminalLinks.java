package dev.travelboy.tomsapplicableenergies.toms;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import com.tom.storagemod.block.entity.IInventoryConnector;
import com.tom.storagemod.inventory.InventoryCableNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Finds the Tom's storage connectors and recipe networks a terminal reaches. */
public final class TerminalLinks {
	private TerminalLinks() {}

	/** The storage connectors a terminal at this position uses (including linked connectors). */
	public static Set<IInventoryConnector> connectorsFor(Level level, BlockPos terminalPos) {
		Set<IInventoryConnector> out = Collections.newSetFromMap(new IdentityHashMap<>());
		for (BlockPos p : InventoryCableNetwork.getNetwork(level).getNetworkNodes(terminalPos)) {
			if (!level.isLoaded(p))
				continue;
			if (level.getBlockEntity(p) instanceof IInventoryConnector c && c.hasConnectedInventories())
				addWithLinked(c, out);
		}
		for (Direction d : Direction.values()) {
			BlockPos p = terminalPos.relative(d);
			if (level.isLoaded(p) && level.getBlockEntity(p) instanceof IInventoryConnector c && c.hasConnectedInventories())
				addWithLinked(c, out);
		}
		return out;
	}

	private static void addWithLinked(IInventoryConnector c, Set<IInventoryConnector> out) {
		if (!out.add(c))
			return;
		for (IInventoryConnector linked : c.getConnectedConnectors())
			if (linked != null)
				addWithLinked(linked, out);
	}

	/** Every network a terminal at this position reaches, from all recipe providers (patterns, other mods). */
	public static Set<UUID> networksFor(Level level, BlockPos terminalPos) {
		Set<UUID> out = new LinkedHashSet<>();
		for (dev.travelboy.tomsapplicableenergies.api.SourceProvider p : dev.travelboy.tomsapplicableenergies.api.TaeApi.providers())
			out.addAll(p.networksFor(level, terminalPos));
		return out;
	}
}
