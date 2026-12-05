package dev.travelboy.tomsapplicableenergies.gametest;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.ConnectedInputHandler;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.block.IInventoryCable;
import com.tom.storagemod.block.InventoryCableConnectorBlock;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;
import dev.travelboy.tomsapplicableenergies.provider.Pattern;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlock;
import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlockEntity;
import dev.travelboy.tomsapplicableenergies.provider.ProviderContent;

import net.createmod.catnip.math.Pointing;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dev-only {@code /taeshowcase}: clears the area around the world origin and builds a labelled factory. Tom's
 * storage with its terminals, one Inventory Cable running past four stations, and at each station a Pattern Provider
 * on the cable facing its machine: a furnace, a crafting table, a 3x3 grid of mechanical crafters and a basin with a
 * mixer. Patterns chain across stations (raw iron to ingot to nuggets to andesite alloy). Run it again to rebuild
 * everything as new.
 */
@Mod.EventBusSubscriber(modid = TomsApplicableEnergies.MOD_ID)
public final class ShowcaseCommand {
	private ShowcaseCommand() {}

	static final String TAG = "tcc_showcase";
	/** Ground level of a default superflat world. */
	static BlockPos ORIGIN = new BlockPos(0, -60, 0);

	@SubscribeEvent
	public static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("taeshowcase").requires(s -> s.hasPermission(2))
			.executes(ctx -> {
				build(ctx.getSource(), new BlockPos(0, -60, 0), true);
				return 1;
			})
			.then(Commands.argument("origin", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).executes(ctx -> {
				build(ctx.getSource(), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(ctx, "origin"), true);
				return 1;
			})));
	}

	static BlockPos p(int x, int y, int z) {
		return ORIGIN.offset(x, y, z);
	}

	/** Builds the showcase with its origin (ground level, superflat) at {@code origin}; {@code standalone} also sets the spawn and hands out the kit. */
	public static void build(CommandSourceStack source, BlockPos origin, boolean standalone) {
		ORIGIN = origin;
		ServerLevel level = source.getServer().overworld();
		clear(level, source);

		// --- Tom's storage: barrels around an Inventory Connector, two terminals -----------------------------
		set(level, p(2, 0, -1), Content.connector.get().defaultBlockState());
		barrel(level, p(1, 0, -1), new ItemStack(Items.RAW_IRON, 32), new ItemStack(Items.COBBLESTONE, 32),
			new ItemStack(Items.COAL, 16));
		barrel(level, p(2, 1, -1), new ItemStack(Items.SAND, 16), new ItemStack(Items.OAK_LOG, 16));
		barrel(level, p(2, 0, -2), new ItemStack(Items.ANDESITE, 32));
		set(level, p(2, 0, 0), Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));
		set(level, p(3, 0, 0), Content.craftingTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));

		// --- One cable from the connector past every station ---------------------------------------------------
		// (on 1.20.1 a terminal faces the connector or an Inventory Cable Connector: the cable starts with one, facing
		// the Crafting Terminal)
		for (int x = 4; x <= 21; x++)
			cable(level, p(x, 0, -1));
		set(level, p(3, 0, -1), Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.SOUTH));

		// --- Station 1: furnace, provider on top facing down -------------------------------------------------
		set(level, p(6, 0, -2), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
		((AbstractFurnaceBlockEntity) level.getBlockEntity(p(6, 0, -2))).setItem(1, new ItemStack(Items.COAL, 64));
		cable(level, p(6, 1, -1));
		PatternProviderBlockEntity furnace = provider(level, p(6, 1, -2), Direction.DOWN, true);
		processing(furnace.patterns[0], List.of(stack(Items.RAW_IRON, 1)), List.of(stack(Items.IRON_INGOT, 1)));
		processing(furnace.patterns[1], List.of(stack(Items.COBBLESTONE, 1)), List.of(stack(Items.STONE, 1)));
		processing(furnace.patterns[2], List.of(stack(Items.STONE, 1)), List.of(stack(Items.SMOOTH_STONE, 1)));
		processing(furnace.patterns[3], List.of(stack(Items.SAND, 1)), List.of(stack(Items.GLASS, 1)));
		furnace.patternsChanged();

		// --- Station 2: crafting table, provider on top facing down (crafts on the spot) ----------------------
		set(level, p(9, 0, -2), Blocks.CRAFTING_TABLE.defaultBlockState());
		cable(level, p(9, 1, -1));
		PatternProviderBlockEntity table = provider(level, p(9, 1, -2), Direction.DOWN, false);
		Item L = Items.OAK_LOG, W = Items.OAK_PLANKS, S = Items.STICK, C = Items.COAL;
		crafting(level, table.patterns[0], L, null, null, null, null, null, null, null, null);
		crafting(level, table.patterns[1], W, null, null, W, null, null, null, null, null);
		crafting(level, table.patterns[2], W, W, W, W, null, W, W, W, W);
		crafting(level, table.patterns[3], C, null, null, S, null, null, null, null, null);
		table.patternsChanged();

		// --- Station 3: 3x3 mechanical crafters, provider at the grid's lower left facing it -----------------
		List<BlockPos> crafters = new ArrayList<>();
		for (int y = 2; y >= 0; y--)
			for (int x = 12; x <= 14; x++) {
				BlockPos c = p(x, y, -3);
				Direction to = x == 12 ? (y == 0 ? Direction.WEST : Direction.DOWN) : Direction.WEST;
				set(level, c, crafter(to));
				crafters.add(c);
			}
		MechanicalCrafterBlockEntity controller = (MechanicalCrafterBlockEntity) level.getBlockEntity(crafters.get(0));
		ConnectedInputHandler.initAndAddAll(level, controller, crafters.subList(1, crafters.size()));
		controller.setChanged();
		controller.connectivityChanged();
		set(level, p(15, 1, -3), AllBlocks.COGWHEEL.getDefaultState().setValue(CogWheelBlock.AXIS, Direction.Axis.Z));
		motor(level, p(15, 1, -4), Direction.SOUTH, 64);
		cable(level, p(11, 0, -2));
		PatternProviderBlockEntity grid = provider(level, p(11, 0, -3), Direction.EAST, false);
		Item I = Items.IRON_INGOT;
		crafting(level, grid.patterns[0], I, null, I, null, I, null, null, null, null);
		crafting(level, grid.patterns[1], I, null, null, null, null, null, null, null, null);
		crafting(level, grid.patterns[2], null, I, null, I, null, null, null, null, null);
		crafting(level, grid.patterns[3], I, I, I, I, I, I, null, null, null);
		grid.patternsChanged();

		// --- Station 4: basin and mixer, provider beside the basin --------------------------------------------
		set(level, p(18, 0, -2), AllBlocks.BASIN.getDefaultState());
		set(level, p(18, 2, -2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
		set(level, p(19, 2, -2), AllBlocks.COGWHEEL.getDefaultState().setValue(CogWheelBlock.AXIS, Direction.Axis.Y));
		motor(level, p(19, 3, -2), Direction.DOWN, 64);
		// Pull is off here: the basin pours the alloy into a chute beside it, down into an Inventory Cable Connector
		// (facing down into the ground, so it links no inventory of its own), and the order still sees it arrive in storage
		PatternProviderBlockEntity mixer = provider(level, p(17, 0, -2), Direction.EAST, false);
		set(level, p(19, -1, -2), AllBlocks.CHUTE.getDefaultState());
		set(level, p(19, -2, -2), Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.DOWN));
		cable(level, p(19, -2, -1));
		cable(level, p(19, -1, -1));
		processing(mixer.patterns[0], List.of(stack(Items.ANDESITE, 1), stack(Items.IRON_NUGGET, 1)),
			List.of(stack(AllItems.ANDESITE_ALLOY.get(), 1)));
		mixer.patternsChanged();

		// --- Station 5: a 5x5 grid of mechanical crafters for a Mechanical pattern (Crushing Wheel) ------------
		List<BlockPos> big = new ArrayList<>();
		for (int y = 4; y >= 0; y--)
			for (int x = 22; x <= 26; x++) {
				BlockPos c = p(x, y, -2);
				Direction to = x == 22 ? (y == 0 ? Direction.WEST : Direction.DOWN) : Direction.WEST;
				set(level, c, crafter(to));
				big.add(c);
			}
		MechanicalCrafterBlockEntity bigController = (MechanicalCrafterBlockEntity) level.getBlockEntity(big.get(0));
		ConnectedInputHandler.initAndAddAll(level, bigController, big.subList(1, big.size()));
		bigController.setChanged();
		bigController.connectivityChanged();
		set(level, p(27, 2, -2), AllBlocks.COGWHEEL.getDefaultState().setValue(CogWheelBlock.AXIS, Direction.Axis.Z));
		motor(level, p(27, 2, -3), Direction.SOUTH, 128);
		PatternProviderBlockEntity wheel = provider(level, p(21, 0, -2), Direction.EAST, false);
		Item A = AllItems.ANDESITE_ALLOY.get(), P = Items.OAK_PLANKS, T = Items.STONE;
		Item[][] rows = {
			{ null, A, A, A, null },
			{ A, A, P, A, A },
			{ A, P, T, P, A },
			{ A, A, P, A, A },
			{ null, A, A, A, null } };
		Pattern wp = wheel.patterns[0];
		wp.clear();
		wp.mode = Pattern.Mode.MECHANICAL;
		for (int r = 0; r < 5; r++)
			for (int c = 0; c < 5; c++)
				if (rows[r][c] != null) {
					wp.inputs[r * 9 + c] = new ItemStack(rows[r][c]);
					wp.inputAmounts[r * 9 + c] = 1;
				}
		wp.outputs[0] = new ItemStack(AllBlocks.CRUSHING_WHEEL.get());
		wp.outputAmounts[0] = 2;
		wheel.patternsChanged();

		joinCables(level);
		labels(level, source);
		if (!standalone)
			return;
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
		for (String c : new String[] { "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "time set noon",
			"weather clear", String.format("setworldspawn %d %d %d", ORIGIN.getX() + 9, ORIGIN.getY(), ORIGIN.getZ() + 8) })
			run(quiet, c);
		ServerPlayer player = source.getPlayer();
		if (player != null)
			kit(source, player);
	}

	// =====================================================================================================
	// Labels
	// =====================================================================================================

	private static void labels(ServerLevel level, CommandSourceStack source) {
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();

		text(quiet, 2.0, 2.4, 0.9, "1. Tom's Storage",
			"The barrels hold your items. The Inventory",
			"Connector joins every inventory touching it",
			"into one storage. Open the Storage Terminal:",
			"dimmed items marked Craft can be ordered.");
		text(quiet, 4.5, 0.8, 0.2, "2. The Cable",
			"Inventory Cable carries the storage",
			"to every Pattern Provider along it.");
		text(quiet, 6.5, 2.6, -1.5, "Furnace",
			"Pattern Provider on top, facing down.",
			"Processing patterns: raw iron > ingot,",
			"cobble > stone > smooth stone, sand > glass.",
			"Pull is on: it takes results back out.");
		text(quiet, 9.5, 2.6, -1.5, "Crafting Table",
			"A provider facing a Crafting Table",
			"crafts its patterns on the spot:",
			"planks, sticks, chest, torches.");
		text(quiet, 13.5, 3.6, -2.5, "Mechanical Crafters",
			"The provider on the left fills the 3x3",
			"grid, one ingredient per crafter. The last",
			"crafter points back into the provider,",
			"which puts the result into storage.",
			"Patterns: bucket, nuggets, shears, iron bars.");
		text(quiet, 24.5, 6.6, -1.5, "Large Mechanical Crafters",
			"A 5x5 grid joined with a wrench. The provider",
			"on the left holds a Mechanical pattern: a grid",
			"of up to 9x9, set in its large grid editor.",
			"Order a Crushing Wheel: it needs alloy from",
			"the mixer, planks and stone from the others.");
		text(quiet, 17.5, 3.8, -1.5, "Mixer",
			"The provider fills the basin with",
			"andesite and an iron nugget. The mixer",
			"makes andesite alloy. Pull is off: the",
			"basin pours it into the chute beside it,",
			"down into an Inventory Cable Connector.",
			"Results may come back any way into storage.");
		text(quiet, 10.0, 1.4, 1.5, "3. Pattern Providers",
			"Each provider sits on the cable and faces one",
			"machine. Right-click one to see its patterns:",
			"what goes in and what comes out. The terminal",
			"lists everything the providers can make.");
		text(quiet, 6.0, 2.6, 4.5, "Tom's Creative Crafting Showcase",
			"Read the Pattern Handbook on the lectern first.",
			"Then open the Storage Terminal and click a",
			"dimmed item marked Craft. Try Andesite Alloy:",
			"furnace, then crafters, then the mixer.",
			String.format("Rebuild: /taeshowcase %d %d %d", ORIGIN.getX(), ORIGIN.getY(), ORIGIN.getZ()),
			"(the whole combined world: /tccshowcase all)");

		set(level, p(5, 0, 5), Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
		LecternBlock.tryPlaceBook(null, level, p(5, 0, 5), level.getBlockState(p(5, 0, 5)), ledger());
	}

	private static void text(CommandSourceStack quiet, double x, double y, double z, String title, String... lines) {
		MutableComponent c = Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
		for (String line : lines)
			c.append(Component.literal("\n" + line).withStyle(s -> s.withBold(false).withColor(ChatFormatting.WHITE)));
		String json = Component.Serializer.toJson(c);
		Vec3 at = Vec3.atLowerCornerOf(ORIGIN).add(x, y, z);
		run(quiet, String.format(java.util.Locale.ROOT,
			"summon text_display %.2f %.2f %.2f {Tags:[\"%s\"],billboard:\"center\",line_width:400,see_through:0b,"
				+ "background:1342177280,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
				+ "translation:[0f,0f,0f],scale:[0.7f,0.7f,0.7f]},text:%s}", at.x, at.y, at.z, TAG, StringTag.quoteAndEscape(json)));
	}

	/** The Pattern Handbook (Patchouli is only a runtime dependency, so it is looked up by id). */
	static ItemStack ledger() {
		ItemStack book = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("patchouli", "guide_book")));
		book.getOrCreateTag().putString("patchouli:book", TomsApplicableEnergies.MOD_ID + ":pattern_handbook");
		return book;
	}

	private static void kit(CommandSourceStack source, ServerPlayer player) {
		player.getInventory().clearContent();
		player.getInventory().add(ledger());
		give(player, ProviderContent.PROVIDER_ITEM.get(), 4);
		give(player, Content.invCable.get().asItem(), 32);
		give(player, Blocks.FURNACE, 2);
		give(player, Blocks.CRAFTING_TABLE, 1);
		give(player, AllBlocks.MECHANICAL_CRAFTER.asItem(), 9);
		give(player, AllItems.WRENCH.get(), 1);
		give(player, AllItems.GOGGLES.get(), 1);
		player.teleportTo(source.getServer().overworld(), ORIGIN.getX() + 9.5, ORIGIN.getY(), ORIGIN.getZ() + 9.5, 180f, 10f);
	}

	private static void give(ServerPlayer player, ItemLike item, int count) {
		player.getInventory().add(new ItemStack(item, count));
	}

	// =====================================================================================================
	// Building helpers
	// =====================================================================================================

	private static PatternProviderBlockEntity provider(ServerLevel level, BlockPos pos, Direction facing, boolean pull) {
		set(level, pos, ProviderContent.PROVIDER.get().defaultBlockState().setValue(PatternProviderBlock.FACING, facing));
		PatternProviderBlockEntity be = (PatternProviderBlockEntity) level.getBlockEntity(pos);
		be.pullResults = pull;
		return be;
	}

	private static ItemStack stack(ItemLike item, int count) {
		return new ItemStack(item, count);
	}

	private static void processing(Pattern p, List<ItemStack> in, List<ItemStack> out) {
		p.clear();
		p.mode = Pattern.Mode.PROCESSING;
		for (int i = 0; i < in.size(); i++) {
			p.inputs[i] = in.get(i).copyWithCount(1);
			p.inputAmounts[i] = in.get(i).getCount();
		}
		for (int i = 0; i < out.size(); i++) {
			p.outputs[i] = out.get(i).copyWithCount(1);
			p.outputAmounts[i] = out.get(i).getCount();
		}
	}

	/** A crafting pattern from 9 cells, row by row (null for an empty cell). */
	private static void crafting(ServerLevel level, Pattern p, Item... grid) {
		p.clear();
		p.mode = Pattern.Mode.CRAFTING;
		for (int i = 0; i < 9; i++) {
			p.inputs[i] = grid[i] == null ? ItemStack.EMPTY : new ItemStack(grid[i]);
			p.inputAmounts[i] = grid[i] == null ? 0 : 1;
		}
		p.updateCraftingOutput(level);
	}

	private static void clear(ServerLevel level, CommandSourceStack source) {
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
		run(quiet, "kill @e[type=text_display,tag=" + TAG + "," + String.format("x=%d,y=%d,z=%d,dx=36,dy=12,dz=20", ORIGIN.getX() + (-6), ORIGIN.getY() - 2, ORIGIN.getZ() + (-8)) + "]");
		// orders from an earlier build would compete for the new build's results
		dev.travelboy.tomsapplicableenergies.order.OrderManager orders = dev.travelboy.tomsapplicableenergies.order.OrderManager.get(source.getServer());
		orders.all().clear();
		orders.setDirty();
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, -1, -8), p(30, 9, 12)))
			if (level.getBlockEntity(pos) instanceof Container c)
				c.clearContent();
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, 0, -8), p(24, 9, 12)))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, -1, -8), p(30, -1, 12)))
			level.setBlock(pos, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2 | 16);
		run(quiet, String.format("kill @e[type=item,x=%d,y=%d,z=%d,dx=37,dy=12,dz=21]", ORIGIN.getX() - 6, ORIGIN.getY() - 2,
			ORIGIN.getZ() - 8));
		run(quiet, "kill @e[type=create:package," + String.format("x=%d,y=%d,z=%d,dx=36,dy=12,dz=20", ORIGIN.getX() + (-6), ORIGIN.getY() - 2, ORIGIN.getZ() + (-8)) + "]");
	}

	private static void run(CommandSourceStack source, String command) {
		source.getServer().getCommands().performPrefixedCommand(source, command);
	}

	private static void set(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, 3);
	}

	/** Blocks set here keep their default shape: join the Tom's cables up as if they had been placed by hand. */
	private static void joinCables(ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, -2, -8), p(30, 9, 12))) {
			BlockState st = level.getBlockState(pos);
			if (st.getBlock() instanceof IInventoryCable && st.getBlock() != Content.connector.get())
				set(level, pos.immutable(), net.minecraft.world.level.block.Block.updateFromNeighbourShapes(st, level, pos));
		}
	}

	private static void cable(ServerLevel level, BlockPos pos) {
		set(level, pos, Content.invCable.get().defaultBlockState());
	}

	private static void barrel(ServerLevel level, BlockPos pos, ItemStack... items) {
		set(level, pos, Blocks.BARREL.defaultBlockState());
		Container c = (Container) level.getBlockEntity(pos);
		for (int n = 0; n < items.length; n++)
			c.setItem(n, items[n]);
		c.setChanged();
	}

	private static void motor(ServerLevel level, BlockPos pos, Direction facing, int rpm) {
		set(level, pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
		ScrollValueBehaviour speed = BlockEntityBehaviour.get(level, pos, ScrollValueBehaviour.TYPE);
		if (speed != null)
			speed.setValue(rpm);
	}

	/** A crafter facing south (front towards the viewer) that passes items towards {@code target}. */
	private static BlockState crafter(Direction target) {
		BlockState base = AllBlocks.MECHANICAL_CRAFTER.getDefaultState()
			.setValue(MechanicalCrafterBlock.HORIZONTAL_FACING, Direction.SOUTH);
		for (Pointing pointing : Pointing.values()) {
			BlockState s = base.setValue(MechanicalCrafterBlock.POINTING, pointing);
			if (MechanicalCrafterBlock.getTargetDirection(s) == target)
				return s;
		}
		throw new IllegalStateException("no crafter pointing towards " + target);
	}
}
