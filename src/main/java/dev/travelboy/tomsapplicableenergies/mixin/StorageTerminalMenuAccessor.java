package dev.travelboy.tomsapplicableenergies.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.tom.storagemod.gui.StorageTerminalMenu;
import com.tom.storagemod.gui.StorageTerminalMenu.SlotStorage;
import com.tom.storagemod.tile.StorageTerminalBlockEntity;

import net.minecraft.world.entity.player.Inventory;

/**
 * Accessor mixin: reads the block entity behind an open Tom's terminal menu, to know which storage it shows.
 */
@Mixin(value = StorageTerminalMenu.class, remap = false)
public interface StorageTerminalMenuAccessor {
	@Accessor("te")
	StorageTerminalBlockEntity tae$getTerminal();

	@Accessor("pinv")
	Inventory tae$getPlayerInventory();

	@Accessor("storageSlotList")
	List<SlotStorage> tae$getStorageSlots();
}
