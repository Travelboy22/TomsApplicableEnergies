package dev.travelboy.tomsapplicableenergies.toms;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tom.storagemod.Config;
import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.block.AbstractStorageTerminalBlock.TerminalPos;
import com.tom.storagemod.block.IInventoryCable;
import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;
import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

import dev.travelboy.tomsapplicableenergies.mixin.TaeCableConnectorAccessor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Finds the Tom's storage (its Inventory Connector) and the recipe networks a terminal or Pattern Provider reaches.
 * On 1.20.1 a terminal shows the storage of the Inventory Connector or Inventory Cable Connector it faces; a Pattern
 * Provider follows the Inventory Cables to the connector, the same way an Inventory Cable Connector does.
 */
public final class TerminalLinks {
	private TerminalLinks() {}

	/** The storage connectors a terminal or provider at this position uses. */
	public static Set<InventoryConnectorBlockEntity> connectorsFor(Level level, BlockPos pos) {
		Set<InventoryConnectorBlockEntity> out = Collections.newSetFromMap(new IdentityHashMap<>());
		BlockState st = level.getBlockState(pos);
		InventoryConnectorBlockEntity c = st.getBlock() instanceof AbstractStorageTerminalBlock ? terminalConnector(level, pos, st)
			: cableConnector(level, pos, st);
		if (c != null && !c.isRemoved())
			out.add(c);
		return out;
	}

	/** The Inventory Connector whose storage the terminal at this position shows, or null. */
	@Nullable
	private static InventoryConnectorBlockEntity terminalConnector(Level level, BlockPos terminalPos, BlockState st) {
		Direction d = st.getValue(AbstractStorageTerminalBlock.FACING);
		TerminalPos p = st.getValue(AbstractStorageTerminalBlock.TERMINAL_POS);
		if (p == TerminalPos.UP)
			d = Direction.UP;
		if (p == TerminalPos.DOWN)
			d = Direction.DOWN;
		BlockPos front = terminalPos.relative(d);
		if (!level.isLoaded(front))
			return null;
		BlockEntity be = level.getBlockEntity(front);
		if (be instanceof InventoryConnectorBlockEntity ic)
			return ic;
		if (be instanceof AbstractInventoryCableConnectorBlockEntity cc)
			return ((TaeCableConnectorAccessor) cc).tae$getMaster();
		return null;
	}

	/**
	 * The Inventory Connector reached over the Inventory Cables from a cable block (a Pattern Provider), found like Tom's
	 * Inventory Cable Connector finds it: the first connector block on the cables.
	 */
	@Nullable
	private static InventoryConnectorBlockEntity cableConnector(Level level, BlockPos start, BlockState st) {
		if (!(st.getBlock() instanceof IInventoryCable cable))
			return null;
		Deque<BlockPos> todo = new ArrayDeque<>(cable.next(level, st, start));
		Set<BlockPos> seen = new HashSet<>();
		seen.add(start);
		int max = Config.get().invConnectorMax;
		while (!todo.isEmpty()) {
			BlockPos p = todo.pop();
			if (!seen.add(p))
				continue;
			if (seen.size() > max)
				break;
			if (!level.isLoaded(p))
				continue;
			BlockState s = level.getBlockState(p);
			if (s.getBlock() == Content.connector.get()) {
				if (level.getBlockEntity(p) instanceof InventoryConnectorBlockEntity ic)
					return ic;
				continue;
			}
			if (s.getBlock() instanceof IInventoryCable next)
				todo.addAll(next.next(level, s, p));
		}
		return null;
	}

	/** Every network a terminal at this position reaches, from all recipe providers (patterns, other mods). */
	public static Set<UUID> networksFor(Level level, BlockPos terminalPos) {
		Set<UUID> out = new LinkedHashSet<>();
		for (dev.travelboy.tomsapplicableenergies.api.SourceProvider p : dev.travelboy.tomsapplicableenergies.api.TaeApi.providers())
			out.addAll(p.networksFor(level, terminalPos));
		return out;
	}
}
