package dev.travelboy.tomsapplicableenergies.book;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

/**
 * Advancement criterion {@code tomsapplicableenergies:logistics} with an {@code event} name, used by the Logistics
 * Ledger to unlock entries. Events: {@code terminal_linked} (a terminal found a Create network),
 * {@code order_placed}, {@code order_done} and {@code sub_components} (a finished order that crafted parts first).
 */
public class LogisticsTrigger extends SimpleCriterionTrigger<LogisticsTrigger.Instance> {
	public record Instance(Optional<ContextAwarePredicate> player, String event) implements SimpleInstance {
		public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
			EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
			Codec.STRING.fieldOf("event").forGetter(Instance::event)
		).apply(i, Instance::new));
	}

	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	public void trigger(ServerPlayer player, String event) {
		trigger(player, inst -> inst.event().equals(event));
	}

	/** Fires {@code event} for the player, if any. */
	public static void fire(ServerPlayer player, String event) {
		if (player != null)
			LedgerBook.TRIGGER.get().trigger(player, event);
	}
}
