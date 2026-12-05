package dev.travelboy.tomsapplicableenergies.provider;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registrations for the Pattern Provider. */
public final class ProviderContent {
	private ProviderContent() {}

	public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS,
		TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,
		TomsApplicableEnergies.MOD_ID);
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, TomsApplicableEnergies.MOD_ID);

	public static final RegistryObject<PatternProviderBlock> PROVIDER = BLOCKS.register("pattern_provider",
		() -> new PatternProviderBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD)));
	public static final RegistryObject<BlockItem> PROVIDER_ITEM = ITEMS.register("pattern_provider",
		() -> new BlockItem(PROVIDER.get(), new Item.Properties()));
	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<PatternProviderBlockEntity>> PROVIDER_BE = BLOCK_ENTITIES.register(
		"pattern_provider", () -> BlockEntityType.Builder.of(PatternProviderBlockEntity::new, PROVIDER.get()).build(null));
	public static final RegistryObject<MenuType<PatternProviderMenu>> PROVIDER_MENU = MENUS.register("pattern_provider",
		() -> IForgeMenuType.create(PatternProviderMenu::new));

	private static final ResourceKey<CreativeModeTab> TOMS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
		new ResourceLocation("toms_storage", "tab"));

	public static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		MENUS.register(modBus);
		modBus.addListener(ProviderContent::creativeTabs);
	}

	private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey().equals(TOMS_TAB) || event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS))
			event.accept(PROVIDER_ITEM.get());
	}
}
