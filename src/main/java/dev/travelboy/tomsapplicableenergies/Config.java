package dev.travelboy.tomsapplicableenergies;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server config ({@code tomsapplicableenergies-server.toml}): how orders run and how Pattern Providers behave. Client
 * options are in {@link ClientConfig}. The helpers at the bottom fall back to the defaults while the config is not
 * loaded yet (block entities can be created before it is).
 */
public final class Config {
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.IntValue REQUEST_INTERVAL;
	public static final ForgeConfigSpec.IntValue MAX_BATCHES_PER_REQUEST;
	public static final ForgeConfigSpec.IntValue MAX_BATCHES_IN_FLIGHT;
	public static final ForgeConfigSpec.IntValue MAX_CRAFTING_DEPTH;
	public static final ForgeConfigSpec.IntValue MAX_ORDER_AMOUNT;
	public static final ForgeConfigSpec.IntValue MAX_ORDERS_PER_NETWORK;
	public static final ForgeConfigSpec.IntValue KEEP_FINISHED_TICKS;
	public static final ForgeConfigSpec.IntValue STORAGE_WATCH_INTERVAL;
	public static final ForgeConfigSpec.IntValue PULL_INTERVAL;
	public static final ForgeConfigSpec.BooleanValue DEFAULT_PULL;
	public static final ForgeConfigSpec.BooleanValue DEFAULT_BLOCKING;
	public static final ForgeConfigSpec.BooleanValue CRAFT_ON_THE_SPOT;
	public static final ForgeConfigSpec.BooleanValue MECHANICAL_PATTERNS;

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
		STORAGE_WATCH_INTERVAL = b.comment("Ticks between checks of a storage for results that came back some other way than through a",
			"provider (a chute into an Inventory Interface, for example). Default 5.")
			.defineInRange("storageWatchInterval", 5, 1, 200);
		b.pop();
		b.push("provider");
		PULL_INTERVAL = b.comment("Ticks between a provider's pulls of finished items out of its machine (when Pull is on). Default 10.")
			.defineInRange("pullInterval", 10, 1, 200);
		DEFAULT_PULL = b.comment("Whether Pull is on for a newly placed provider. Default true.")
			.define("defaultPull", true);
		DEFAULT_BLOCKING = b.comment("Whether Block (blocking mode) is on for a newly placed provider. Default false.")
			.define("defaultBlocking", false);
		CRAFT_ON_THE_SPOT = b.comment("Providers with Crafting patterns craft on the spot when they face a block in the tag",
			"tomsapplicableenergies:crafting_stations (a crafting table by default). Default true.")
			.define("craftOnTheSpot", true);
		MECHANICAL_PATTERNS = b.comment("Allow Mechanical patterns (up to 9x9, for grids of Create Mechanical Crafters). Needs Create. Default true.")
			.define("mechanicalPatterns", true);
		b.pop();
		SPEC = b.build();
	}

	private Config() {}

	private static boolean get(ForgeConfigSpec.BooleanValue v, boolean fallback) {
		try {
			return v.get();
		} catch (IllegalStateException e) {
			return fallback;
		}
	}

	public static boolean defaultPull() { return get(DEFAULT_PULL, true); }
	public static boolean defaultBlocking() { return get(DEFAULT_BLOCKING, false); }
	public static boolean craftOnTheSpot() { return get(CRAFT_ON_THE_SPOT, true); }

	/** Mechanical patterns can be chosen: Create is installed and the option is on. */
	public static boolean mechanicalPatterns() {
		return dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlockEntity.CREATE && get(MECHANICAL_PATTERNS, true);
	}
}
