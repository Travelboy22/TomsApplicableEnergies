package dev.travelboy.tomsapplicableenergies.order;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import dev.travelboy.tomsapplicableenergies.Config;
import dev.travelboy.tomsapplicableenergies.api.FireResult;
import dev.travelboy.tomsapplicableenergies.api.RecipeSource;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** All orders of the world. Stored with the overworld; ticked from the server tick. */
public class OrderManager extends SavedData {
	private static final String NAME = "tomsapplicableenergies_orders";
	@Nullable
	private static OrderManager current;

	private final List<CraftOrder> orders = new ArrayList<>();
	private int nextId = 1;

	public static OrderManager get(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		OrderManager m = overworld.getDataStorage().computeIfAbsent(
			new SavedData.Factory<>(OrderManager::new, OrderManager::load, null), NAME);
		current = m;
		return m;
	}

	public static void serverStopped() {
		current = null;
	}

	public sealed interface PlaceResult {
		record Placed(CraftOrder order) implements PlaceResult {}
		record Failed(Component reason) implements PlaceResult {}
	}

	public PlaceResult place(UUID owner, String ownerName, Set<UUID> networks, ItemStack item, int amount, long now) {
		if (amount < 1 || amount > Config.MAX_ORDER_AMOUNT.get())
			return new PlaceResult.Failed(Component.translatable("tomsapplicableenergies.order.bad_amount", Config.MAX_ORDER_AMOUNT.get()));
		Planner.Plan plan = Planner.plan(networks, item, amount);
		if (!plan.craftable() || plan.steps().isEmpty())
			return new PlaceResult.Failed(Component.translatable("tomsapplicableenergies.order.not_craftable"));
		UUID net = plan.steps().get(plan.steps().size() - 1).network;
		long running = orders.stream().filter(o -> o.state == CraftOrder.State.RUNNING && o.top().network.equals(net)).count();
		if (running >= Config.MAX_ORDERS_PER_NETWORK.get())
			return new PlaceResult.Failed(Component.translatable("tomsapplicableenergies.order.too_many"));
		Component refused = dev.travelboy.tomsapplicableenergies.compat.kubejs.KubeCompat.orderPlaced(owner, ownerName, item, amount);
		if (refused != null)
			return new PlaceResult.Failed(refused);
		CraftOrder order = new CraftOrder(nextId++, owner, ownerName, item, amount, Set.copyOf(networks), plan.steps());
		order.lastProgress = now;
		order.status = Component.translatable("tomsapplicableenergies.status.starting");
		orders.add(order);
		setDirty();
		return new PlaceResult.Placed(order);
	}

	public boolean cancel(int id, Collection<UUID> visibleNetworks, long now) {
		for (CraftOrder o : orders) {
			if (o.id == id && o.state == CraftOrder.State.RUNNING && o.networks.stream().anyMatch(visibleNetworks::contains)) {
				o.state = CraftOrder.State.CANCELLED;
				o.finishedAt = now;
				o.status = Component.translatable("tomsapplicableenergies.status.cancelled");
				setDirty();
				dev.travelboy.tomsapplicableenergies.compat.kubejs.KubeCompat.orderCancelled(o);
				return true;
			}
		}
		return false;
	}

	/** Orders placed from a terminal that sees any of these networks, newest first. */
	public List<CraftOrder> ordersFor(Collection<UUID> networks) {
		List<CraftOrder> out = new ArrayList<>();
		for (int i = orders.size() - 1; i >= 0; i--) {
			CraftOrder o = orders.get(i);
			if (o.networks.stream().anyMatch(networks::contains))
				out.add(o);
		}
		return out;
	}

	public List<CraftOrder> all() {
		return orders;
	}

	public void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		if (now % Config.STORAGE_WATCH_INTERVAL.get() == 0)
			watchStorages();
		int interval = Config.REQUEST_INTERVAL.get();
		for (Iterator<CraftOrder> it = orders.iterator(); it.hasNext();) {
			CraftOrder o = it.next();
			if (o.state != CraftOrder.State.RUNNING) {
				if (now - o.finishedAt > Config.KEEP_FINISHED_TICKS.get()) {
					it.remove();
					setDirty();
				}
				continue;
			}
			if ((now + o.id) % interval != 0)
				continue;
			update(server, o, now);
		}
	}

	private void update(MinecraftServer server, CraftOrder o, long now) {
		if (o.top().arrived >= o.amount) {
			o.state = CraftOrder.State.DONE;
			o.finishedAt = now;
			o.status = Component.translatable("tomsapplicableenergies.status.done");
			setDirty();
			dev.travelboy.tomsapplicableenergies.compat.kubejs.KubeCompat.orderFinished(o);
			net.minecraft.server.level.ServerPlayer owner = server.getPlayerList().getPlayer(o.owner);
			dev.travelboy.tomsapplicableenergies.book.LogisticsTrigger.fire(owner, "order_done");
			if (o.steps.size() > 1)
				dev.travelboy.tomsapplicableenergies.book.LogisticsTrigger.fire(owner, "sub_components");
			return;
		}
		int maxPerRequest = Config.MAX_BATCHES_PER_REQUEST.get();
		int maxInFlight = Config.MAX_BATCHES_IN_FLIGHT.get();
		for (OrderStep step : o.steps) {
			step.waiting = null;
			if (step.allSent())
				continue;
			RecipeSource src = step.source.source(server);
			boolean pattern = src == null ? step.source instanceof dev.travelboy.tomsapplicableenergies.provider.PatternKey
				: "provider".equals(src.kind());
			if (src == null) {
				step.waiting = Component.translatable(pattern ? "tomsapplicableenergies.status.provider_unloaded"
					: "tomsapplicableenergies.status.gauge_unloaded", step.output.getHoverName());
				continue;
			}
			if (!src.valid() || !ItemStack.isSameItemSameComponents(src.output(), step.output)) {
				step.waiting = Component.translatable(pattern ? "tomsapplicableenergies.status.provider_changed"
					: "tomsapplicableenergies.status.gauge_changed", step.output.getHoverName());
				continue;
			}
			step.perBatch = Math.max(1, src.perBatch());
			int inFlight = (step.inFlightItems() + step.perBatch - 1) / step.perBatch;
			if (inFlight >= maxInFlight) {
				step.waiting = Component.translatable("tomsapplicableenergies.status.in_flight", step.output.getHoverName());
				continue;
			}
			int batches = Math.min(step.batchesTotal - step.batchesSent, Math.min(maxPerRequest, maxInFlight - inFlight));
			// the push takes ingredients out of the storage (and a crafting table puts its result straight in, which the
			// provider reports itself): count what arrived before it, then start counting again after it
			baseline(step.network, step.output);
			refresh(step.network, true);
			FireResult r = src.fire(batches);
			refresh(step.network, false);
			if (r instanceof FireResult.Sent sent) {
				step.batchesSent += sent.batches();
				o.lastProgress = now;
				setDirty();
			} else if (r instanceof FireResult.Missing m && !m.missing().isEmpty()) {
				ItemStack first = m.missing().get(0);
				boolean beingMade = o.steps.stream().anyMatch(s -> s != step && !s.finished()
					&& ItemStack.isSameItemSameComponents(s.output, first));
				step.waiting = Component.translatable(beingMade ? "tomsapplicableenergies.status.waiting_component"
					: "tomsapplicableenergies.status.missing", first.getCount(), first.getHoverName());
			} else if (r instanceof FireResult.Busy) {
				step.waiting = Component.translatable(pattern ? "tomsapplicableenergies.status.machine_busy"
					: "tomsapplicableenergies.status.busy", step.output.getHoverName());
			} else if (r instanceof FireResult.Broken b) {
				step.waiting = Component.translatable("tomsapplicableenergies.status.broken_" + b.reason(), step.output.getHoverName());
			}
		}
		o.status = statusOf(o);
	}

	private static Component statusOf(CraftOrder o) {
		for (OrderStep s : o.steps)
			if (s.waiting != null)
				return s.waiting;
		boolean allSent = o.steps.stream().allMatch(OrderStep::allSent);
		if (allSent)
			return Component.translatable("tomsapplicableenergies.status.delivering", o.delivered(), o.amount);
		return Component.translatable("tomsapplicableenergies.status.crafting", o.batchesSent(), o.batchesTotal());
	}

	/**
	 * Outputs that running orders still wait for on this network. Other mods use it (through the API) when they
	 * can only notice arrivals by watching for awaited items.
	 */
	public static List<ItemStack> awaited(UUID network) {
		OrderManager m = current;
		if (m == null)
			return List.of();
		List<ItemStack> out = new ArrayList<>();
		for (CraftOrder o : m.orders) {
			if (o.state != CraftOrder.State.RUNNING)
				continue;
			for (OrderStep s : o.steps)
				if (s.inFlightItems() > 0 && s.network.equals(network)
					&& out.stream().noneMatch(i -> ItemStack.isSameItemSameComponents(i, s.output)))
					out.add(s.output);
		}
		return out;
	}

	// ------------------------------------------------------------------------------------------- arrivals

	/** Watched items per Tom's storage: how many the storage held at the last look. */
	private record Watch(UUID network, ItemStack item, int[] count) {}

	private final List<Watch> watches = new ArrayList<>();

	@Nullable
	private Watch watch(UUID network, ItemStack item) {
		for (Watch w : watches)
			if (w.network.equals(network) && ItemStack.isSameItemSameComponents(w.item, item))
				return w;
		return null;
	}

	/** Starts watching an item in a Tom's storage, counting from what is there now. */
	private void baseline(UUID network, ItemStack item) {
		if (!dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.isStorage(network) || watch(network, item) != null)
			return;
		var access = dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.access(network);
		if (access != null)
			watches.add(new Watch(network, item.copyWithCount(1),
				new int[] { dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.count(access, item) }));
	}

	/**
	 * Results reaching a Tom's storage count for the orders waiting on them, however they got there: pulled by a
	 * provider, pushed into it, or dropped through any Inventory Interface by a chute or crafter. Like Create's
	 * promises, the storage is watched for the awaited items and every increase counts as an arrival.
	 */
	/** Recounts the watched items of one storage; {@code report} counts increases as arrivals. */
	private void refresh(UUID network, boolean report) {
		if (!dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.isStorage(network))
			return;
		var access = dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.access(network);
		if (access == null)
			return;
		for (Watch w : watches) {
			if (!w.network.equals(network))
				continue;
			int now = dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.count(access, w.item);
			int gained = now - w.count[0];
			w.count[0] = now;
			if (report && gained > 0)
				onArrival(w.network, w.item, gained);
		}
	}

	/**
	 * Items a provider moved into the storage itself and already reported: the watch counts them as seen, so they are
	 * not counted twice.
	 */
	public static void alreadyReported(UUID network, ItemStack item, int amount) {
		OrderManager m = current;
		if (m == null)
			return;
		Watch w = m.watch(network, item);
		if (w != null)
			w.count[0] += amount;
	}

	private void watchStorages() {
		List<Watch> keep = new ArrayList<>();
		for (CraftOrder o : orders) {
			if (o.state != CraftOrder.State.RUNNING)
				continue;
			for (OrderStep s : o.steps) {
				if (s.inFlightItems() <= 0 || !dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.isStorage(s.network))
					continue;
				baseline(s.network, s.output);
				Watch w = watch(s.network, s.output);
				if (w != null && !keep.contains(w))
					keep.add(w);
			}
		}
		watches.retainAll(keep);
		for (Watch w : keep) {
			var access = dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.access(w.network);
			if (access == null)
				continue;
			int now = dev.travelboy.tomsapplicableenergies.toms.StorageNetworks.count(access, w.item);
			int gained = now - w.count[0];
			w.count[0] = now;
			if (gained > 0)
				onArrival(w.network, w.item, gained);
		}
	}

	/** A finished item reached the storage of this network (seen by the watch, or another mod through the API). */
	public static void onArrival(UUID network, ItemStack stack, int amount) {
		count(amount, s -> s.network.equals(network) && ItemStack.isSameItemSameComponents(s.output, stack));
	}

	private static void count(int amount, Predicate<OrderStep> matches) {
		OrderManager m = current;
		if (m == null || amount <= 0)
			return;
		for (CraftOrder o : m.orders) {
			if (o.state != CraftOrder.State.RUNNING)
				continue;
			for (OrderStep s : o.steps) {
				if (amount <= 0)
					return;
				int open = s.inFlightItems();
				if (open <= 0 || !matches.test(s))
					continue;
				int take = Math.min(open, amount);
				s.arrived += take;
				amount -= take;
				m.setDirty();
			}
		}
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
		tag.putInt("NextId", nextId);
		ListTag list = new ListTag();
		for (CraftOrder o : orders)
			list.add(o.save(reg));
		tag.put("Orders", list);
		return tag;
	}

	public static OrderManager load(CompoundTag tag, HolderLookup.Provider reg) {
		OrderManager m = new OrderManager();
		m.nextId = Math.max(1, tag.getInt("NextId"));
		for (Tag t : tag.getList("Orders", Tag.TAG_COMPOUND)) {
			CraftOrder o = CraftOrder.load((CompoundTag) t, reg);
			if (o != null)
				m.orders.add(o);
		}
		return m;
	}
}
