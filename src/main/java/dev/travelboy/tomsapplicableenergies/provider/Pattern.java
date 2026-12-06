package dev.travelboy.tomsapplicableenergies.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * One recipe in a Pattern Provider. Processing: up to 9 inputs and 3 outputs with amounts, pushed into the machine
 * as they are. Crafting: a 3x3 grid (one item per cell); the output comes from the crafting recipe it matches.
 * Mechanical (needs Create): a grid of up to 9x9 cells for a larger grid of Mechanical Crafters, with the output set
 * by hand.
 */
public class Pattern {
	/** Processing and Crafting use the first 9 cells; Mechanical uses all 81 (9 rows of 9). */
	public static final int INPUTS = 81;
	public static final int SMALL = 9;
	public static final int LARGE_SIDE = 9;
	public static final int OUTPUTS = 3;
	public static final int MAX_AMOUNT = 999;

	public enum Mode { PROCESSING, CRAFTING, MECHANICAL }

	public Mode mode = Mode.PROCESSING;
	/** Item (count 1) per input cell; empty for an unused cell. */
	public final ItemStack[] inputs = new ItemStack[INPUTS];
	public final int[] inputAmounts = new int[INPUTS];
	public final ItemStack[] outputs = new ItemStack[OUTPUTS];
	public final int[] outputAmounts = new int[OUTPUTS];

	public Pattern() {
		clear();
	}

	public void clear() {
		for (int i = 0; i < INPUTS; i++) {
			inputs[i] = ItemStack.EMPTY;
			inputAmounts[i] = 0;
		}
		for (int i = 0; i < OUTPUTS; i++) {
			outputs[i] = ItemStack.EMPTY;
			outputAmounts[i] = 0;
		}
	}

	public boolean isEmpty() {
		for (ItemStack s : inputs)
			if (!s.isEmpty())
				return false;
		for (ItemStack s : outputs)
			if (!s.isEmpty())
				return false;
		return true;
	}

	/** A complete recipe: at least one input and one output. */
	public boolean isComplete() {
		boolean in = false, out = false;
		for (ItemStack s : inputs)
			in |= !s.isEmpty();
		for (ItemStack s : outputs)
			out |= !s.isEmpty();
		return in && out;
	}

	/** Grid width of a mode: 9 columns for Mechanical, 3 for the others. */
	public static int columns(Mode mode) {
		return mode == Mode.MECHANICAL ? LARGE_SIDE : 3;
	}

	/** Input cells a mode uses. */
	public static int cells(Mode mode) {
		return mode == Mode.MECHANICAL ? INPUTS : SMALL;
	}

	/**
	 * Changes the mode and keeps what fits: inputs stay in the same row and column (a 3x3 crafting grid becomes the
	 * top-left corner of a Mechanical grid and back), amounts only in Processing, and the set outputs where the new
	 * mode has room for them (Crafting works its output out from the grid).
	 */
	public void switchMode(Mode to) {
		if (to == mode)
			return;
		Mode from = mode;
		ItemStack[] oldIn = inputs.clone();
		int[] oldAmounts = inputAmounts.clone();
		ItemStack[] oldOut = outputs.clone();
		int[] oldOutAmounts = outputAmounts.clone();
		clear();
		mode = to;
		int fromCols = columns(from), toCols = columns(to), toRows = cells(to) / toCols;
		for (int i = 0; i < cells(from); i++) {
			if (oldIn[i].isEmpty())
				continue;
			int r = i / fromCols, c = i % fromCols;
			if (r >= toRows || c >= toCols)
				continue;
			inputs[r * toCols + c] = oldIn[i];
			inputAmounts[r * toCols + c] = to == Mode.PROCESSING ? Math.max(1, oldAmounts[i]) : 1;
		}
		if (to == Mode.CRAFTING)
			return;
		int keep = to == Mode.PROCESSING && from == Mode.PROCESSING ? OUTPUTS : 1;
		for (int i = 0, n = 0; i < OUTPUTS && n < keep; i++) {
			if (oldOut[i].isEmpty())
				continue;
			outputs[n] = oldOut[i];
			outputAmounts[n] = Math.max(1, oldOutAmounts[i]);
			n++;
		}
	}

	/** Rows and columns the Mechanical grid uses (from the top-left corner to the last filled cell). */
	public int[] largeSize() {
		int rows = 0, cols = 0;
		for (int i = 0; i < INPUTS; i++)
			if (!inputs[i].isEmpty()) {
				rows = Math.max(rows, i / LARGE_SIDE + 1);
				cols = Math.max(cols, i % LARGE_SIDE + 1);
			}
		return new int[] { rows, cols };
	}

	/** Whether this is the default, untouched pattern (nothing to save). */
	public boolean isDefault() {
		return isEmpty() && mode == Mode.PROCESSING;
	}

	/** The main output (first non-empty) with its amount as count, or empty. */
	public ItemStack mainOutput() {
		for (int i = 0; i < OUTPUTS; i++)
			if (!outputs[i].isEmpty())
				return outputs[i].copyWithCount(Math.max(1, outputAmounts[i]));
		return ItemStack.EMPTY;
	}

	/** Inputs merged per item, with the total amount as count (counts may exceed a stack). */
	public List<ItemStack> mergedInputs() {
		List<ItemStack> out = new ArrayList<>();
		for (int i = 0; i < INPUTS; i++) {
			if (inputs[i].isEmpty())
				continue;
			int amount = mode == Mode.PROCESSING ? Math.max(1, inputAmounts[i]) : 1;
			boolean merged = false;
			for (ItemStack s : out) {
				if (ItemStack.isSameItemSameTags(s, inputs[i])) {
					s.setCount(s.getCount() + amount);
					merged = true;
					break;
				}
			}
			if (!merged)
				out.add(inputs[i].copyWithCount(amount));
		}
		return out;
	}

	/** All outputs with their amounts as count. */
	public List<ItemStack> outputStacks() {
		List<ItemStack> out = new ArrayList<>();
		for (int i = 0; i < OUTPUTS; i++)
			if (!outputs[i].isEmpty())
				out.add(outputs[i].copyWithCount(Math.max(1, outputAmounts[i])));
		return out;
	}

	public boolean makes(ItemStack stack) {
		for (ItemStack o : outputs)
			if (!o.isEmpty() && ItemStack.isSameItemSameTags(o, stack))
				return true;
		return false;
	}

	public boolean uses(ItemStack stack) {
		for (ItemStack i : inputs)
			if (!i.isEmpty() && ItemStack.isSameItemSameTags(i, stack))
				return true;
		return false;
	}

	/** The 3x3 grid as a crafting input (crafting mode). Read-only: nothing may be put into it. */
	public CraftingContainer craftingInput() {
		NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
		for (int i = 0; i < SMALL; i++)
			grid.set(i, inputs[i].copyWithCount(1));
		return new TransientCraftingContainer(NO_MENU, 3, 3, grid);
	}

	/** Crafting containers need a menu to tell about changes; the grids here are never changed. */
	private static final AbstractContainerMenu NO_MENU = new NoMenu();

	/** A named class rather than an anonymous one: an anonymous subclass of this Minecraft class failed on a clean build. */
	private static final class NoMenu extends AbstractContainerMenu {
		NoMenu() {
			super(null, -1);
		}

		@Override
		public ItemStack quickMoveStack(Player player, int index) {
			return ItemStack.EMPTY;
		}

		@Override
		public boolean stillValid(Player player) {
			return false;
		}
	}

	public Optional<CraftingRecipe> findCraftingRecipe(Level level) {
		return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craftingInput(), level);
	}

	/** In crafting mode, sets the output from the recipe the grid matches (or clears it). */
	public void updateCraftingOutput(Level level) {
		if (mode != Mode.CRAFTING)
			return;
		for (int i = 0; i < OUTPUTS; i++) {
			outputs[i] = ItemStack.EMPTY;
			outputAmounts[i] = 0;
		}
		findCraftingRecipe(level).ifPresent(r -> {
			ItemStack result = r.assemble(craftingInput(), level.registryAccess());
			if (!result.isEmpty()) {
				outputs[0] = result.copyWithCount(1);
				outputAmounts[0] = result.getCount();
			}
		});
	}

	public CompoundTag save() {
		CompoundTag t = new CompoundTag();
		t.putString("Mode", mode.name());
		t.put("In", saveList(inputs, inputAmounts));
		t.put("Out", saveList(outputs, outputAmounts));
		return t;
	}

	public void load(CompoundTag t) {
		clear();
		try {
			mode = Mode.valueOf(t.getString("Mode"));
		} catch (IllegalArgumentException e) {
			mode = Mode.PROCESSING;
		}
		loadList(t.getList("In", Tag.TAG_COMPOUND), inputs, inputAmounts);
		loadList(t.getList("Out", Tag.TAG_COMPOUND), outputs, outputAmounts);
	}

	private static ListTag saveList(ItemStack[] items, int[] amounts) {
		ListTag list = new ListTag();
		for (int i = 0; i < items.length; i++) {
			if (items[i].isEmpty())
				continue;
			CompoundTag e = new CompoundTag();
			e.putInt("Slot", i);
			e.putInt("Amount", amounts[i]);
			e.put("Item", items[i].copyWithCount(1).save(new CompoundTag()));
			list.add(e);
		}
		return list;
	}

	private static void loadList(ListTag list, ItemStack[] items, int[] amounts) {
		for (Tag tag : list) {
			CompoundTag e = (CompoundTag) tag;
			int slot = e.getInt("Slot");
			if (slot < 0 || slot >= items.length)
				continue;
			ItemStack s = ItemStack.of(e.getCompound("Item"));
			if (s.isEmpty())
				continue;
			items[slot] = s.copyWithCount(1);
			amounts[slot] = Math.max(1, Math.min(MAX_AMOUNT, e.getInt("Amount")));
		}
	}
}
