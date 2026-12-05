package dev.travelboy.tomsapplicableenergies.net;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Forge 1.20.1 networking: the SimpleChannel and the registration of every packet in Payloads.
 */
public final class Network {
	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
		new ResourceLocation(TomsApplicableEnergies.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
	private static int id;

	private Network() {}

	public static void register() {
		toClient(Payloads.Craftables.class, Payloads.Craftables::encode, Payloads.Craftables::decode,
			p -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.craftables(p)));
		toClient(Payloads.PlanView.class, Payloads.PlanView::encode, Payloads.PlanView::decode,
			p -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.plan(p)));
		toClient(Payloads.OrderResult.class, Payloads.OrderResult::encode, Payloads.OrderResult::decode,
			p -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.orderResult(p)));
		toClient(Payloads.Orders.class, Payloads.Orders::encode, Payloads.Orders::decode,
			p -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.travelboy.tomsapplicableenergies.client.ClientHandlers.orders(p)));
		toServer(Payloads.PlanRequest.class, Payloads.PlanRequest::encode, Payloads.PlanRequest::decode, ServerHandlers::plan);
		toServer(Payloads.PlaceOrder.class, Payloads.PlaceOrder::encode, Payloads.PlaceOrder::decode, ServerHandlers::place);
		toServer(Payloads.OrdersRequest.class, Payloads.OrdersRequest::encode, Payloads.OrdersRequest::decode, ServerHandlers::orders);
		toServer(Payloads.CancelOrder.class, Payloads.CancelOrder::encode, Payloads.CancelOrder::decode, ServerHandlers::cancel);
		toServer(dev.travelboy.tomsapplicableenergies.provider.ProviderEdit.class, dev.travelboy.tomsapplicableenergies.provider.ProviderEdit::encode,
			dev.travelboy.tomsapplicableenergies.provider.ProviderEdit::decode, dev.travelboy.tomsapplicableenergies.provider.ProviderEdit::handle);
		toServer(dev.travelboy.tomsapplicableenergies.provider.PatternFill.class, dev.travelboy.tomsapplicableenergies.provider.PatternFill::encode,
			dev.travelboy.tomsapplicableenergies.provider.PatternFill::decode, dev.travelboy.tomsapplicableenergies.provider.PatternFill::handle);
	}

	private static <T> void toClient(Class<T> type, BiConsumer<T, FriendlyByteBuf> enc, Function<FriendlyByteBuf, T> dec,
		java.util.function.Consumer<T> handler) {
		CHANNEL.messageBuilder(type, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(enc).decoder(dec)
			.consumerMainThread((T msg, Supplier<NetworkEvent.Context> ctx) -> handler.accept(msg)).add();
	}

	private static <T> void toServer(Class<T> type, BiConsumer<T, FriendlyByteBuf> enc, Function<FriendlyByteBuf, T> dec,
		BiConsumer<T, ServerPlayer> handler) {
		CHANNEL.messageBuilder(type, id++, NetworkDirection.PLAY_TO_SERVER).encoder(enc).decoder(dec)
			.consumerMainThread((T msg, Supplier<NetworkEvent.Context> ctx) -> {
				ServerPlayer sender = ctx.get().getSender();
				if (sender != null)
					handler.accept(msg, sender);
			}).add();
	}

	public static void sendTo(ServerPlayer player, Object msg) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
	}

	public static void sendToServer(Object msg) {
		CHANNEL.sendToServer(msg);
	}
}
