package dev.travelboy.tomsapplicableenergies.api;

import java.util.Map;

import net.minecraft.world.item.ItemStack;

/** How many of each item a network has, ignoring stack sizes. */
public final class Stock {
	private final Map<ItemStack, Integer> counts = ItemKey.newMap();

	public void add(ItemStack item, int amount) {
		if (item.isEmpty() || amount == 0)
			return;
		counts.merge(item.copyWithCount(1), amount, Integer::sum);
	}

	public void add(ItemStack stack) {
		add(stack, stack.getCount());
	}

	public int count(ItemStack item) {
		return Math.max(0, counts.getOrDefault(item, 0));
	}

	public Stock copy() {
		Stock s = new Stock();
		s.counts.putAll(counts);
		return s;
	}
}
