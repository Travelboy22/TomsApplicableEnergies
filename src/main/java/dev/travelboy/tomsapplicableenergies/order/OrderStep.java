package dev.travelboy.tomsapplicableenergies.order;

import dev.travelboy.tomsapplicableenergies.api.StepKey;

import java.util.UUID;

import javax.annotation.Nullable;


import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One recipe's share of an order: how many recipe batches it must run. */
public class OrderStep {
	public final StepKey source;
	public final UUID network;
	public final ItemStack output;
	public int perBatch;
	public int batchesTotal;
	public int batchesSent;
	public int arrived;
	/** Why this step is not sending right now (not saved). */
	@Nullable
	public transient Component waiting;

	public OrderStep(StepKey source, UUID network, ItemStack output, int perBatch) {
		this.source = source;
		this.network = network;
		this.output = output.copyWithCount(1);
		this.perBatch = Math.max(1, perBatch);
	}

	public int expected() {
		return batchesTotal * perBatch;
	}

	public boolean allSent() {
		return batchesSent >= batchesTotal;
	}

	public boolean finished() {
		return allSent() && arrived >= expected();
	}

	/** Items from batches already sent that have not arrived yet. */
	public int inFlightItems() {
		return Math.max(0, batchesSent * perBatch - arrived);
	}

	public CompoundTag save(HolderLookup.Provider reg) {
		CompoundTag t = new CompoundTag();
		CompoundTag key = source.save();
		key.putString("type", source.type());
		t.put("Source", key);
		t.putUUID("Network", network);
		t.put("Output", output.save(reg));
		t.putInt("PerBatch", perBatch);
		t.putInt("Total", batchesTotal);
		t.putInt("Sent", batchesSent);
		t.putInt("Arrived", arrived);
		return t;
	}

	@Nullable
	public static OrderStep load(CompoundTag t, HolderLookup.Provider reg) {
		StepKey key = null;
		if (t.contains("Source")) {
			CompoundTag k = t.getCompound("Source");
			for (dev.travelboy.tomsapplicableenergies.api.SourceProvider p : dev.travelboy.tomsapplicableenergies.api.TaeApi.providers()) {
				key = p.loadKey(k.getString("type"), k);
				if (key != null)
					break;
			}
		}
		ItemStack out = ItemStack.parseOptional(reg, t.getCompound("Output"));
		if (key == null || out.isEmpty())
			return null;
		OrderStep s = new OrderStep(key, t.getUUID("Network"), out, t.getInt("PerBatch"));
		s.batchesTotal = t.getInt("Total");
		s.batchesSent = t.getInt("Sent");
		s.arrived = t.getInt("Arrived");
		return s;
	}
}
