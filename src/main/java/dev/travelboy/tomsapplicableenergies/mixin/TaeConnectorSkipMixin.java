package dev.travelboy.tomsapplicableenergies.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.tom.storagemod.util.InventoryConnectorConfigUtil;

import dev.travelboy.tomsapplicableenergies.provider.PatternProviderBlock;

import net.minecraft.world.level.block.Block;

/**
 * An Inventory Connector never takes a Pattern Provider in as one of its inventories: the provider hands everything
 * put into it to the storage, so the storage would otherwise contain itself. (On 1.21.1 the provider is in Tom's
 * {@code inventory_connector_skip} block tag, which 1.20.1 does not have.)
 */
@Mixin(value = InventoryConnectorConfigUtil.class, remap = false)
public abstract class TaeConnectorSkipMixin {
	@Inject(method = "canConnect", at = @At("HEAD"), cancellable = true)
	private static void tae$skipProvider(Block block, CallbackInfoReturnable<Boolean> cir) {
		if (block instanceof PatternProviderBlock)
			cir.setReturnValue(false);
	}
}
