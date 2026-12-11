package dev.travelboy.tomsapplicableenergies.mixin.client;

import java.util.List;
import java.util.Locale;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.tom.storagemod.gui.AbstractStorageTerminalScreen;
import com.tom.storagemod.gui.StorageTerminalMenu;
import com.tom.storagemod.gui.StorageTerminalMenu.SlotStorage;
import com.tom.storagemod.util.StoredItemStack;

import dev.travelboy.tomsapplicableenergies.client.ClientState;
import dev.travelboy.tomsapplicableenergies.client.OrderScreen;
import dev.travelboy.tomsapplicableenergies.client.TerminalOverlay;
import dev.travelboy.tomsapplicableenergies.client.TerminalScreenAccess;
import dev.travelboy.tomsapplicableenergies.api.ItemKey;
import dev.travelboy.tomsapplicableenergies.mixin.StorageTerminalMenuAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Adds craftable items to Tom's terminal grid and opens the order popup when one is clicked. */
@Mixin(value = AbstractStorageTerminalScreen.class, remap = false)
public abstract class AbstractStorageTerminalScreenMixin implements TerminalScreenAccess {
	@Shadow
	protected int slotIDUnderMouse;
	@Shadow
	protected com.tom.storagemod.platform.PlatformEditBox searchField;
	@Shadow
	private boolean refreshItemList;

	@Unique
	private int tae$seenVersion = -1;

	@Unique
	private StorageTerminalMenu tae$menu() {
		return (StorageTerminalMenu) ((AbstractContainerScreen<?>) (Object) this).getMenu();
	}

	@Inject(method = "updateSearch", at = @At("HEAD"))
	private void tae$refreshOnCraftables(CallbackInfo ci) {
		if (tae$seenVersion != ClientState.version) {
			tae$seenVersion = ClientState.version;
			refreshItemList = true;
		}
	}

	@Inject(method = "updateSearch", at = @At(value = "INVOKE", target = "Ljava/util/Collections;sort(Ljava/util/List;Ljava/util/Comparator;)V"))
	private void tae$addCraftables(CallbackInfo ci) {
		List<ItemStack> craftables = ClientState.craftables();
		if (craftables.isEmpty() || !dev.travelboy.tomsapplicableenergies.ClientConfig.SHOW_CRAFTABLES.get())
			return;
		List<StoredItemStack> sorted = tae$menu().itemListClientSorted;
		var present = ItemKey.<Boolean>newMap();
		for (StoredItemStack s : tae$menu().itemListClient)
			if (s != null && s.getStack() != null)
				present.put(s.getStack(), true);
		String search = searchField == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);
		for (ItemStack c : craftables) {
			if (present.containsKey(c) || !tae$matches(c, search))
				continue;
			sorted.add(new StoredItemStack(c.copyWithCount(1), 0));
		}
	}

	/** Simple search for craftable entries: every word must be in the name; "@mod" matches the namespace. */
	@Unique
	private static boolean tae$matches(ItemStack stack, String search) {
		if (search.isEmpty())
			return true;
		String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
		String ns = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
		for (String alt : search.split("\\|")) {
			boolean all = true;
			for (String word : alt.trim().split(" ")) {
				if (word.isEmpty())
					continue;
				if (word.startsWith("@") ? !ns.contains(word.substring(1)) : word.startsWith("#") || word.startsWith("$") ? false : !name.contains(word)) {
					all = false;
					break;
				}
			}
			if (all)
				return true;
		}
		return false;
	}

	@WrapWithCondition(method = "drawSlot", at = @At(value = "INVOKE",
		target = "Lcom/tom/storagemod/gui/AbstractStorageTerminalScreen;drawStackSize(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;JII)V"))
	private boolean tae$hideZeroForCraftables(AbstractStorageTerminalScreen<?> self, GuiGraphics g, Font font, long size, int x, int y, GuiGraphics g2, SlotStorage slot) {
		return !(size == 0 && slot.stack != null && ClientState.isCraftable(slot.stack.getStack()));
	}

	/**
	 * The terminal's tooltip uses the stored stack with its stored count; a craftable entry has none stored, and on
	 * 1.20.1 a stack of 0 is empty, so the tooltip read "Air". Show the item itself instead.
	 */
	@WrapOperation(method = "render", remap = true, at = @At(value = "INVOKE", remap = false,
		target = "Lcom/tom/storagemod/util/StoredItemStack;getActualStack()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack tae$craftableTooltipStack(StoredItemStack stored, Operation<ItemStack> original) {
		ItemStack actual = original.call(stored);
		if (actual.isEmpty() && stored.getQuantity() == 0 && ClientState.isCraftable(stored.getStack()))
			return stored.getStack().copyWithCount(1);
		return actual;
	}

	@Inject(method = "drawSlot", at = @At("RETURN"))
	private void tae$drawBadge(GuiGraphics g, SlotStorage slot, int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
		if (slot.stack != null && ClientState.isCraftable(slot.stack.getStack()))
			TerminalOverlay.drawBadge(g, slot.xDisplayPosition, slot.yDisplayPosition, slot.stack.getQuantity() == 0);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, remap = true)
	private void tae$orderOnClick(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
		// left-click orders an item you have none of; middle-click orders more of anything craftable
		if (button != 0 && button != 2)
			return;
		StorageTerminalMenu menu = tae$menu();
		if (!menu.getCarried().isEmpty())
			return;
		// find the slot from the click position (slotIDUnderMouse is only updated while rendering)
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		SlotStorage slot = null;
		for (SlotStorage s : ((StorageTerminalMenuAccessor) menu).tae$getStorageSlots()) {
			int x = screen.getGuiLeft() + s.xDisplayPosition, y = screen.getGuiTop() + s.yDisplayPosition;
			if (mouseX >= x - 1 && mouseY >= y - 1 && mouseX < x + 17 && mouseY < y + 17) {
				slot = s;
				break;
			}
		}
		if (slot == null || slot.stack == null || !ClientState.isCraftable(slot.stack.getStack()))
			return;
		if (button == 0 && slot.stack.getQuantity() > 0)
			return;
		Minecraft.getInstance().setScreen(new OrderScreen((Screen) (Object) this, slot.stack.getStack().copyWithCount(1)));
		cir.setReturnValue(true);
	}

	/** Hovered terminal stack, for the tooltip hint. */
	@Override
	public ItemStack tae$hoveredStack() {
		if (slotIDUnderMouse < 0 || slotIDUnderMouse >= ((StorageTerminalMenuAccessor) tae$menu()).tae$getStorageSlots().size())
			return ItemStack.EMPTY;
		SlotStorage slot = tae$menu().getSlotByID(slotIDUnderMouse);
		return slot.stack == null ? ItemStack.EMPTY : slot.stack.getStack();
	}
}
