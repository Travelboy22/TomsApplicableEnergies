package dev.travelboy.tomsapplicableenergies.compat;

import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Field;

import javax.annotation.Nullable;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.kinetics.crafter.ConnectedInputHandler.ConnectedInput;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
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

	/**
	 * Fills a grid of Mechanical Crafters of any size (up to 9x9) from a Mechanical pattern: its 81 cells are 9 rows
	 * of 9, read from the top-left corner. The crafters must be joined into one rectangular grid at least as large as
	 * the pattern. Returns false when the target is not such a grid or the pattern does not fit.
	 */
	public static boolean unpackLarge(Level level, BlockPos target, BlockState state, Direction side, List<ItemStack> items,
		ItemStack[] cells, boolean simulate) {
		if (!(level.getBlockEntity(target) instanceof MechanicalCrafterBlockEntity crafter))
			return false;
		List<BlockPos> group = groupOf(level, target, crafter);
		if (group.isEmpty())
			return false;
		Direction facing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
		Direction.Axis across = facing.getClockWise().getAxis();
		int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE, minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE;
		for (BlockPos p : group) {
			minY = Math.min(minY, p.getY());
			maxY = Math.max(maxY, p.getY());
			int c = across.choose(p.getX(), p.getY(), p.getZ());
			minC = Math.min(minC, c);
			maxC = Math.max(maxC, c);
		}
		int rows = maxY - minY + 1, cols = maxC - minC + 1;
		if (rows * cols != group.size())
			return false; // not a full rectangle: Create's slot order would not line up
		int usedRows = 0, usedCols = 0;
		for (int i = 0; i < cells.length; i++)
			if (!cells[i].isEmpty()) {
				usedRows = Math.max(usedRows, i / 9 + 1);
				usedCols = Math.max(usedCols, i % 9 + 1);
			}
		if (usedRows > rows || usedCols > cols)
			return false;
		// Create lists a grid's crafters top row first, then across the row as seen from the front
		List<BigItemStack> grid = new ArrayList<>();
		for (int i = 0; i < rows * cols; i++)
			grid.add(new BigItemStack(ItemStack.EMPTY));
		for (int r = 0; r < Math.min(9, rows); r++)
			for (int c = 0; c < Math.min(9, cols); c++) {
				ItemStack cell = cells[r * 9 + c];
				if (!cell.isEmpty())
					grid.set(r * cols + c, new BigItemStack(cell.copyWithCount(1)));
			}
		UnpackingHandler handler = UnpackingHandler.REGISTRY.get(state);
		if (handler == null)
			return false;
		return handler.unpack(level, target, state, side, items, PackageOrderWithCrafts.singleRecipe(grid), simulate);
	}

	/**
	 * The shape of the Mechanical Crafter grid at {@code target}: {rows, columns, 1 if it is a full rectangle else 0},
	 * or null when the block is not a mechanical crafter.
	 */
	@Nullable
	public static int[] layout(Level level, BlockPos target) {
		if (!(level.getBlockEntity(target) instanceof MechanicalCrafterBlockEntity crafter))
			return null;
		BlockState state = level.getBlockState(target);
		List<BlockPos> group = groupOf(level, target, crafter);
		if (group.isEmpty())
			group = List.of(target);
		Direction.Axis across = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING).getClockWise().getAxis();
		int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE, minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE;
		for (BlockPos p : group) {
			minY = Math.min(minY, p.getY());
			maxY = Math.max(maxY, p.getY());
			int c = across.choose(p.getX(), p.getY(), p.getZ());
			minC = Math.min(minC, c);
			maxC = Math.max(maxC, c);
		}
		int rows = maxY - minY + 1, cols = maxC - minC + 1;
		return new int[] { rows, cols, rows * cols == group.size() ? 1 : 0 };
	}

	/** Every crafter joined (by wrench) to this one, as positions. */
	private static List<BlockPos> groupOf(Level level, BlockPos pos, MechanicalCrafterBlockEntity crafter) {
		List<BlockPos> out = new ArrayList<>();
		try {
			ConnectedInput input = crafter.getInput();
			BlockPos controller = pos;
			if (!(boolean) IS_CONTROLLER.get(input)) {
				@SuppressWarnings("unchecked")
				List<BlockPos> data = (List<BlockPos>) DATA.get(input);
				controller = pos.offset(data.get(0));
				if (!(level.getBlockEntity(controller) instanceof MechanicalCrafterBlockEntity c))
					return out;
				input = c.getInput();
			}
			@SuppressWarnings("unchecked")
			List<BlockPos> offsets = (List<BlockPos>) DATA.get(input);
			for (BlockPos o : offsets)
				out.add(controller.offset(o));
		} catch (ReflectiveOperationException | ClassCastException e) {
			out.clear();
		}
		return out;
	}

	private static final Field IS_CONTROLLER = field("isController");
	private static final Field DATA = field("data");

	private static Field field(String name) {
		try {
			Field f = ConnectedInput.class.getDeclaredField(name);
			f.setAccessible(true);
			return f;
		} catch (NoSuchFieldException e) {
			throw new IllegalStateException("Create's ConnectedInput changed: no field " + name, e);
		}
	}
}
