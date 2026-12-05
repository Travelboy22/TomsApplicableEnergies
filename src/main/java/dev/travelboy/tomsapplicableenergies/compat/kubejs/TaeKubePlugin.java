package dev.travelboy.tomsapplicableenergies.compat.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

/**
 * KubeJS plugin (listed in {@code kubejs.plugins.txt}, so KubeJS only loads it when it is installed): the
 * {@code TAEEvents} events, the {@code TAE} binding and a recipe schema for the guide book recipe type:
 * <pre>
 * ServerEvents.recipes(event => {
 *   event.recipes.tomsapplicableenergies.crafting_shapeless_keep_catalyst(
 *     Item.of('patchouli:guide_book', '{"patchouli:book":"tomsapplicableenergies:pattern_handbook"}'),
 *     ['minecraft:book', 'tomsapplicableenergies:pattern_provider'], 'tomsapplicableenergies:pattern_provider')
 * })
 * </pre>
 */
public class TaeKubePlugin extends KubeJSPlugin {
	static final RecipeKey<OutputItem> RESULT = ItemComponents.OUTPUT.key("result");
	static final RecipeKey<InputItem[]> INGREDIENTS = ItemComponents.UNWRAPPED_INPUT_ARRAY.key("ingredients");
	static final RecipeKey<InputItem> CATALYST = ItemComponents.INPUT.key("catalyst");

	@Override
	public void registerEvents() {
		TaeKubeEvents.GROUP.register();
	}

	@Override
	public void registerBindings(BindingsEvent event) {
		event.add("TAE", TaeKubeBinding.class);
	}

	@Override
	public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
		event.namespace(TomsApplicableEnergies.MOD_ID).register("crafting_shapeless_keep_catalyst", new RecipeSchema(RESULT, INGREDIENTS, CATALYST));
	}
}
