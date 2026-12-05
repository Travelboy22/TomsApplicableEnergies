package dev.travelboy.tomsapplicableenergies.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.menu.StorageTerminalMenu;

import net.minecraft.world.entity.player.Inventory;

@Mixin(value = StorageTerminalMenu.class, remap = false)
public interface StorageTerminalMenuAccessor {
	@Accessor("te")
	StorageTerminalBlockEntity tcc$getTerminal();

	@Accessor("pinv")
	Inventory tcc$getPlayerInventory();
}
