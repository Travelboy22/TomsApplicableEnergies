package dev.travelboy.tomsapplicableenergies.compat.kubejs;

import java.util.UUID;

import javax.annotation.Nullable;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.travelboy.tomsapplicableenergies.order.CraftOrder;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The {@code TAEEvents} group for KubeJS server scripts:
 * <pre>
 * TAEEvents.orderPlaced(event => { if (event.amount > 64) event.cancel('Order 64 at most') })
 * TAEEvents.orderFinished(event => event.server.tell(`${event.amount} x ${event.item.hoverName.string} are ready`))
 * TAEEvents.orderCancelled(event => console.log(`order ${event.id} cancelled`))
 * TAEEvents.patternRun(event => { if (event.level.isNight()) event.cancel() })
 * </pre>
 * Only loaded when KubeJS is installed (through {@link KubeCompat}).
 */
public final class TaeKubeEvents {
	private TaeKubeEvents() {}

	public static final EventGroup GROUP = EventGroup.of("TAEEvents");
	/** Before an order is accepted. Cancellable: {@code event.cancel('reason')} refuses it with that message. */
	public static final EventHandler ORDER_PLACED = GROUP.server("orderPlaced", () -> OrderPlacedEvent.class).hasResult();
	/** When every ordered item has come back into storage. */
	public static final EventHandler ORDER_FINISHED = GROUP.server("orderFinished", () -> OrderEvent.class);
	/** When a player cancels an order. */
	public static final EventHandler ORDER_CANCELLED = GROUP.server("orderCancelled", () -> OrderEvent.class);
	/** Before a Pattern Provider pushes ingredients into its machine. Cancellable: the provider waits and tries again. */
	public static final EventHandler PATTERN_RUN = GROUP.server("patternRun", () -> PatternRunEvent.class).hasResult();

	static boolean patternRun(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, ItemStack output, String mode, int batches) {
		return !PATTERN_RUN.hasListeners() || !PATTERN_RUN.post(new PatternRunEvent(level, pos, output, mode, batches)).interruptFalse();
	}

	/** A provider about to fill its machine with one or more batches of a pattern. */
	public static class PatternRunEvent implements KubeEvent {
		private final net.minecraft.world.level.Level level;
		private final net.minecraft.core.BlockPos pos;
		private final ItemStack output;
		private final String mode;
		private final int batches;

		PatternRunEvent(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, ItemStack output, String mode, int batches) {
			this.level = level;
			this.pos = pos;
			this.output = output;
			this.mode = mode;
			this.batches = batches;
		}

		public net.minecraft.world.level.Level getLevel() { return level; }
		/** Where the provider is. */
		public net.minecraft.core.BlockPos getPos() { return pos; }
		/** The pattern's main result. */
		public ItemStack getOutput() { return output.copy(); }
		/** processing, crafting or mechanical. */
		public String getMode() { return mode; }
		public int getBatches() { return batches; }
		public MinecraftServer getServer() { return level.getServer(); }
	}

	@Nullable
	static Component placed(UUID owner, String ownerName, ItemStack item, int amount) {
		if (!ORDER_PLACED.hasListeners())
			return null;
		EventResult r = ORDER_PLACED.post(new OrderPlacedEvent(owner, ownerName, item.copy(), amount));
		if (!r.interruptFalse())
			return null;
		Object v = r.value();
		return v instanceof Component c ? c : Component.literal(v == null ? "Refused by a server script" : String.valueOf(v));
	}

	static void finished(CraftOrder o) {
		if (ORDER_FINISHED.hasListeners())
			ORDER_FINISHED.post(new OrderEvent(o));
	}

	static void cancelled(CraftOrder o) {
		if (ORDER_CANCELLED.hasListeners())
			ORDER_CANCELLED.post(new OrderEvent(o));
	}

	/** An order about to be placed. */
	public static class OrderPlacedEvent implements KubeEvent {
		private final UUID owner;
		private final String ownerName;
		private final ItemStack item;
		private final int amount;

		OrderPlacedEvent(UUID owner, String ownerName, ItemStack item, int amount) {
			this.owner = owner;
			this.ownerName = ownerName;
			this.item = item;
			this.amount = amount;
		}

		public ItemStack getItem() { return item; }
		public int getAmount() { return amount; }
		public String getPlayerName() { return ownerName; }
		public UUID getPlayerUuid() { return owner; }
		public MinecraftServer getServer() { return ServerLifecycleHooks.getCurrentServer(); }

		/** The ordering player, or null if they are offline. */
		@Nullable
		public ServerPlayer getPlayer() {
			MinecraftServer s = getServer();
			return s == null ? null : s.getPlayerList().getPlayer(owner);
		}
	}

	/** A finished or cancelled order. */
	public static class OrderEvent implements KubeEvent {
		private final CraftOrder order;

		OrderEvent(CraftOrder order) {
			this.order = order;
		}

		public int getId() { return order.id; }
		public ItemStack getItem() { return order.item.copy(); }
		public int getAmount() { return order.amount; }
		/** How many of the ordered items have arrived. */
		public int getDelivered() { return order.delivered(); }
		public String getPlayerName() { return order.ownerName; }
		public UUID getPlayerUuid() { return order.owner; }
		/** How many recipe steps the order ran (more than one when parts were made first). */
		public int getSteps() { return order.steps.size(); }
		public MinecraftServer getServer() { return ServerLifecycleHooks.getCurrentServer(); }

		@Nullable
		public ServerPlayer getPlayer() {
			MinecraftServer s = getServer();
			return s == null ? null : s.getPlayerList().getPlayer(order.owner);
		}
	}
}
