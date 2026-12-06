package dev.travelboy.tomsapplicableenergies.client;

import com.tom.storagemod.screen.AbstractStorageTerminalScreen;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client-only events: the Orders button beside Tom's terminals, and the "Craft" tooltip line on craftable items.
 */
@EventBusSubscriber(modid = TomsApplicableEnergies.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
	private ClientEvents() {}

	/** An "Orders" button left of Tom's own button column; shown when the terminal reaches a Create network. */
	@SubscribeEvent
	public static void onScreenInit(ScreenEvent.Init.Post event) {
		if (!(event.getScreen() instanceof AbstractStorageTerminalScreen<?> screen))
			return;
		ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("tomsapplicableenergies", "pattern_provider")));
		Button b = new OrdersButton(screen.getGuiLeft() - 38, screen.getGuiTop() + 5, icon,
			btn -> Minecraft.getInstance().setScreen(new OrdersScreen(screen)));
		b.visible = dev.travelboy.tomsapplicableenergies.ClientConfig.SHOW_ORDERS_BUTTON.get() && !ClientState.craftables().isEmpty();
		ordersButton = new java.lang.ref.WeakReference<>(b);
		b.setTooltip(Tooltip.create(Component.translatable("tomsapplicableenergies.orders.button")));
		event.addListener(b);
	}

	/**
	 * The Orders button: a plain 18x18 button with an item icon drawn on it. A named class on purpose: an anonymous
	 * subclass of Button failed to compile on a clean build ("variable o is already defined"), because javac copies
	 * the parameter names of the Minecraft constructor, which are all the same there.
	 */
	private static final class OrdersButton extends Button {
		private final ItemStack icon;

		OrdersButton(int x, int y, ItemStack icon, OnPress onPress) {
			super(x, y, 18, 18, Component.empty(), onPress, s -> Component.translatable("tomsapplicableenergies.orders.title"));
			this.icon = icon;
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
			super.renderWidget(g, mouseX, mouseY, partial);
			g.renderItem(icon, getX() + 1, getY() + 1);
		}
	}

	private static java.lang.ref.WeakReference<Button> ordersButton = new java.lang.ref.WeakReference<>(null);

	@SubscribeEvent
	public static void onScreenRender(ScreenEvent.Render.Pre event) {
		Button b = ordersButton.get();
		if (b != null && event.getScreen() instanceof AbstractStorageTerminalScreen<?>)
			b.visible = dev.travelboy.tomsapplicableenergies.ClientConfig.SHOW_ORDERS_BUTTON.get() && !ClientState.craftables().isEmpty();
	}

	@SubscribeEvent
	public static void onTooltip(ItemTooltipEvent event) {
		Screen screen = Minecraft.getInstance().screen;
		if (!(screen instanceof TerminalScreenAccess access))
			return;
		ItemStack hovered = access.tae$hoveredStack();
		if (hovered.isEmpty() || !ItemStack.isSameItemSameComponents(hovered, event.getItemStack())
			|| !ClientState.isCraftable(hovered))
			return;
		event.getToolTip().add(Component.translatable("tomsapplicableenergies.tooltip.order").withStyle(ChatFormatting.AQUA));
	}
}
