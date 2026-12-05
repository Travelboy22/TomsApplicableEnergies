package dev.travelboy.tomsapplicableenergies.book;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registrations for the Pattern Handbook, the mod's Patchouli guide book: its recipe type and advancement criterion. */
public final class LedgerBook {
	private LedgerBook() {}

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,
		TomsApplicableEnergies.MOD_ID);

	/** The Patchouli book id (data/tomsapplicableenergies/patchouli_books/pattern_handbook). */
	public static final String BOOK_ID = TomsApplicableEnergies.MOD_ID + ":pattern_handbook";
	public static final RegistryObject<KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final LogisticsTrigger TRIGGER = CriteriaTriggers.register(new LogisticsTrigger());

	public static void register(IEventBus modBus) {
		SERIALIZERS.register(modBus);
	}
}
