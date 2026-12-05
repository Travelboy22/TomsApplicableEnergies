package dev.travelboy.tomsapplicableenergies.book;

import com.google.gson.JsonObject;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

/**
 * Advancement criterion {@code tomsapplicableenergies:logistics} with an {@code event} name, used by the Logistics
 * Ledger to unlock entries. Events: {@code terminal_linked} (a terminal found a Create network),
 * {@code order_placed}, {@code order_done} and {@code sub_components} (a finished order that crafted parts first).
 */
public class LogisticsTrigger extends SimpleCriterionTrigger<LogisticsTrigger.Instance> {
	static final ResourceLocation ID = new ResourceLocation(TomsApplicableEnergies.MOD_ID, "logistics");

	public static class Instance extends AbstractCriterionTriggerInstance {
		final String event;

		public Instance(ContextAwarePredicate player, String event) {
			super(ID, player);
			this.event = event;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext ctx) {
			JsonObject json = super.serializeToJson(ctx);
			json.addProperty("event", event);
			return json;
		}
	}

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
		return new Instance(player, GsonHelper.getAsString(json, "event"));
	}

	public void trigger(ServerPlayer player, String event) {
		trigger(player, inst -> inst.event.equals(event));
	}

	/** Fires {@code event} for the player, if any. */
	public static void fire(ServerPlayer player, String event) {
		if (player != null)
			LedgerBook.TRIGGER.trigger(player, event);
	}
}
