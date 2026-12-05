package dev.travelboy.tomsapplicableenergies.client;

import dev.travelboy.tomsapplicableenergies.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/** Client packet handling; only ever loaded on the client. */
public final class ClientHandlers {
	private ClientHandlers() {}

	public static void craftables(Payloads.Craftables p) {
		ClientState.setCraftables(p.containerId(), p.items());
	}

	public static void plan(Payloads.PlanView p) {
		ClientState.plan = p;
	}

	public static void orders(Payloads.Orders p) {
		ClientState.orders = p.orders();
	}

	public static void orderResult(Payloads.OrderResult p) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null)
			mc.player.displayClientMessage(p.message().copy().withStyle(p.ok() ? ChatFormatting.GREEN : ChatFormatting.RED), true);
	}
}
