package dev.travelboy.tomsapplicableenergies;

import dev.travelboy.tomsapplicableenergies.net.Payloads;
import dev.travelboy.tomsapplicableenergies.net.ServerHandlers;
import dev.travelboy.tomsapplicableenergies.order.OrderManager;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Mod entry point: registers the configs, packets, the Pattern Provider and the guide book recipe, adds this mod's
 * own recipe source (Pattern Providers) to the order system, and ticks orders on the server.
 */
@Mod(TomsApplicableEnergies.MOD_ID)
public class TomsApplicableEnergies {
	public static final String MOD_ID = "tomsapplicableenergies";

	public TomsApplicableEnergies(IEventBus modBus, ModContainer container) {
		container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
		container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
		modBus.addListener(TomsApplicableEnergies::registerPayloads);
		dev.travelboy.tomsapplicableenergies.book.LedgerBook.register(modBus);
		dev.travelboy.tomsapplicableenergies.provider.ProviderContent.register(modBus);
		// this mod's own recipes come first; other mods add theirs through TaeApi.register
		dev.travelboy.tomsapplicableenergies.api.TaeApi.register(new dev.travelboy.tomsapplicableenergies.provider.PatternSources());
		NeoForge.EVENT_BUS.addListener(TomsApplicableEnergies::serverTick);
		NeoForge.EVENT_BUS.addListener(TomsApplicableEnergies::serverStopped);
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar r = event.registrar("1");
		r.playToClient(Payloads.Craftables.TYPE, Payloads.Craftables.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.craftables(p)));
		r.playToClient(Payloads.PlanView.TYPE, Payloads.PlanView.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.plan(p)));
		r.playToClient(Payloads.OrderResult.TYPE, Payloads.OrderResult.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.orderResult(p)));
		r.playToClient(Payloads.Orders.TYPE, Payloads.Orders.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.orders(p)));
		r.playToServer(Payloads.PlanRequest.TYPE, Payloads.PlanRequest.CODEC, ServerHandlers::plan);
		r.playToServer(Payloads.PlaceOrder.TYPE, Payloads.PlaceOrder.CODEC, ServerHandlers::place);
		r.playToServer(Payloads.OrdersRequest.TYPE, Payloads.OrdersRequest.CODEC, ServerHandlers::orders);
		r.playToServer(Payloads.CancelOrder.TYPE, Payloads.CancelOrder.CODEC, ServerHandlers::cancel);
		r.playToServer(dev.travelboy.tomsapplicableenergies.provider.ProviderEdit.TYPE, dev.travelboy.tomsapplicableenergies.provider.ProviderEdit.CODEC,
			dev.travelboy.tomsapplicableenergies.provider.ProviderEdit::handle);
		r.playToServer(dev.travelboy.tomsapplicableenergies.provider.PatternFill.TYPE, dev.travelboy.tomsapplicableenergies.provider.PatternFill.CODEC,
			dev.travelboy.tomsapplicableenergies.provider.PatternFill::handle);
	}

	private static void serverTick(ServerTickEvent.Post event) {
		OrderManager.get(event.getServer()).tick(event.getServer());
	}

	private static void serverStopped(ServerStoppedEvent event) {
		dev.travelboy.tomsapplicableenergies.provider.ProviderRegistry.clear();
		dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.clear();
		OrderManager.serverStopped();
	}
}
