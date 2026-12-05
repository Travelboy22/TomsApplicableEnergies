package dev.travelboy.tomsapplicableenergies.client;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import dev.travelboy.tomsapplicableenergies.api.ItemKey;
import dev.travelboy.tomsapplicableenergies.net.Payloads;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** What the server told this client about the open terminal. */
public final class ClientState {
	private static int craftablesContainer = -1;
	private static List<ItemStack> craftables = List.of();
	private static Map<ItemStack, Boolean> craftableSet = ItemKey.newMap();
	/** Bumped whenever the craftable list changes, so the terminal re-filters its grid. */
	public static int version;
	@Nullable
	public static Payloads.PlanView plan;
	public static List<Payloads.OrderView> orders = List.of();

	private ClientState() {}

	static void setCraftables(int containerId, List<ItemStack> items) {
		craftablesContainer = containerId;
		craftables = List.copyOf(items);
		Map<ItemStack, Boolean> set = ItemKey.newMap();
		for (ItemStack s : items)
			set.put(s, true);
		craftableSet = set;
		version++;
	}

	private static boolean valid() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && mc.player.containerMenu != null && mc.player.containerMenu.containerId == craftablesContainer;
	}

	public static List<ItemStack> craftables() {
		return valid() ? craftables : List.of();
	}

	public static boolean isCraftable(ItemStack stack) {
		return stack != null && !stack.isEmpty() && valid() && craftableSet.containsKey(stack);
	}
}
