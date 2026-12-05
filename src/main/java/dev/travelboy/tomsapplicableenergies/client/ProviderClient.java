package dev.travelboy.tomsapplicableenergies.client;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;
import dev.travelboy.tomsapplicableenergies.provider.ProviderContent;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client setup for the Pattern Provider: its menu screen.
 */
@EventBusSubscriber(modid = TomsApplicableEnergies.MOD_ID, value = Dist.CLIENT)
public final class ProviderClient {
	private ProviderClient() {}

	@SubscribeEvent
	public static void screens(RegisterMenuScreensEvent event) {
		event.register(ProviderContent.PROVIDER_MENU.get(), PatternProviderScreen::new);
	}
}
