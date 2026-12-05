package dev.travelboy.tomsapplicableenergies.compat;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fills a machine the way a Create packager unpacks a package: Create's handlers know how to fill basins and 3x3
 * mechanical crafters (and add-ons register their own). Only loaded when Create is installed.
 */
public final class CreateUnpacking {
	private CreateUnpacking() {}

	/**
	 * @param grid the 3x3 crafting layout (9 cells, empty for a gap) for a crafting pattern, or null for processing
	 */
	public static boolean unpack(Level level, BlockPos target, BlockState state, Direction side, List<ItemStack> items,
		@Nullable List<ItemStack> grid, boolean simulate) {
		UnpackingHandler handler = UnpackingHandler.REGISTRY.get(state);
		if (handler == null)
			handler = UnpackingHandler.DEFAULT;
		PackageOrderWithCrafts context = null;
		if (grid != null) {
			List<BigItemStack> cells = new ArrayList<>();
			for (ItemStack cell : grid)
				cells.add(new BigItemStack(cell.isEmpty() ? ItemStack.EMPTY : cell.copyWithCount(1)));
			context = PackageOrderWithCrafts.singleRecipe(cells);
		}
		return handler.unpack(level, target, state, side, items, context, simulate);
	}
}
