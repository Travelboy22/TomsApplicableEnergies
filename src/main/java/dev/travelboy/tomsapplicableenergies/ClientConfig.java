package dev.travelboy.tomsapplicableenergies;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client config ({@code tomsapplicableenergies-client.toml}): what the storage terminal shows. */
public final class ClientConfig {
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.BooleanValue SHOW_CRAFTABLES;
	public static final ForgeConfigSpec.BooleanValue SHOW_ORDERS_BUTTON;

	static {
		ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
		b.push("terminal");
		SHOW_CRAFTABLES = b.comment("List items Pattern Providers (and factory gauges) can make in Tom's terminals (dimmed and marked Craft). Default true.")
			.define("showCraftables", true);
		SHOW_ORDERS_BUTTON = b.comment("Show the Orders button left of Tom's terminals when they reach something that can craft. Default true.")
			.define("showOrdersButton", true);
		b.pop();
		SPEC = b.build();
	}

	private ClientConfig() {}
}
