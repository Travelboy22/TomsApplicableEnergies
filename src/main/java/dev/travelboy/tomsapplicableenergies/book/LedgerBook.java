package dev.travelboy.tomsapplicableenergies.book;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for the Pattern Handbook, the mod's Patchouli guide book: its recipe type and advancement criterion. */
public final class LedgerBook {
	private LedgerBook() {}

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,
		TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE,
		TomsApplicableEnergies.MOD_ID);

	/** The Patchouli book id (data/tomsapplicableenergies/patchouli_books/pattern_handbook). */
	public static final String BOOK_ID = TomsApplicableEnergies.MOD_ID + ":pattern_handbook";
	public static final DeferredHolder<RecipeSerializer<?>, KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final DeferredHolder<CriterionTrigger<?>, LogisticsTrigger> TRIGGER = TRIGGERS.register("logistics",
		LogisticsTrigger::new);

	public static void register(IEventBus modBus) {
		SERIALIZERS.register(modBus);
		TRIGGERS.register(modBus);
	}
}
