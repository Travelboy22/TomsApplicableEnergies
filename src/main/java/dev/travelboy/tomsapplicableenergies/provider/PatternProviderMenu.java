package dev.travelboy.tomsapplicableenergies.provider;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Pattern Provider screen: only the player's inventory is a real container. Pattern cells are ghost slots
 * edited through {@link ProviderEdit} packets.
 */
public class PatternProviderMenu extends AbstractContainerMenu {
	public static final int INV_X = 8, INV_Y = 150;

	public final BlockPos pos;

	public PatternProviderMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
		this(id, inv, buf.readBlockPos());
	}

	public PatternProviderMenu(int id, Inventory inv, BlockPos pos) {
		super(ProviderContent.PROVIDER_MENU.get(), id);
		this.pos = pos;
		for (int row = 0; row < 3; row++)
			for (int col = 0; col < 9; col++)
				addSlot(new Slot(inv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
		for (int col = 0; col < 9; col++)
			addSlot(new Slot(inv, col, INV_X + col * 18, INV_Y + 58));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return player.level().getBlockEntity(pos) instanceof PatternProviderBlockEntity
			&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
	}
}
