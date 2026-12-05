package dev.travelboy.tomsapplicableenergies.gametest;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.tile.StorageTerminalBlockEntity;

import dev.travelboy.tomsapplicableenergies.net.ServerHandlers;
import dev.travelboy.tomsapplicableenergies.order.CraftOrder;
import dev.travelboy.tomsapplicableenergies.order.OrderManager;
import dev.travelboy.tomsapplicableenergies.order.OrderStep;
import dev.travelboy.tomsapplicableenergies.order.Planner;
import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlock;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlockEntity;
import dev.travelboy.tomsapplicableenergies.provider.ProviderContent;
import dev.travelboy.tomsapplicableenergies.toms.TerminalLinks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Dev-only tests (not in the mod jar). Each test builds: chest, Tom's Inventory Connector, Storage Terminal, a cable
 * to a Pattern Provider, and the machine the provider faces (a furnace or a crafting table). Nothing needs Create.
 */
@GameTestHolder("tomsapplicableenergies")
@PrefixGameTestTemplate(false)
public class OrderGameTests {
	private static final String T = "empty";
	private static final BlockPos CHEST = new BlockPos(1, 1, 2);
	private static final BlockPos CONNECTOR = new BlockPos(2, 1, 2);
	private static final BlockPos TERMINAL = new BlockPos(2, 1, 3);
	private static final BlockPos MACHINE = new BlockPos(5, 1, 4);
	private static final BlockPos PROVIDER = new BlockPos(5, 2, 4);

	/** GameTestHelper#assertValueEqual does not exist on 1.20.1. */
	private static void eq(GameTestHelper h, Object actual, Object expected, String what) {
		if (!java.util.Objects.equals(actual, expected))
			throw new GameTestAssertException(what + ": expected " + expected + ", got " + actual);
	}

	private record Rig(GameTestHelper h, PatternProviderBlockEntity provider) {
		/** Storage plus a provider on top of {@code machine}, facing down into it. */
		static Rig build(GameTestHelper h, net.minecraft.world.level.block.Block machine) {
			for (int x = 0; x < 8; x++)
				for (int z = 0; z < 7; z++)
					h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			h.setBlock(CHEST, Blocks.CHEST);
			h.setBlock(CONNECTOR, Content.connector.get());
			h.setBlock(TERMINAL, Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));
			for (BlockPos c : new BlockPos[] { new BlockPos(2, 2, 2), new BlockPos(3, 2, 2), new BlockPos(4, 2, 2), new BlockPos(5, 2, 2),
				new BlockPos(5, 2, 3) })
				h.setBlock(c, Content.invCable.get());
			h.setBlock(MACHINE, machine);
			if (h.getLevel().getBlockEntity(h.absolutePos(MACHINE)) instanceof AbstractFurnaceBlockEntity f)
				f.setItem(1, new ItemStack(Items.COAL, 16));
			h.setBlock(PROVIDER, ProviderContent.PROVIDER.get().defaultBlockState().setValue(PatternProviderBlock.FACING, Direction.DOWN));
			// blocks set here keep their default shape: let the cables join up as if they had been placed by hand
			for (BlockPos c : new BlockPos[] { new BlockPos(2, 2, 2), new BlockPos(3, 2, 2), new BlockPos(4, 2, 2), new BlockPos(5, 2, 2),
				new BlockPos(5, 2, 3) })
				h.setBlock(c, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(h.getBlockState(c), h.getLevel(), h.absolutePos(c)));
			return new Rig(h, (PatternProviderBlockEntity) h.getBlockEntity(PROVIDER));
		}

		void processing(int index, Item in, int inAmount, Item out, int outAmount) {
			Pattern p = provider.patterns[index];
			p.clear();
			p.inputs[0] = new ItemStack(in);
			p.inputAmounts[0] = inAmount;
			p.outputs[0] = new ItemStack(out);
			p.outputAmounts[0] = outAmount;
			provider.patternsChanged();
		}

		/** A crafting pattern from 9 cells, row by row (null for a gap). */
		void crafting(int index, Item... grid) {
			Pattern p = provider.patterns[index];
			p.clear();
			p.mode = Pattern.Mode.CRAFTING;
			for (int i = 0; i < 9; i++) {
				p.inputs[i] = grid[i] == null ? ItemStack.EMPTY : new ItemStack(grid[i]);
				p.inputAmounts[i] = grid[i] == null ? 0 : 1;
			}
			provider.patternsChanged();
		}

		Container chest() {
			return (Container) h.getBlockEntity(CHEST);
		}

		void put(Item item, int count) {
			Container c = chest();
			for (int i = 0; i < c.getContainerSize() && count > 0; i++) {
				if (c.getItem(i).isEmpty()) {
					int n = Math.min(count, item.getMaxStackSize());
					c.setItem(i, new ItemStack(item, n));
					count -= n;
				}
			}
			c.setChanged();
		}

		int count(Item item) {
			Container c = chest();
			int n = 0;
			for (int i = 0; i < c.getContainerSize(); i++)
				if (c.getItem(i).is(item))
					n += c.getItem(i).getCount();
			return n;
		}

		StorageTerminalBlockEntity terminal() {
			return (StorageTerminalBlockEntity) h.getBlockEntity(TERMINAL);
		}

		Set<UUID> terminalNetworks() {
			return TerminalLinks.networksFor(h.getLevel(), h.absolutePos(TERMINAL));
		}

		boolean seesCraftable(Item item) {
			return ServerHandlers.craftablesFor(terminal()).stream().anyMatch(s -> s.is(item));
		}

		OrderManager orders() {
			return OrderManager.get(h.getLevel().getServer());
		}

		CraftOrder order(Item item, int amount) {
			OrderManager.PlaceResult r = orders().place(UUID.randomUUID(), "tester", terminalNetworks(), new ItemStack(item), amount,
				h.getLevel().getGameTime());
			if (r instanceof OrderManager.PlaceResult.Placed p)
				return p.order();
			throw new IllegalStateException("order not placed: " + ((OrderManager.PlaceResult.Failed) r).reason().getString());
		}
	}

	/**
	 * Switching a pattern's mode keeps its items in the same rows and columns (Crafting to Mechanical and back), and a
	 * pattern switched back to an empty Processing pattern also loads as Processing (so clients see the change).
	 */
	@GameTest(template = T)
	public static void modeSwitchKeepsLayout(GameTestHelper h) {
		Pattern p = new Pattern();
		p.mode = Pattern.Mode.CRAFTING;
		p.inputs[0] = new ItemStack(Items.IRON_INGOT);
		p.inputs[2] = new ItemStack(Items.STICK);
		p.inputs[4] = new ItemStack(Items.COAL);
		for (int i : new int[] { 0, 2, 4 })
			p.inputAmounts[i] = 1;
		p.switchMode(Pattern.Mode.MECHANICAL);
		h.assertTrue(p.inputs[0].is(Items.IRON_INGOT) && p.inputs[2].is(Items.STICK) && p.inputs[10].is(Items.COAL),
			"3x3 cells must land in the top-left of the 9x9 grid");
		p.inputs[80] = new ItemStack(Items.DIAMOND);
		p.inputAmounts[80] = 1;
		p.switchMode(Pattern.Mode.PROCESSING);
		h.assertTrue(p.inputs[0].is(Items.IRON_INGOT) && p.inputs[4].is(Items.COAL) && p.inputs[8].isEmpty(),
			"back to 3x3: the corner stays, the far cell is dropped");
		p.switchMode(Pattern.Mode.CRAFTING);
		h.assertTrue(p.inputs[2].is(Items.STICK), "crafting keeps the grid");

		PatternProviderBlockEntity be = new PatternProviderBlockEntity(BlockPos.ZERO, ProviderContent.PROVIDER.get().defaultBlockState());
		be.patterns[0].mode = Pattern.Mode.MECHANICAL; // what a client still shows
		PatternProviderBlockEntity fresh = new PatternProviderBlockEntity(BlockPos.ZERO, ProviderContent.PROVIDER.get().defaultBlockState());
		be.readPatterns(fresh.writePatterns());
		h.assertTrue(be.patterns[0].mode == Pattern.Mode.PROCESSING, "an empty Processing pattern must load as Processing");
		h.succeed();
	}

	/**
	 * Results do not have to come back through the provider: with Pull off, the "machine" (a chest here) hands the
	 * result to the storage some other way, as a chute into an Inventory Cable Connector would, and the order still
	 * completes, counting each result once.
	 */
	@GameTest(template = T, timeoutTicks = 1200)
	public static void resultsThroughAnyInterfaceCount(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.CHEST);
		rig.provider.pullResults = false;
		rig.processing(0, Items.COPPER_INGOT, 1, Items.LIGHTNING_ROD, 1);
		rig.put(Items.COPPER_INGOT, 3);
		CraftOrder[] order = new CraftOrder[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.LIGHTNING_ROD))
				order[0] = rig.order(Items.LIGHTNING_ROD, 3);
			Container machine = (Container) h.getBlockEntity(MACHINE);
			for (int i = 0; i < machine.getContainerSize(); i++)
				if (machine.getItem(i).is(Items.COPPER_INGOT)) {
					int n = machine.getItem(i).getCount();
					machine.setItem(i, ItemStack.EMPTY);
					rig.put(Items.LIGHTNING_ROD, n);
				}
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null, "not ordered yet");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString());
			eq(h, order[0].delivered(), 3, "delivered");
			eq(h, rig.count(Items.LIGHTNING_ROD), 3, "rods");
		});
	}

	/**
	 * KubeJS (only when installed, with the test script {@code kubejs/server_scripts/tae_kubejs_test.js} in the run
	 * folder): orders of 13 are refused, a pattern making iron bars is held back by patternRun, finished orders are
	 * counted on a scoreboard, and a recipe is added through the schema.
	 */
	@GameTest(template = T, timeoutTicks = 1200)
	public static void kubeJsEventsAndSchema(GameTestHelper h) {
		if (!dev.travelboy.tomsapplicableenergies.compat.kubejs.KubeCompat.ACTIVE) {
			h.succeed();
			return;
		}
		h.assertTrue(h.getLevel().getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("kjs_test", "paper_handbook"))
			.isPresent(), "the recipe added through the KubeJS schema is missing");
		Rig rig = Rig.build(h, Blocks.CHEST);
		rig.provider.pullResults = false;
		rig.processing(0, Items.COPPER_INGOT, 1, Items.LIGHTNING_ROD, 1);
		rig.processing(1, Items.IRON_INGOT, 1, Items.IRON_BARS, 1);
		rig.put(Items.COPPER_INGOT, 2);
		rig.put(Items.IRON_INGOT, 2);
		CraftOrder[] rod = new CraftOrder[1], bars = new CraftOrder[1];
		h.onEachTick(() -> {
			if (rod[0] == null && rig.seesCraftable(Items.LIGHTNING_ROD)) {
				OrderManager.PlaceResult r = rig.orders().place(UUID.randomUUID(), "tester", rig.terminalNetworks(), new ItemStack(Items.LIGHTNING_ROD),
					13, h.getLevel().getGameTime());
				h.assertTrue(r instanceof OrderManager.PlaceResult.Failed f && f.reason().getString().contains("13"), "the script should refuse 13: " + r);
				rod[0] = rig.order(Items.LIGHTNING_ROD, 1);
				bars[0] = rig.order(Items.IRON_BARS, 1);
			}
			Container machine = (Container) h.getBlockEntity(MACHINE);
			for (int i = 0; i < machine.getContainerSize(); i++)
				if (machine.getItem(i).is(Items.COPPER_INGOT)) {
					machine.setItem(i, ItemStack.EMPTY);
					rig.put(Items.LIGHTNING_ROD, 1);
				}
		});
		h.succeedWhen(() -> {
			h.assertTrue(rod[0] != null && rod[0].state == CraftOrder.State.DONE, "rod order not done");
			h.assertTrue(bars[0].top().batchesSent == 0 && bars[0].status.getString().contains("script"),
				"patternRun should hold the iron bars back: " + bars[0].status.getString());
			var board = h.getLevel().getScoreboard();
			var obj = board.getObjective("tae_kjs");
			h.assertTrue(obj != null && board.getOrCreatePlayerScore("finished", obj).getScore() >= 1,
				"orderFinished did not run");
		});
	}

	/** The terminal finds the provider over the cable and lists what its patterns make, and nothing else. */
	@GameTest(template = T, timeoutTicks = 200)
	public static void terminalListsPatterns(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.FURNACE);
		rig.processing(0, Items.RAW_IRON, 1, Items.IRON_INGOT, 1);
		h.succeedWhen(() -> {
			h.assertFalse(rig.terminalNetworks().isEmpty(), "terminal does not reach the provider's storage");
			h.assertTrue(rig.seesCraftable(Items.IRON_INGOT), "iron ingot not listed as craftable");
			h.assertFalse(rig.seesCraftable(Items.RAW_IRON), "an ingredient must not be craftable");
		});
	}

	/** A furnace pattern: 2 ingots ordered take exactly 2 raw iron out of storage and bring exactly 2 ingots back. */
	@GameTest(template = T, timeoutTicks = 2400)
	public static void providerFurnaceKeepsCounts(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.FURNACE);
		rig.processing(0, Items.RAW_IRON, 1, Items.IRON_INGOT, 1);
		rig.put(Items.RAW_IRON, 4);
		CraftOrder[] order = new CraftOrder[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.IRON_INGOT))
				order[0] = rig.order(Items.IRON_INGOT, 2);
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null, "ingot never listed as craftable");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString() + " ingots="
				+ rig.count(Items.IRON_INGOT) + " raw=" + rig.count(Items.RAW_IRON));
			eq(h, rig.count(Items.IRON_INGOT), 2, "ingots");
			eq(h, rig.count(Items.RAW_IRON), 2, "raw iron left");
		});
	}

	/** Crafting patterns on a crafting table, chained: a chest from logs, with nothing duplicated or lost. */
	@GameTest(template = T, timeoutTicks = 1200)
	public static void providerCraftingTableChain(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.CRAFTING_TABLE);
		Item W = Items.OAK_PLANKS;
		rig.crafting(0, Items.OAK_LOG, null, null, null, null, null, null, null, null);
		rig.crafting(1, W, W, W, W, null, W, W, W, W);
		rig.put(Items.OAK_LOG, 3);
		CraftOrder[] order = new CraftOrder[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.CHEST))
				order[0] = rig.order(Items.CHEST, 1);
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null, "chest never listed as craftable");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString());
			eq(h, rig.count(Items.CHEST), 1, "chests");
			eq(h, rig.count(Items.OAK_LOG), 1, "logs left");
			eq(h, rig.count(Items.OAK_PLANKS), 0, "planks left");
		});
	}

	/** An order waits while ingredients are missing and carries on when they appear. */
	@GameTest(template = T, timeoutTicks = 1200)
	public static void orderWaitsForMissingIngredients(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.CRAFTING_TABLE);
		rig.crafting(0, Items.OAK_LOG, null, null, null, null, null, null, null, null);
		CraftOrder[] order = new CraftOrder[1];
		long[] placedAt = new long[1];
		boolean[] refilled = new boolean[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.OAK_PLANKS)) {
				order[0] = rig.order(Items.OAK_PLANKS, 4);
				placedAt[0] = h.getTick();
			}
			if (order[0] != null && !refilled[0] && h.getTick() - placedAt[0] > 60) {
				eq(h, order[0].top().batchesSent, 0, "sent without ingredients");
				h.assertTrue(order[0].status.getString().contains("Oak Log"), "status should name the log: " + order[0].status.getString());
				refilled[0] = true;
				rig.put(Items.OAK_LOG, 1);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(refilled[0], "not refilled yet");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString());
			eq(h, rig.count(Items.OAK_PLANKS), 4, "planks");
		});
	}

	/** Sub-components: a chest needs 8 planks, planks come from their own pattern (1 log makes 4). */
	@GameTest(template = T, timeoutTicks = 200)
	public static void planCraftsSubComponentsFirst(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.CRAFTING_TABLE);
		Item W = Items.OAK_PLANKS;
		rig.crafting(0, Items.OAK_LOG, null, null, null, null, null, null, null, null);
		rig.crafting(1, W, W, W, W, null, W, W, W, W);
		rig.put(Items.OAK_LOG, 3);
		rig.put(Items.OAK_PLANKS, 2);
		h.succeedWhen(() -> {
			h.assertTrue(rig.seesCraftable(Items.CHEST), "chest not craftable");
			Planner.Plan plan = Planner.plan(rig.terminalNetworks(), new ItemStack(Items.CHEST), 2);
			h.assertTrue(plan.craftable(), "not craftable");
			List<OrderStep> steps = plan.steps();
			eq(h, steps.size(), 2, "steps");
			h.assertTrue(steps.get(0).output.is(Items.OAK_PLANKS), "planks must come first");
			// 16 planks needed, 2 in stock: 14 more = 4 batches of 4 from 4 logs, but only 3 logs: 1 missing
			eq(h, steps.get(0).batchesTotal, 4, "plank batches");
			eq(h, steps.get(1).batchesTotal, 2, "chest batches");
			eq(h, plan.missing().getOrDefault(new ItemStack(Items.OAK_LOG), 0), 1, "missing logs");
		});
	}

	/** Orders survive a save and load of the world data. */
	@GameTest(template = T, timeoutTicks = 200)
	public static void ordersSaveAndLoad(GameTestHelper h) {
		Rig rig = Rig.build(h, Blocks.FURNACE);
		rig.processing(0, Items.RAW_IRON, 1, Items.IRON_INGOT, 1);
		h.succeedWhen(() -> {
			h.assertTrue(rig.seesCraftable(Items.IRON_INGOT), "not craftable yet");
			CraftOrder o = rig.order(Items.IRON_INGOT, 5);
			o.top().batchesSent = 3;
			o.top().arrived = 2;
			CompoundTag tag = rig.orders().save(new CompoundTag());
			OrderManager loaded = OrderManager.load(tag);
			CraftOrder back = loaded.all().stream().filter(x -> x.id == o.id).findFirst().orElseThrow();
			eq(h, back.amount, 5, "amount");
			h.assertTrue(back.item.is(Items.IRON_INGOT), "item");
			eq(h, back.top().batchesSent, 3, "sent");
			eq(h, back.top().arrived, 2, "arrived");
			eq(h, back.top().source, o.top().source, "source");
			rig.orders().cancel(o.id, rig.terminalNetworks(), h.getLevel().getGameTime());
		});
	}

	/** Book + Pattern Provider makes the Pattern Handbook, and the provider stays in the grid. */
	@GameTest(template = T)
	public static void handbookRecipeKeepsCatalyst(GameTestHelper h) {
		ItemStack provider = new ItemStack(ProviderContent.PROVIDER_ITEM.get());
		var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
			@Override
			public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(net.minecraft.world.entity.player.Player p) {
				return true;
			}
		};
		var input = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 2, 1);
		input.setItem(0, new ItemStack(Items.BOOK));
		input.setItem(1, provider);
		var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
			.orElseThrow(() -> new GameTestAssertException("no recipe for book + provider"));
		ItemStack result = recipe.assemble(input, h.getLevel().registryAccess());
		h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("patchouli:guide_book"),
			"result is " + result);
		h.assertTrue(String.valueOf(result.getTag()).contains("tomsapplicableenergies:pattern_handbook"), "book id: " + result.getTag());
		var remaining = recipe.getRemainingItems(input);
		h.assertTrue(remaining.get(0).isEmpty(), "book must be used up");
		h.assertTrue(remaining.get(1).is(ProviderContent.PROVIDER_ITEM.get()), "provider must stay, got " + remaining.get(1));
		h.succeed();
	}
}
