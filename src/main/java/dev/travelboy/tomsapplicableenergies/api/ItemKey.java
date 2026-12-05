package dev.travelboy.tomsapplicableenergies.api;

import java.util.Map;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenCustomHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;

/** Item identity (item + components), ignoring count. */
public final class ItemKey {
	private ItemKey() {}

	public static String of(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()) + stack.getComponentsPatch().toString();
	}

	public static <V> Map<ItemStack, V> newMap() {
		return new Object2ObjectLinkedOpenCustomHashMap<>(ItemStackLinkedSet.TYPE_AND_TAG);
	}
}
