package dev.travelboy.tomsapplicableenergies.net;

import java.util.ArrayList;
import java.util.List;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** All packets of the mod. Item lists use one shared line format (stack + count). */
public final class Payloads {
	private Payloads() {}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
		return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(TomsApplicableEnergies.MOD_ID, path));
	}

	public record Line(ItemStack stack, int count) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, Line::stack, ByteBufCodecs.VAR_INT, Line::count, Line::new);
	}

	private static final StreamCodec<RegistryFriendlyByteBuf, List<Line>> LINES = Line.CODEC.apply(ByteBufCodecs.list());
	private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACKS = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list());

	/** Server → client: what the open terminal can order. */
	public record Craftables(int containerId, List<ItemStack> items) implements CustomPacketPayload {
		public static final Type<Craftables> TYPE = id("craftables");
		public static final StreamCodec<RegistryFriendlyByteBuf, Craftables> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Craftables::containerId, STACKS, Craftables::items, Craftables::new);
		@Override public Type<Craftables> type() { return TYPE; }
	}

	/** Client → server: preview what ordering this would take. */
	public record PlanRequest(ItemStack item, int amount) implements CustomPacketPayload {
		public static final Type<PlanRequest> TYPE = id("plan_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlanRequest> CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, PlanRequest::item, ByteBufCodecs.VAR_INT, PlanRequest::amount, PlanRequest::new);
		@Override public Type<PlanRequest> type() { return TYPE; }
	}

	/** Server → client: the preview. crafts = items made by gauges, uses = taken from stock, missing = not available. */
	public record PlanView(ItemStack item, int amount, boolean craftable, List<Line> crafts, List<Line> uses, List<Line> missing)
		implements CustomPacketPayload {
		public static final Type<PlanView> TYPE = id("plan");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlanView> CODEC = StreamCodec.of(
			(buf, v) -> {
				ItemStack.STREAM_CODEC.encode(buf, v.item);
				buf.writeVarInt(v.amount);
				buf.writeBoolean(v.craftable);
				LINES.encode(buf, v.crafts);
				LINES.encode(buf, v.uses);
				LINES.encode(buf, v.missing);
			},
			buf -> new PlanView(ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readBoolean(),
				LINES.decode(buf), LINES.decode(buf), LINES.decode(buf)));
		@Override public Type<PlanView> type() { return TYPE; }
	}

	/** Client → server: place the order. */
	public record PlaceOrder(ItemStack item, int amount) implements CustomPacketPayload {
		public static final Type<PlaceOrder> TYPE = id("place_order");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlaceOrder> CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, PlaceOrder::item, ByteBufCodecs.VAR_INT, PlaceOrder::amount, PlaceOrder::new);
		@Override public Type<PlaceOrder> type() { return TYPE; }
	}

	/** Server → client: result of placing an order, shown as a message. */
	public record OrderResult(boolean ok, Component message) implements CustomPacketPayload {
		public static final Type<OrderResult> TYPE = id("order_result");
		public static final StreamCodec<RegistryFriendlyByteBuf, OrderResult> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, OrderResult::ok, ComponentSerialization.STREAM_CODEC, OrderResult::message, OrderResult::new);
		@Override public Type<OrderResult> type() { return TYPE; }
	}

	/** Client → server: send me the order list of my open terminal. */
	public record OrdersRequest() implements CustomPacketPayload {
		public static final Type<OrdersRequest> TYPE = id("orders_request");
		public static final StreamCodec<ByteBuf, OrdersRequest> CODEC = StreamCodec.unit(new OrdersRequest());
		@Override public Type<OrdersRequest> type() { return TYPE; }
	}

	public record OrderView(int id, ItemStack item, int amount, int delivered, String owner, int state, Component status,
		int batchesSent, int batchesTotal) {
		public static final StreamCodec<RegistryFriendlyByteBuf, OrderView> CODEC = StreamCodec.of(
			(buf, v) -> {
				buf.writeVarInt(v.id);
				ItemStack.STREAM_CODEC.encode(buf, v.item);
				buf.writeVarInt(v.amount);
				buf.writeVarInt(v.delivered);
				buf.writeUtf(v.owner, 64);
				buf.writeVarInt(v.state);
				ComponentSerialization.STREAM_CODEC.encode(buf, v.status);
				buf.writeVarInt(v.batchesSent);
				buf.writeVarInt(v.batchesTotal);
			},
			buf -> new OrderView(buf.readVarInt(), ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt(),
				buf.readUtf(64), buf.readVarInt(), ComponentSerialization.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt()));
	}

	/** Server → client: orders of the open terminal. */
	public record Orders(List<OrderView> orders) implements CustomPacketPayload {
		public static final Type<Orders> TYPE = id("orders");
		public static final StreamCodec<RegistryFriendlyByteBuf, Orders> CODEC =
			OrderView.CODEC.apply(ByteBufCodecs.list()).map(Orders::new, Orders::orders);
		@Override public Type<Orders> type() { return TYPE; }
	}

	/** Client → server: cancel an order. */
	public record CancelOrder(int orderId) implements CustomPacketPayload {
		public static final Type<CancelOrder> TYPE = id("cancel_order");
		public static final StreamCodec<ByteBuf, CancelOrder> CODEC = ByteBufCodecs.VAR_INT.map(CancelOrder::new, CancelOrder::orderId);
		@Override public Type<CancelOrder> type() { return TYPE; }
	}

	public static List<Line> lines(java.util.Map<ItemStack, Integer> map) {
		List<Line> out = new ArrayList<>();
		map.forEach((s, c) -> out.add(new Line(s.copyWithCount(1), c)));
		return out;
	}
}
