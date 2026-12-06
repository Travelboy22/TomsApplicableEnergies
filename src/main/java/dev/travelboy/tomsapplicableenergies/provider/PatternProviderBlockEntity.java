package dev.travelboy.tomsapplicableenergies.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tom.storagemod.block.entity.IInventoryConnector;
import com.tom.storagemod.inventory.IInventoryAccess;

import dev.travelboy.tomsapplicableenergies.Config;
import dev.travelboy.tomsapplicableenergies.api.FireResult;
import dev.travelboy.tomsapplicableenergies.order.OrderManager;
import dev.travelboy.tomsapplicableenergies.api.RecipeSource;
import dev.travelboy.tomsapplicableenergies.api.StepKey;
import dev.travelboy.tomsapplicableenergies.toms.StorageNetworks;
import dev.travelboy.tomsapplicableenergies.toms.TerminalLinks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Holds up to 9 patterns. When an order runs one of them, the provider takes the ingredients straight out of the
 * Tom's storage it is cabled to and puts them into the machine it faces, the same way a Create packager unpacks a
 * package (so furnaces, basins and mechanical crafters all work). A crafting table in front crafts on the spot.
 * Results come back either by pulling them out of the machine or by being pushed into the provider.
 */
public class PatternProviderBlockEntity extends BlockEntity implements MenuProvider {
	public static final int PATTERNS = 9;
	private static final String DATA_KEY = "TccPatterns";

	public final Pattern[] patterns = new Pattern[PATTERNS];
	public boolean pullResults = Config.defaultPull();
	public boolean blocking = Config.defaultBlocking();

	@Nullable
	private IInventoryConnector connector;
	@Nullable
	private UUID storageId;
	private int ticks;
	/** Items crafted on the spot during a push: reported to orders on the next tick, after the batch is counted. */
	private final List<ItemStack> pendingArrivals = new ArrayList<>();
	public final IItemHandler inserter = new Inserter();

	public PatternProviderBlockEntity(BlockPos pos, BlockState state) {
		super(ProviderContent.PROVIDER_BE.get(), pos, state);
		for (int i = 0; i < PATTERNS; i++)
			patterns[i] = new Pattern();
	}

	// ---------------------------------------------------------------------------------------------- ticking

	public void serverTick() {
		ProviderRegistry.add(this);
		if (!pendingArrivals.isEmpty()) {
			List<ItemStack> done = new ArrayList<>(pendingArrivals);
			pendingArrivals.clear();
			// put in during a push, which the order counts around itself: report without marking
			UUID id = storageId();
			if (id != null)
				for (ItemStack s : done)
					OrderManager.onArrival(id, s, s.getCount());
		}
		if (ticks++ % 20 == 0 || connector == null)
			refreshConnector();
		if (pullResults && ticks % Config.PULL_INTERVAL.get() == 0)
			pullResults();
		if (ticks % 20 == 0) {
			updateModeState();
			updateCrafterShape();
		}
	}

	/**
	 * The Mechanical Crafter grid in front, if any: rows, columns, and whether it is a full rectangle (0 rows when there
	 * is none). Synced to the client, where the Mechanical editor shows the grid's shape.
	 */
	public int crafterRows, crafterCols;
	public boolean crafterRect;

	private void updateCrafterShape() {
		int[] shape = CREATE ? dev.travelboy.tomsapplicableenergies.compat.CreateUnpacking.layout(level, targetPos()) : null;
		int rows = shape == null ? 0 : shape[0], cols = shape == null ? 0 : shape[1];
		boolean rect = shape != null && shape[2] == 1;
		if (rows == crafterRows && cols == crafterCols && rect == crafterRect)
			return;
		crafterRows = rows;
		crafterCols = cols;
		crafterRect = rect;
		setChanged();
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	private void refreshConnector() {
		connector = null;
		storageId = null;
		for (IInventoryConnector c : TerminalLinks.connectorsFor(level, worldPosition)) {
			connector = c;
			storageId = StorageNetworks.idOf(c);
			break;
		}
	}

	@Nullable
	public UUID storageId() {
		if (storageId == null && level != null && !level.isClientSide)
			refreshConnector();
		return storageId;
	}

	@Nullable
	private IInventoryAccess access() {
		IInventoryConnector c = connector;
		if (c == null || ((BlockEntity) c).isRemoved() || !c.hasConnectedInventories())
			return null;
		return c.getMergedHandler();
	}

	public Direction facing() {
		return getBlockState().getValue(PatternProviderBlock.FACING);
	}

	public BlockPos targetPos() {
		return worldPosition.relative(facing());
	}

	@Nullable
	private IItemHandler targetItems() {
		return level.getCapability(Capabilities.ItemHandler.BLOCK, targetPos(), null);
	}

	// ---------------------------------------------------------------------------------------------- order source

	@Nullable
	public RecipeSource source(int index) {
		if (index < 0 || index >= PATTERNS || !patterns[index].isComplete() || storageId() == null)
			return null;
		return new PatternSource(index);
	}

	public List<RecipeSource> sources() {
		List<RecipeSource> out = new ArrayList<>();
		for (int i = 0; i < PATTERNS; i++) {
			RecipeSource s = source(i);
			if (s != null)
				out.add(s);
		}
		return out;
	}

	private final class PatternSource implements RecipeSource {
		private final int index;

		PatternSource(int index) {
			this.index = index;
		}

		private Pattern pattern() {
			return patterns[index];
		}

		@Override
		public StepKey key() {
			return new PatternKey(level.dimension(), worldPosition, index);
		}

		@Override
		public UUID network() {
			UUID id = storageId();
			return id == null ? new UUID(0, 0) : id;
		}

		@Override
		public ItemStack output() {
			return pattern().mainOutput().copyWithCount(1);
		}

		@Override
		public int perBatch() {
			return Math.max(1, pattern().mainOutput().getCount());
		}

		@Override
		public List<Ingredient> ingredients() {
			List<Ingredient> out = new ArrayList<>();
			for (ItemStack in : pattern().mergedInputs())
				out.add(new Ingredient(network(), in.copyWithCount(1), in.getCount(), null));
			return out;
		}

		@Override
		public boolean valid() {
			return !isRemoved() && pattern().isComplete();
		}

		@Override
		public FireResult fire(int batches) {
			return push(pattern(), batches);
		}
	}

	// ---------------------------------------------------------------------------------------------- pushing

	FireResult push(Pattern p, int batches) {
		if (!dev.travelboy.tomsapplicableenergies.compat.kubejs.KubeCompat.patternRun(level, worldPosition, p.mainOutput(),
			p.mode.name().toLowerCase(java.util.Locale.ROOT), batches))
			return new FireResult.Broken("script");
		IInventoryAccess storage = access();
		if (storage == null)
			return new FireResult.Broken("storage");
		BlockPos tpos = targetPos();
		BlockState target = level.getBlockState(tpos);
		boolean table = p.mode == Pattern.Mode.CRAFTING && Config.craftOnTheSpot() && isCraftingStation(target);
		if (target.isAir())
			return new FireResult.Broken("target");

		int sent = 0;
		for (int b = 0; b < batches; b++) {
			List<ItemStack> need = p.mergedInputs();
			List<ItemStack> missing = new ArrayList<>();
			for (ItemStack s : need) {
				int have = StorageNetworks.count(storage, s);
				if (have < s.getCount())
					missing.add(s.copyWithCount(s.getCount() - have));
			}
			if (!missing.isEmpty())
				return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Missing(missing);
			if (!table && blocking && targetHoldsInputs())
				return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Busy();

			if (table) {
				if (!craftOnTable(p, storage, need))
					return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Broken("recipe");
				sent++;
				continue;
			}

			if (p.mode == Pattern.Mode.MECHANICAL && !CREATE)
				return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Broken("target");
			Direction side = facing().getOpposite();
			if (!fill(tpos, target, side, copies(need), p, true))
				return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Busy();

			List<ItemStack> taken = take(storage, need);
			if (taken == null) // storage changed between counting and taking: try again next time
				return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Busy();
			// filling only reports success when everything went in (Create's handlers may not shrink the list), so
			// after a success nothing is handed back; after a failure everything taken goes back to storage
			if (!fill(tpos, target, side, copies(taken), p, false)) {
				for (ItemStack t : taken)
					giveBack(storage, t);
				return sent > 0 ? new FireResult.Sent(sent) : new FireResult.Busy();
			}
			sent++;
		}
		setChanged();
		return new FireResult.Sent(sent);
	}

	/**
	 * Puts the items into the machine. With Create installed this goes through Create's unpacking handlers, which
	 * also fill basins and 3x3 mechanical crafters; without it the items go into the machine's inventory as they are.
	 */
	private boolean fill(BlockPos tpos, BlockState target, Direction side, List<ItemStack> items, Pattern p, boolean simulate) {
		if (CREATE) {
			if (p.mode == Pattern.Mode.MECHANICAL)
				return dev.travelboy.tomsapplicableenergies.compat.CreateUnpacking.unpackLarge(level, tpos, target, side, items, p.inputs,
					simulate);
			List<ItemStack> grid = null;
			if (p.mode == Pattern.Mode.CRAFTING) {
				grid = new ArrayList<>();
				for (int i = 0; i < Pattern.SMALL; i++)
					grid.add(p.inputs[i].isEmpty() ? ItemStack.EMPTY : p.inputs[i].copyWithCount(1));
			}
			return dev.travelboy.tomsapplicableenergies.compat.CreateUnpacking.unpack(level, tpos, target, side, items, grid, simulate);
		}
		IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, tpos, side);
		if (h == null)
			return false;
		if (simulate) {
			for (ItemStack s : items)
				if (!net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(h, s.copy(), true).isEmpty())
					return false;
			return true;
		}
		for (ItemStack s : items)
			net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(h, s.copy(), false);
		return true;
	}

	public static final boolean CREATE = net.neoforged.fml.ModList.get().isLoaded("create");

	/** Blocks a provider with a Crafting pattern crafts at on the spot (data: tags/block/crafting_stations.json). */
	public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> CRAFTING_STATIONS = net.minecraft.tags.TagKey.create(
		net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tomsapplicableenergies", "crafting_stations"));

	/**
	 * Whether a provider crafts on the spot when facing this block: anything in the tag, or any block built on the
	 * vanilla crafting table (TerraFirmaCraft's workbenches and similar tables from other mods extend it).
	 */
	public static boolean isCraftingStation(BlockState state) {
		return state.is(CRAFTING_STATIONS) || state.getBlock() instanceof net.minecraft.world.level.block.CraftingTableBlock;
	}

	private boolean craftOnTable(Pattern p, IInventoryAccess storage, List<ItemStack> need) {
		CraftingInput input = p.craftingInput();
		RecipeHolder<CraftingRecipe> recipe = p.findCraftingRecipe(level).orElse(null);
		if (recipe == null)
			return false;
		ItemStack result = recipe.value().assemble(input, level.registryAccess());
		if (result.isEmpty())
			return false;
		NonNullList<ItemStack> remaining = recipe.value().getRemainingItems(input);
		List<ItemStack> taken = take(storage, need);
		if (taken == null)
			return false;
		ItemStack copy = result.copy();
		ItemStack rest = insert(storage, result.copy(), false);
		int moved = copy.getCount() - rest.getCount();
		if (moved > 0)
			pendingArrivals.add(copy.copyWithCount(moved));
		for (ItemStack r : remaining)
			if (!r.isEmpty())
				giveBack(storage, r.copy());
		return true;
	}

	/** Takes exactly these stacks out of storage, or nothing (returning what was taken) if one runs short. */
	@Nullable
	private static List<ItemStack> take(IInventoryAccess storage, List<ItemStack> need) {
		List<ItemStack> taken = new ArrayList<>();
		for (ItemStack s : need) {
			ItemStack got = extract(storage, s, s.getCount());
			if (got.getCount() < s.getCount()) {
				giveBack(storage, got);
				for (ItemStack t : taken)
					giveBack(storage, t);
				return null;
			}
			taken.add(got);
		}
		return taken;
	}

	/**
	 * Takes up to {@code amount} of this item out of the storage through its live item handler (the same view the
	 * count uses), so a count and the take that follows always agree.
	 */
	private static ItemStack extract(IInventoryAccess storage, ItemStack item, int amount) {
		IItemHandler h = storage.getPlatformHandler();
		ItemStack out = ItemStack.EMPTY;
		for (int i = 0; i < h.getSlots() && amount > 0; i++) {
			ItemStack in = h.getStackInSlot(i);
			if (!ItemStack.isSameItemSameComponents(in, item))
				continue;
			ItemStack got = h.extractItem(i, Math.min(amount, in.getCount()), false);
			if (got.isEmpty())
				continue;
			amount -= got.getCount();
			if (out.isEmpty())
				out = got.copy();
			else
				out.grow(got.getCount());
		}
		return out;
	}

	/** Puts a stack into the storage through its live item handler; returns what did not fit. */
	private static ItemStack insert(IInventoryAccess storage, ItemStack stack, boolean simulate) {
		return net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(storage.getPlatformHandler(), stack, simulate);
	}

	private static void giveBack(IInventoryAccess storage, ItemStack stack) {
		while (!stack.isEmpty()) {
			ItemStack part = stack.split(Math.min(stack.getCount(), stack.getMaxStackSize()));
			ItemStack rest = insert(storage, part, false);
			if (!rest.isEmpty())
				break; // storage full: the rest is lost rather than duplicated
		}
	}

	private static List<ItemStack> copies(List<ItemStack> stacks) {
		List<ItemStack> out = new ArrayList<>();
		for (ItemStack s : stacks) {
			// split into normal stacks: handlers insert stack by stack
			int left = s.getCount();
			while (left > 0) {
				int n = Math.min(left, s.getMaxStackSize());
				out.add(s.copyWithCount(n));
				left -= n;
			}
		}
		return out;
	}

	private boolean targetHoldsInputs() {
		IItemHandler h = targetItems();
		if (h == null)
			return false;
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (s.isEmpty())
				continue;
			for (Pattern p : patterns)
				if (p.uses(s) && !p.makes(s))
					return true;
		}
		return false;
	}

	// ---------------------------------------------------------------------------------------------- results

	/**
	 * Takes finished items out of the machine through its bottom face, like a hopper under it would: a furnace only
	 * gives its output slot there, so an item that is both a result and an ingredient (stone) is not pulled back out
	 * of the input slot.
	 */
	private void pullResults() {
		IInventoryAccess storage = access();
		IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, targetPos(), Direction.DOWN);
		if (h == null)
			h = targetItems();
		if (storage == null || h == null)
			return;
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (s.isEmpty() || !isOutput(s))
				continue;
			ItemStack can = h.extractItem(i, s.getCount(), true);
			if (can.isEmpty())
				continue;
			ItemStack rest = insert(storage, can.copy(), false);
			int moved = can.getCount() - rest.getCount();
			if (moved > 0) {
				h.extractItem(i, moved, false);
				arrived(can, moved);
			}
		}
	}

	private boolean isOutput(ItemStack s) {
		for (Pattern p : patterns)
			if (p.isComplete() && p.makes(s))
				return true;
		return false;
	}

	/** Results this provider moved into the storage: counted for orders now, and marked so the storage watch skips them. */
	private void arrived(ItemStack stack, int amount) {
		UUID id = storageId();
		if (id != null) {
			OrderManager.onArrival(id, stack, amount);
			OrderManager.alreadyReported(id, stack, amount);
		}
	}

	/** Anything inserted into the provider (by a hopper, chute or crafter) goes into storage. */
	private final class Inserter implements IItemHandler {
		@Override public int getSlots() { return 1; }
		@Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
		@Override public int getSlotLimit(int slot) { return 64; }
		@Override public boolean isItemValid(int slot, ItemStack stack) { return true; }
		@Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (level == null || level.isClientSide || stack.isEmpty())
				return stack;
			IInventoryAccess storage = access();
			if (storage == null)
				return stack;
			if (simulate)
				return insert(storage, stack.copy(), true);
			ItemStack copy = stack.copy();
			ItemStack rest = insert(storage, stack.copy(), false);
			int moved = copy.getCount() - rest.getCount();
			if (moved > 0)
				arrived(copy, moved);
			return rest;
		}
	}

	// ---------------------------------------------------------------------------------------------- editing

	/** Called after a pattern changed on the server. */
	public void patternsChanged() {
		for (Pattern p : patterns)
			p.updateCraftingOutput(level);
		updateModeState();
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	/** Shows on the back of the block whether this provider processes, crafts or does both. */
	private void updateModeState() {
		if (level == null || level.isClientSide)
			return;
		boolean processing = false, crafting = false;
		for (Pattern p : patterns) {
			if (!p.isComplete())
				continue;
			if (p.mode == Pattern.Mode.PROCESSING)
				processing = true;
			else
				crafting = true;
		}
		ProviderMode mode = processing && crafting ? ProviderMode.MIXED : processing ? ProviderMode.PROCESSING
			: crafting ? ProviderMode.CRAFTING : ProviderMode.NONE;
		BlockState state = getBlockState();
		if (state.hasProperty(PatternProviderBlock.MODE) && state.getValue(PatternProviderBlock.MODE) != mode)
			level.setBlock(worldPosition, state.setValue(PatternProviderBlock.MODE, mode), 3);
	}

	// ---------------------------------------------------------------------------------------------- menu

	@Override
	public Component getDisplayName() {
		return Component.translatable("block.tomsapplicableenergies.pattern_provider");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new PatternProviderMenu(id, inv, worldPosition);
	}

	// ---------------------------------------------------------------------------------------------- saving

	public CompoundTag writePatterns(HolderLookup.Provider reg) {
		CompoundTag t = new CompoundTag();
		ListTag list = new ListTag();
		for (int i = 0; i < PATTERNS; i++) {
			// an empty pattern is still saved when its mode was changed, or the mode would be lost
			if (patterns[i].isDefault())
				continue;
			CompoundTag e = patterns[i].save(reg);
			e.putInt("Index", i);
			list.add(e);
		}
		t.put("Patterns", list);
		t.putBoolean("Pull", pullResults);
		t.putBoolean("Blocking", blocking);
		return t;
	}

	public void readPatterns(CompoundTag t, HolderLookup.Provider reg) {
		// a pattern missing from the data is a default one: reset its mode too, or a client would keep showing the
		// old mode after the pattern was switched back to an empty Processing pattern
		for (Pattern p : patterns) {
			p.clear();
			p.mode = Pattern.Mode.PROCESSING;
		}
		for (Tag tag : t.getList("Patterns", Tag.TAG_COMPOUND)) {
			CompoundTag e = (CompoundTag) tag;
			int i = e.getInt("Index");
			if (i >= 0 && i < PATTERNS)
				patterns[i].load(e, reg);
		}
		pullResults = t.contains("Pull") ? t.getBoolean("Pull") : Config.defaultPull();
		blocking = t.contains("Blocking") ? t.getBoolean("Blocking") : Config.defaultBlocking();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
		super.saveAdditional(tag, reg);
		tag.put(DATA_KEY, writePatterns(reg));
		tag.putIntArray("CrafterShape", new int[] { crafterRows, crafterCols, crafterRect ? 1 : 0 });
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
		super.loadAdditional(tag, reg);
		readPatterns(tag.getCompound(DATA_KEY), reg);
		int[] shape = tag.getIntArray("CrafterShape");
		if (shape.length == 3) {
			crafterRows = shape[0];
			crafterCols = shape[1];
			crafterRect = shape[2] == 1;
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
		return saveWithoutMetadata(reg);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** Keeps the patterns on the item when the block is broken (see the loot table). */
	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (level != null) {
			CompoundTag data = new CompoundTag();
			data.put(DATA_KEY, writePatterns(level.registryAccess()));
			components.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
		}
	}

	@Override
	protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
		super.applyImplicitComponents(input);
		CustomData data = input.get(DataComponents.CUSTOM_DATA);
		if (data != null && level != null) {
			CompoundTag t = data.copyTag();
			if (t.contains(DATA_KEY))
				readPatterns(t.getCompound(DATA_KEY), level.registryAccess());
		}
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		super.removeComponentsFromTag(tag);
		tag.remove(DATA_KEY);
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		ProviderRegistry.remove(this);
	}
}
