package dev.travelboy.tomsapplicableenergies.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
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
				if (ItemStack.isSameItemSameComponents(s, inputs[i])) {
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
			if (!o.isEmpty() && ItemStack.isSameItemSameComponents(o, stack))
				return true;
		return false;
	}

	public boolean uses(ItemStack stack) {
		for (ItemStack i : inputs)
			if (!i.isEmpty() && ItemStack.isSameItemSameComponents(i, stack))
				return true;
		return false;
	}

	/** The 3x3 grid as a crafting input (crafting mode). */
	public CraftingInput craftingInput() {
		NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
		for (int i = 0; i < SMALL; i++)
			grid.set(i, inputs[i].copyWithCount(1));
		return CraftingInput.of(3, 3, grid);
	}

	public Optional<RecipeHolder<CraftingRecipe>> findCraftingRecipe(Level level) {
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
			ItemStack result = r.value().assemble(craftingInput(), level.registryAccess());
			if (!result.isEmpty()) {
				outputs[0] = result.copyWithCount(1);
				outputAmounts[0] = result.getCount();
			}
		});
	}

	public CompoundTag save(HolderLookup.Provider reg) {
		CompoundTag t = new CompoundTag();
		t.putString("Mode", mode.name());
		t.put("In", saveList(inputs, inputAmounts, reg));
		t.put("Out", saveList(outputs, outputAmounts, reg));
		return t;
	}

	public void load(CompoundTag t, HolderLookup.Provider reg) {
		clear();
		try {
			mode = Mode.valueOf(t.getString("Mode"));
		} catch (IllegalArgumentException e) {
			mode = Mode.PROCESSING;
		}
		loadList(t.getList("In", Tag.TAG_COMPOUND), inputs, inputAmounts, reg);
		loadList(t.getList("Out", Tag.TAG_COMPOUND), outputs, outputAmounts, reg);
	}

	private static ListTag saveList(ItemStack[] items, int[] amounts, HolderLookup.Provider reg) {
		ListTag list = new ListTag();
		for (int i = 0; i < items.length; i++) {
			if (items[i].isEmpty())
				continue;
			CompoundTag e = new CompoundTag();
			e.putInt("Slot", i);
			e.putInt("Amount", amounts[i]);
			e.put("Item", items[i].copyWithCount(1).save(reg));
			list.add(e);
		}
		return list;
	}

	private static void loadList(ListTag list, ItemStack[] items, int[] amounts, HolderLookup.Provider reg) {
		for (Tag tag : list) {
			CompoundTag e = (CompoundTag) tag;
			int slot = e.getInt("Slot");
			if (slot < 0 || slot >= items.length)
				continue;
			ItemStack s = ItemStack.parseOptional(reg, e.getCompound("Item"));
			if (s.isEmpty())
				continue;
			items[slot] = s.copyWithCount(1);
			amounts[slot] = Math.max(1, Math.min(MAX_AMOUNT, e.getInt("Amount")));
		}
	}
}
