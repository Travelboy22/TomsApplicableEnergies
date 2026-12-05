package dev.travelboy.tomsapplicableenergies;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.IntValue REQUEST_INTERVAL;
	public static final ForgeConfigSpec.IntValue MAX_BATCHES_PER_REQUEST;
	public static final ForgeConfigSpec.IntValue MAX_BATCHES_IN_FLIGHT;
	public static final ForgeConfigSpec.IntValue MAX_CRAFTING_DEPTH;
	public static final ForgeConfigSpec.IntValue MAX_ORDER_AMOUNT;
	public static final ForgeConfigSpec.IntValue MAX_ORDERS_PER_NETWORK;
	public static final ForgeConfigSpec.IntValue KEEP_FINISHED_TICKS;

	static {
		ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
		b.push("orders");
		REQUEST_INTERVAL = b.comment("Ticks between ingredient requests for one crafting step of an order.")
			.defineInRange("requestInterval", 20, 5, 1200);
		MAX_BATCHES_PER_REQUEST = b.comment("Most recipe batches sent in one request (crafting patterns always send one).")
			.defineInRange("maxBatchesPerRequest", 8, 1, 64);
		MAX_BATCHES_IN_FLIGHT = b.comment("Most batches of one step that may be on their way before their output has arrived.")
			.defineInRange("maxBatchesInFlight", 16, 1, 256);
		MAX_CRAFTING_DEPTH = b.comment("How many levels of sub-components an order may craft.")
			.defineInRange("maxCraftingDepth", 16, 1, 64);
		MAX_ORDER_AMOUNT = b.comment("Largest amount a player can order at once.")
			.defineInRange("maxOrderAmount", 10000, 1, 1000000);
		MAX_ORDERS_PER_NETWORK = b.comment("Most running orders per network (one Tom's storage, or a network another mod adds).")
			.defineInRange("maxOrdersPerNetwork", 32, 1, 1000);
		KEEP_FINISHED_TICKS = b.comment("Ticks a finished or cancelled order stays in the Orders list.")
			.defineInRange("keepFinishedTicks", 6000, 0, 720000);
		b.pop();
		SPEC = b.build();
	}

	private Config() {}
}
