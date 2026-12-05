package dev.travelboy.tomsapplicableenergies.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.menu.StorageTerminalMenu;

import dev.travelboy.tomsapplicableenergies.api.ItemKey;
import dev.travelboy.tomsapplicableenergies.net.Payloads;
import dev.travelboy.tomsapplicableenergies.net.ServerHandlers;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the open terminal's craftable items to its player about once a second, when they change. */
@Mixin(value = StorageTerminalMenu.class, remap = false)
public abstract class StorageTerminalMenuMixin {
	@Unique
	private String tcc$lastSent;
	@Unique
	private int tcc$timer;

	@Inject(method = "broadcastChanges", at = @At("TAIL"))
	private void tcc$syncCraftables(CallbackInfo ci) {
		StorageTerminalMenuAccessor acc = (StorageTerminalMenuAccessor) this;
		StorageTerminalBlockEntity te = acc.tcc$getTerminal();
		if (te == null || !(acc.tcc$getPlayerInventory().player instanceof ServerPlayer player))
			return;
		if (tcc$timer-- > 0)
			return;
		tcc$timer = 20;
		List<ItemStack> items = ServerHandlers.craftablesFor(te);
		StringBuilder sb = new StringBuilder();
		for (ItemStack s : items)
			sb.append(ItemKey.of(s)).append(';');
		String key = sb.toString();
		if (key.equals(tcc$lastSent))
			return;
		tcc$lastSent = key;
		if (!items.isEmpty())
			dev.travelboy.tomsapplicableenergies.book.LogisticsTrigger.fire(player, "terminal_linked");
		PacketDistributor.sendToPlayer(player, new Payloads.Craftables(((StorageTerminalMenu) (Object) this).containerId, items));
	}
}
