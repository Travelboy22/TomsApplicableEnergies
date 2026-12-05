package dev.travelboy.tomsapplicableenergies.net;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.menu.StorageTerminalMenu;

import dev.travelboy.tomsapplicableenergies.mixin.StorageTerminalMenuAccessor;
import dev.travelboy.tomsapplicableenergies.order.CraftOrder;
import dev.travelboy.tomsapplicableenergies.order.OrderManager;
import dev.travelboy.tomsapplicableenergies.order.Planner;
import dev.travelboy.tomsapplicableenergies.toms.TerminalLinks;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server side of the packets: answers craftable lists, plans and order lists for the terminal a player has open, and
 * places or cancels orders after checking that the player may.
 */
public final class ServerHandlers {
	private ServerHandlers() {}

	/** Recipe networks of the Tom's terminal the player has open, or null if none. */
	@Nullable
	public static Set<UUID> openTerminalNetworks(ServerPlayer player) {
		if (!(player.containerMenu instanceof StorageTerminalMenu menu) || !menu.stillValid(player))
			return null;
		StorageTerminalBlockEntity te = ((StorageTerminalMenuAccessor) menu).tae$getTerminal();
		if (te == null || te.getLevel() == null)
			return null;
		return TerminalLinks.networksFor(te.getLevel(), te.getBlockPos());
	}

	public static void plan(Payloads.PlanRequest p, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			ServerPlayer player = (ServerPlayer) ctx.player();
			Set<UUID> nets = openTerminalNetworks(player);
			if (nets == null)
				return;
			int amount = Math.max(1, p.amount());
			Planner.Plan plan = Planner.plan(nets, p.item(), amount);
			PacketDistributor.sendToPlayer(player, new Payloads.PlanView(p.item().copyWithCount(1), amount, plan.craftable(),
				plan.steps().stream().map(s -> new Payloads.Line(s.output, s.expected())).toList(),
				Payloads.lines(plan.uses()), Payloads.lines(plan.missing())));
		});
	}

	public static void place(Payloads.PlaceOrder p, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			ServerPlayer player = (ServerPlayer) ctx.player();
			Set<UUID> nets = openTerminalNetworks(player);
			if (nets == null || nets.isEmpty())
				return;
			OrderManager m = OrderManager.get(player.server);
			OrderManager.PlaceResult r = m.place(player.getUUID(), player.getGameProfile().getName(), nets, p.item(), p.amount(),
				player.server.overworld().getGameTime());
			if (r instanceof OrderManager.PlaceResult.Placed placed) {
				dev.travelboy.tomsapplicableenergies.book.LogisticsTrigger.fire(player, "order_placed");
				PacketDistributor.sendToPlayer(player, new Payloads.OrderResult(true, Component.translatable(
					"tomsapplicableenergies.order.placed", placed.order().amount, placed.order().item.getHoverName())));
			} else if (r instanceof OrderManager.PlaceResult.Failed f) {
				PacketDistributor.sendToPlayer(player, new Payloads.OrderResult(false, f.reason()));
			}
			sendOrders(player, nets);
		});
	}

	public static void orders(Payloads.OrdersRequest p, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			ServerPlayer player = (ServerPlayer) ctx.player();
			Set<UUID> nets = openTerminalNetworks(player);
			if (nets != null)
				sendOrders(player, nets);
		});
	}

	public static void cancel(Payloads.CancelOrder p, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			ServerPlayer player = (ServerPlayer) ctx.player();
			Set<UUID> nets = openTerminalNetworks(player);
			if (nets == null)
				return;
			OrderManager.get(player.server).cancel(p.orderId(), nets, player.server.overworld().getGameTime());
			sendOrders(player, nets);
		});
	}

	public static void sendOrders(ServerPlayer player, Set<UUID> nets) {
		List<CraftOrder> orders = OrderManager.get(player.server).ordersFor(nets);
		PacketDistributor.sendToPlayer(player, new Payloads.Orders(orders.stream().map(ServerHandlers::view).toList()));
	}

	public static Payloads.OrderView view(CraftOrder o) {
		return new Payloads.OrderView(o.id, o.item, o.amount, o.delivered(), o.ownerName, o.state.ordinal(), o.status,
			o.batchesSent(), o.batchesTotal());
	}

	/** Craftables of a terminal for the Craftables packet; also used by tests. */
	public static List<ItemStack> craftablesFor(StorageTerminalBlockEntity te) {
		if (te.getLevel() == null)
			return List.of();
		return Planner.craftables(TerminalLinks.networksFor(te.getLevel(), te.getBlockPos()));
	}
}
