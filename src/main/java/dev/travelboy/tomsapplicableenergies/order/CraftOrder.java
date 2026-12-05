package dev.travelboy.tomsapplicableenergies.order;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A player's request for an amount of an item, split into gauge steps (sub-components first). */
public class CraftOrder {
	public enum State { RUNNING, DONE, CANCELLED }

	public final int id;
	public final UUID owner;
	public final String ownerName;
	public final ItemStack item;
	public final int amount;
	/** The Create networks of the terminal it was placed from; used to list it in that terminal. */
	public final Set<UUID> networks;
	public final List<OrderStep> steps;
	public State state = State.RUNNING;
	public long finishedAt;
	public long lastProgress;
	/** Current status line (not saved; rebuilt every update). */
	public transient Component status = Component.empty();

	public CraftOrder(int id, UUID owner, String ownerName, ItemStack item, int amount, Set<UUID> networks, List<OrderStep> steps) {
		this.id = id;
		this.owner = owner;
		this.ownerName = ownerName;
		this.item = item.copyWithCount(1);
		this.amount = amount;
		this.networks = networks;
		this.steps = steps;
	}

	/** The step that makes the ordered item itself (the plan lists it last). */
	public OrderStep top() {
		return steps.get(steps.size() - 1);
	}

	public int delivered() {
		return Math.min(amount, top().arrived);
	}

	public int batchesTotal() {
		return steps.stream().mapToInt(s -> s.batchesTotal).sum();
	}

	public int batchesSent() {
		return steps.stream().mapToInt(s -> Math.min(s.batchesSent, s.batchesTotal)).sum();
	}

	public CompoundTag save(HolderLookup.Provider reg) {
		CompoundTag t = new CompoundTag();
		t.putInt("Id", id);
		t.putUUID("Owner", owner);
		t.putString("OwnerName", ownerName);
		t.put("Item", item.save(reg));
		t.putInt("Amount", amount);
		ListTag nets = new ListTag();
		for (UUID n : networks)
			nets.add(NbtUtils.createUUID(n));
		t.put("Networks", nets);
		ListTag st = new ListTag();
		for (OrderStep s : steps)
			st.add(s.save(reg));
		t.put("Steps", st);
		t.putString("State", state.name());
		t.putLong("FinishedAt", finishedAt);
		t.putLong("LastProgress", lastProgress);
		return t;
	}

	@Nullable
	public static CraftOrder load(CompoundTag t, HolderLookup.Provider reg) {
		ItemStack item = ItemStack.parseOptional(reg, t.getCompound("Item"));
		if (item.isEmpty())
			return null;
		Set<UUID> nets = new LinkedHashSet<>();
		for (Tag n : t.getList("Networks", Tag.TAG_INT_ARRAY))
			nets.add(NbtUtils.loadUUID(n));
		List<OrderStep> steps = new ArrayList<>();
		for (Tag s : t.getList("Steps", Tag.TAG_COMPOUND)) {
			OrderStep step = OrderStep.load((CompoundTag) s, reg);
			if (step == null)
				return null;
			steps.add(step);
		}
		if (steps.isEmpty())
			return null;
		CraftOrder o = new CraftOrder(t.getInt("Id"), t.getUUID("Owner"), t.getString("OwnerName"), item, t.getInt("Amount"), nets, steps);
		try {
			o.state = State.valueOf(t.getString("State"));
		} catch (IllegalArgumentException e) {
			o.state = State.CANCELLED;
		}
		o.finishedAt = t.getLong("FinishedAt");
		o.lastProgress = t.getLong("LastProgress");
		return o;
	}
}
