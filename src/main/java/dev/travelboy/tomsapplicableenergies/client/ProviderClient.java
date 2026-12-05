package dev.travelboy.tomsapplicableenergies.client;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;
import dev.travelboy.tomsapplicableenergies.provider.ProviderContent;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client setup for the Pattern Provider: its menu screen.
 */
@Mod.EventBusSubscriber(modid = TomsApplicableEnergies.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ProviderClient {
	private ProviderClient() {}

	@SubscribeEvent
	public static void screens(FMLClientSetupEvent event) {
		event.enqueueWork(() -> MenuScreens.register(ProviderContent.PROVIDER_MENU.get(), PatternProviderScreen::new));
	}
}
