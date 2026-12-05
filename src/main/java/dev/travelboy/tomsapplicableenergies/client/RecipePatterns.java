package dev.travelboy.tomsapplicableenergies.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternFill;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Turns a recipe shown in JEI or EMI into a pattern: a crafting recipe that fits 3x3 becomes a Crafting pattern
 * laid out the same way, a Create Mechanical Crafting recipe (or any larger shaped one) a Mechanical pattern, and
 * anything else a Processing pattern with the recipe's inputs and outputs and their amounts.
 */
public final class RecipePatterns {
	private RecipePatterns() {}

	private static final ResourceLocation MECHANICAL_CRAFTING = ResourceLocation.fromNamespaceAndPath("create", "mechanical_crafting");

	/**
	 * @param inputs the recipe's inputs as the viewer shows them (one item each, with its amount), used for Processing
	 * @param outputs the recipe's outputs as the viewer shows them, used for Processing
	 * @return the pattern, or null when the recipe does not fit one
	 */
	@Nullable
	public static Pattern from(@Nullable RecipeHolder<?> holder, List<ItemStack> inputs, List<ItemStack> outputs, RegistryAccess reg) {
		Recipe<?> recipe = holder == null ? null : holder.value();
		boolean mechanical = recipe != null && MECHANICAL_CRAFTING.equals(BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()));
		if (recipe instanceof ShapedRecipe shaped && (mechanical || recipe.getType() == RecipeType.CRAFTING)) {
			int w = shaped.getWidth(), h = shaped.getHeight();
			boolean large = mechanical || w > 3 || h > 3;
			if (w > Pattern.LARGE_SIDE || h > Pattern.LARGE_SIDE || (large && !PatternProviderBlockEntity.CREATE))
				return null;
			Pattern p = new Pattern();
			p.mode = large ? Pattern.Mode.MECHANICAL : Pattern.Mode.CRAFTING;
			int cols = Pattern.columns(p.mode);
			List<Ingredient> ingredients = shaped.getIngredients();
			for (int y = 0; y < h; y++)
				for (int x = 0; x < w; x++)
					set(p, y * cols + x, first(ingredients.get(y * w + x)));
			if (large) {
				ItemStack result = shaped.getResultItem(reg);
				if (result.isEmpty())
					return null;
				p.outputs[0] = result.copyWithCount(1);
				p.outputAmounts[0] = result.getCount();
			}
			return p;
		}
		if (recipe instanceof CraftingRecipe crafting && recipe.getType() == RecipeType.CRAFTING) {
			List<Ingredient> ingredients = crafting.getIngredients();
			if (ingredients.isEmpty() || ingredients.size() > Pattern.SMALL)
				return null;
			Pattern p = new Pattern();
			p.mode = Pattern.Mode.CRAFTING;
			for (int i = 0; i < ingredients.size(); i++)
				set(p, i, first(ingredients.get(i)));
			return p;
		}
		// anything else: a processing pattern with the recipe's items and amounts
		List<ItemStack> in = merge(inputs), out = merge(outputs);
		if (in.isEmpty() || out.isEmpty() || in.size() > Pattern.SMALL)
			return null;
		Pattern p = new Pattern();
		p.mode = Pattern.Mode.PROCESSING;
		for (int i = 0; i < in.size(); i++) {
			p.inputs[i] = in.get(i).copyWithCount(1);
			p.inputAmounts[i] = Math.min(Pattern.MAX_AMOUNT, in.get(i).getCount());
		}
		for (int i = 0; i < Math.min(Pattern.OUTPUTS, out.size()); i++) {
			p.outputs[i] = out.get(i).copyWithCount(1);
			p.outputAmounts[i] = Math.min(Pattern.MAX_AMOUNT, out.get(i).getCount());
		}
		return p;
	}

	private static void set(Pattern p, int cell, ItemStack item) {
		if (item.isEmpty())
			return;
		p.inputs[cell] = item.copyWithCount(1);
		p.inputAmounts[cell] = 1;
	}

	private static ItemStack first(Ingredient ingredient) {
		ItemStack[] items = ingredient.getItems();
		return items.length == 0 ? ItemStack.EMPTY : items[0];
	}

	/** Same items added together, in first-seen order. */
	private static List<ItemStack> merge(List<ItemStack> stacks) {
		List<ItemStack> out = new ArrayList<>();
		for (ItemStack s : stacks) {
			if (s.isEmpty())
				continue;
			ItemStack found = null;
			for (ItemStack o : out)
				if (ItemStack.isSameItemSameComponents(o, s))
					found = o;
			if (found != null)
				found.grow(s.getCount());
			else
				out.add(s.copy());
		}
		return out;
	}

	/** The open Pattern Provider screen (also while its Mechanical editor is open on top), or null. */
	@Nullable
	public static PatternProviderScreen openScreen() {
		Minecraft mc = Minecraft.getInstance();
		PatternProviderScreen s = PatternProviderScreen.last();
		return s != null && mc.player != null && mc.player.containerMenu == s.getMenu() ? s : null;
	}

	/** Puts the pattern into the selected pattern of the open provider. */
	public static boolean apply(Pattern p) {
		PatternProviderScreen s = openScreen();
		Minecraft mc = Minecraft.getInstance();
		if (s == null || mc.level == null)
			return false;
		PacketDistributor.sendToServer(new PatternFill(s.getMenu().pos, s.selected, p.save(mc.level.registryAccess())));
		return true;
	}
}
