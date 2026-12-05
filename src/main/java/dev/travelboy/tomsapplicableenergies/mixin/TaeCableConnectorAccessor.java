package dev.travelboy.tomsapplicableenergies.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;
import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

/** The storage an Inventory Cable Connector is joined to (a terminal facing the cable connector shows that storage). */
@Mixin(value = AbstractInventoryCableConnectorBlockEntity.class, remap = false)
public interface TaeCableConnectorAccessor {
	@Accessor("master")
	InventoryConnectorBlockEntity tae$getMaster();
}
