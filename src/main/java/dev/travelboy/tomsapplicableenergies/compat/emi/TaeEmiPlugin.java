package dev.travelboy.tomsapplicableenergies.compat.emi;

import java.util.ArrayList;
import java.util.List;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;

import dev.travelboy.tomsapplicableenergies.client.GhostTargets;
import dev.travelboy.tomsapplicableenergies.client.LargeGridScreen;
import dev.travelboy.tomsapplicableenergies.client.PatternProviderScreen;
import dev.travelboy.tomsapplicableenergies.client.RecipePatterns;
import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderMenu;
import dev.travelboy.tomsapplicableenergies.provider.ProviderContent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;

/**
 * EMI: drag any item onto a pattern cell, and the fill button on any recipe puts it into the selected pattern
 * (crafting recipes as a Crafting pattern, Create Mechanical Crafting as a Mechanical one, the rest as Processing).
 */
@EmiEntrypoint
public class TaeEmiPlugin implements EmiPlugin {
	@Override
	public void register(EmiRegistry r) {
		r.addDragDropHandler(PatternProviderScreen.class, new Drops<>());
		r.addDragDropHandler(LargeGridScreen.class, new Drops<>());
		r.addExclusionArea(LargeGridScreen.class, (screen, out) -> {
			Rect2i a = screen.extraArea();
			out.accept(new Bounds(a.getX(), a.getY(), a.getWidth(), a.getHeight()));
		});
		r.addRecipeHandler(ProviderContent.PROVIDER_MENU.get(), new Handler());
	}

	private static ItemStack item(EmiIngredient ingredient) {
		List<EmiStack> stacks = ingredient.getEmiStacks();
		if (stacks.isEmpty())
			return ItemStack.EMPTY;
		ItemStack s = stacks.get(0).getItemStack();
		return s.isEmpty() ? s : s.copyWithCount((int) Math.max(1, Math.min(Integer.MAX_VALUE, ingredient.getAmount())));
	}

	private static final class Drops<T extends Screen & GhostTargets> implements EmiDragDropHandler<T> {
		@Override
		public boolean dropStack(T screen, EmiIngredient stack, int x, int y) {
			ItemStack item = item(stack);
			GhostTargets.Target t = GhostTargets.at(screen, x, y);
			if (item.isEmpty() || t == null)
				return false;
			t.accept().accept(item);
			return true;
		}
	}

	private static final class Handler implements EmiRecipeHandler<PatternProviderMenu> {
		@Override
		public EmiPlayerInventory getInventory(AbstractContainerScreen<PatternProviderMenu> screen) {
			return new EmiPlayerInventory(List.of());
		}

		@Override
		public boolean supportsRecipe(EmiRecipe recipe) {
			return true;
		}

		@Override
		public boolean alwaysDisplaySupport(EmiRecipe recipe) {
			return true;
		}

		@Override
		public boolean canCraft(EmiRecipe recipe, EmiCraftContext<PatternProviderMenu> context) {
			return pattern(recipe) != null;
		}

		@Override
		public boolean craft(EmiRecipe recipe, EmiCraftContext<PatternProviderMenu> context) {
			Pattern p = pattern(recipe);
			if (p == null || !RecipePatterns.apply(p))
				return false;
			Minecraft.getInstance().setScreen(context.getScreen());
			return true;
		}

		private static Pattern pattern(EmiRecipe recipe) {
			if (RecipePatterns.openScreen() == null || Minecraft.getInstance().level == null)
				return null;
			List<ItemStack> in = new ArrayList<>(), out = new ArrayList<>();
			for (EmiIngredient i : recipe.getInputs())
				in.add(item(i));
			for (EmiStack o : recipe.getOutputs())
				out.add(item(o));
			return RecipePatterns.from(recipe.getBackingRecipe(), in, out, Minecraft.getInstance().level.registryAccess());
		}
	}
}
