package dev.travelboy.tomsapplicableenergies;

import dev.travelboy.tomsapplicableenergies.net.Network;
import dev.travelboy.tomsapplicableenergies.order.OrderManager;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Mod entry point: registers the configs, packets, the Pattern Provider and the guide book recipe, adds this mod's
 * own recipe source (Pattern Providers) to the order system, and ticks orders on the server.
 */
@Mod(TomsApplicableEnergies.MOD_ID)
public class TomsApplicableEnergies {
	public static final String MOD_ID = "tomsapplicableenergies";

	public TomsApplicableEnergies() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
		ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
		Network.register();
		dev.travelboy.tomsapplicableenergies.book.LedgerBook.register(modBus);
		dev.travelboy.tomsapplicableenergies.provider.ProviderContent.register(modBus);
		// this mod's own recipes come first; other mods add theirs through TaeApi.register
		dev.travelboy.tomsapplicableenergies.api.TaeApi.register(new dev.travelboy.tomsapplicableenergies.provider.PatternSources());
		MinecraftForge.EVENT_BUS.addListener(TomsApplicableEnergies::serverTick);
		MinecraftForge.EVENT_BUS.addListener(TomsApplicableEnergies::serverStopped);
	}

	private static void serverTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		OrderManager.get(event.getServer()).tick(event.getServer());
	}

	private static void serverStopped(ServerStoppedEvent event) {
		dev.travelboy.tomsapplicableenergies.provider.ProviderRegistry.clear();
		dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.clear();
		OrderManager.serverStopped();
	}
}
