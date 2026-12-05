package dev.travelboy.tomsapplicableenergies.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** All packets of the mod (registered in {@link Network}). Item lists use one line format (stack + count). */
public final class Payloads {
	private Payloads() {}

	public record Line(ItemStack stack, int count) {
		void write(FriendlyByteBuf buf) {
			buf.writeItem(stack);
			buf.writeVarInt(count);
		}

		static Line read(FriendlyByteBuf buf) {
			return new Line(buf.readItem(), buf.readVarInt());
		}
	}

	private static void writeLines(FriendlyByteBuf buf, List<Line> lines) {
		buf.writeVarInt(lines.size());
		for (Line l : lines)
			l.write(buf);
	}

	private static List<Line> readLines(FriendlyByteBuf buf) {
		int n = buf.readVarInt();
		List<Line> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++)
			out.add(Line.read(buf));
		return out;
	}

	/** Server → client: what the open terminal can order. */
	public record Craftables(int containerId, List<ItemStack> items) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeVarInt(containerId);
			buf.writeCollection(items, FriendlyByteBuf::writeItem);
		}

		public static Craftables decode(FriendlyByteBuf buf) {
			return new Craftables(buf.readVarInt(), buf.readList(FriendlyByteBuf::readItem));
		}
	}

	/** Client → server: preview what ordering this would take. */
	public record PlanRequest(ItemStack item, int amount) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeItem(item);
			buf.writeVarInt(amount);
		}

		public static PlanRequest decode(FriendlyByteBuf buf) {
			return new PlanRequest(buf.readItem(), buf.readVarInt());
		}
	}

	/** Server → client: the preview. crafts = items made by gauges, uses = taken from stock, missing = not available. */
	public record PlanView(ItemStack item, int amount, boolean craftable, List<Line> crafts, List<Line> uses, List<Line> missing) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeItem(item);
			buf.writeVarInt(amount);
			buf.writeBoolean(craftable);
			writeLines(buf, crafts);
			writeLines(buf, uses);
			writeLines(buf, missing);
		}

		public static PlanView decode(FriendlyByteBuf buf) {
			return new PlanView(buf.readItem(), buf.readVarInt(), buf.readBoolean(), readLines(buf), readLines(buf), readLines(buf));
		}
	}

	/** Client → server: place the order. */
	public record PlaceOrder(ItemStack item, int amount) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeItem(item);
			buf.writeVarInt(amount);
		}

		public static PlaceOrder decode(FriendlyByteBuf buf) {
			return new PlaceOrder(buf.readItem(), buf.readVarInt());
		}
	}

	/** Server → client: result of placing an order, shown as a message. */
	public record OrderResult(boolean ok, Component message) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeBoolean(ok);
			buf.writeComponent(message);
		}

		public static OrderResult decode(FriendlyByteBuf buf) {
			return new OrderResult(buf.readBoolean(), buf.readComponent());
		}
	}

	/** Client → server: send me the order list of my open terminal. */
	public record OrdersRequest() {
		public void encode(FriendlyByteBuf buf) {}

		public static OrdersRequest decode(FriendlyByteBuf buf) {
			return new OrdersRequest();
		}
	}

	public record OrderView(int id, ItemStack item, int amount, int delivered, String owner, int state, Component status,
		int batchesSent, int batchesTotal) {
		void write(FriendlyByteBuf buf) {
			buf.writeVarInt(id);
			buf.writeItem(item);
			buf.writeVarInt(amount);
			buf.writeVarInt(delivered);
			buf.writeUtf(owner, 64);
			buf.writeVarInt(state);
			buf.writeComponent(status);
			buf.writeVarInt(batchesSent);
			buf.writeVarInt(batchesTotal);
		}

		static OrderView read(FriendlyByteBuf buf) {
			return new OrderView(buf.readVarInt(), buf.readItem(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(64),
				buf.readVarInt(), buf.readComponent(), buf.readVarInt(), buf.readVarInt());
		}
	}

	/** Server → client: orders of the open terminal. */
	public record Orders(List<OrderView> orders) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeCollection(orders, (b, o) -> o.write(b));
		}

		public static Orders decode(FriendlyByteBuf buf) {
			return new Orders(buf.readList(OrderView::read));
		}
	}

	/** Client → server: cancel an order. */
	public record CancelOrder(int orderId) {
		public void encode(FriendlyByteBuf buf) {
			buf.writeVarInt(orderId);
		}

		public static CancelOrder decode(FriendlyByteBuf buf) {
			return new CancelOrder(buf.readVarInt());
		}
	}

	public static List<Line> lines(Map<ItemStack, Integer> map) {
		List<Line> out = new ArrayList<>();
		map.forEach((s, c) -> out.add(new Line(s.copyWithCount(1), c)));
		return out;
	}
}
