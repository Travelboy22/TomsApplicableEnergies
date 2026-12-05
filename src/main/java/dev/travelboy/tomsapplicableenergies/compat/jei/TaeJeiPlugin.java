package dev.travelboy.tomsapplicableenergies.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;
import dev.travelboy.tomsapplicableenergies.client.GhostTargets;
import dev.travelboy.tomsapplicableenergies.client.LargeGridScreen;
import dev.travelboy.tomsapplicableenergies.client.PatternProviderScreen;
import dev.travelboy.tomsapplicableenergies.client.RecipePatterns;
import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderMenu;
import dev.travelboy.tomsapplicableenergies.provider.ProviderContent;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IUniversalRecipeTransferHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI: drag any item onto a pattern cell, and the transfer button on any recipe puts it into the selected pattern
 * (crafting recipes as a Crafting pattern, Create Mechanical Crafting as a Mechanical one, the rest as Processing).
 */
@JeiPlugin
public class TaeJeiPlugin implements IModPlugin {
	@Override
	public ResourceLocation getPluginUid() {
		return ResourceLocation.fromNamespaceAndPath(TomsApplicableEnergies.MOD_ID, "jei");
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration r) {
		r.addGhostIngredientHandler(PatternProviderScreen.class, new Ghosts<>());
		r.addGhostIngredientHandler(LargeGridScreen.class, new Ghosts<>());
		r.addGuiContainerHandler(LargeGridScreen.class, new IGuiContainerHandler<LargeGridScreen>() {
			@Override
			public List<Rect2i> getGuiExtraAreas(LargeGridScreen screen) {
				return List.of(screen.extraArea());
			}
		});
	}

	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration r) {
		r.addUniversalRecipeTransferHandler(new Transfer(r.getTransferHelper()));
	}

	private static final class Ghosts<T extends Screen & GhostTargets> implements IGhostIngredientHandler<T> {
		@Override
		public <I> List<Target<I>> getTargetsTyped(T gui, ITypedIngredient<I> ingredient, boolean doStart) {
			Optional<ItemStack> stack = ingredient.getItemStack();
			List<Target<I>> out = new ArrayList<>();
			if (stack.isEmpty() || stack.get().isEmpty())
				return out;
			ItemStack item = stack.get();
			for (GhostTargets.Target t : gui.ghostTargets())
				out.add(new Target<I>() {
					@Override
					public Rect2i getArea() {
						return t.area();
					}

					@Override
					public void accept(I ignored) {
						t.accept().accept(item);
					}
				});
			return out;
		}

		@Override
		public void onComplete() {}
	}

	private record Transfer(IRecipeTransferHandlerHelper helper) implements IUniversalRecipeTransferHandler<PatternProviderMenu> {
		@Override
		public Class<? extends PatternProviderMenu> getContainerClass() {
			return PatternProviderMenu.class;
		}

		@Override
		public Optional<MenuType<PatternProviderMenu>> getMenuType() {
			return Optional.of(ProviderContent.PROVIDER_MENU.get());
		}

		@Override
		public IRecipeTransferError transferRecipe(PatternProviderMenu menu, Object recipe, IRecipeSlotsView slots, Player player,
			boolean maxTransfer, boolean doTransfer) {
			if (RecipePatterns.openScreen() == null)
				return helper.createUserErrorWithTooltip(Component.translatable("tomsapplicableenergies.provider.transfer.no_provider"));
			Pattern p = RecipePatterns.from(recipe instanceof RecipeHolder<?> h ? h : null, items(slots, RecipeIngredientRole.INPUT),
				items(slots, RecipeIngredientRole.OUTPUT), Minecraft.getInstance().level.registryAccess());
			if (p == null)
				return helper.createUserErrorWithTooltip(Component.translatable("tomsapplicableenergies.provider.transfer.too_big"));
			if (doTransfer)
				RecipePatterns.apply(p);
			return null;
		}

		private static List<ItemStack> items(IRecipeSlotsView slots, RecipeIngredientRole role) {
			List<ItemStack> out = new ArrayList<>();
			for (IRecipeSlotView v : slots.getSlotViews(role))
				v.getDisplayedItemStack().ifPresent(s -> out.add(s.copy()));
			return out;
		}
	}
}
