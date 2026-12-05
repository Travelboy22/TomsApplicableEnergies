package dev.travelboy.tomsapplicableenergies.provider;

import java.util.function.Supplier;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for the Pattern Provider. */
public final class ProviderContent {
	private ProviderContent() {}

	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,
		TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, TomsApplicableEnergies.MOD_ID);

	public static final DeferredBlock<PatternProviderBlock> PROVIDER = BLOCKS.register("pattern_provider",
		() -> new PatternProviderBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD)));
	public static final DeferredItem<BlockItem> PROVIDER_ITEM = ITEMS.registerSimpleBlockItem(PROVIDER);
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PatternProviderBlockEntity>> PROVIDER_BE = BLOCK_ENTITIES.register(
		"pattern_provider", () -> BlockEntityType.Builder.of(PatternProviderBlockEntity::new, PROVIDER.get()).build(null));
	public static final Supplier<MenuType<PatternProviderMenu>> PROVIDER_MENU = MENUS.register("pattern_provider",
		() -> IMenuTypeExtension.create(PatternProviderMenu::new));

	private static final ResourceKey<CreativeModeTab> TOMS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
		ResourceLocation.fromNamespaceAndPath("toms_storage", "tab"));

	public static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		MENUS.register(modBus);
		modBus.addListener(ProviderContent::capabilities);
		modBus.addListener(ProviderContent::creativeTabs);
	}

	private static void capabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PROVIDER_BE.get(), (be, side) -> be.inserter);
	}

	private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey().equals(TOMS_TAB) || event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS))
			event.accept(PROVIDER_ITEM.get());
	}
}
