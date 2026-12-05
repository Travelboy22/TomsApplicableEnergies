package dev.travelboy.tomsapplicableenergies.provider;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Client to server: one edit in the Pattern Provider screen. */
public record ProviderEdit(BlockPos pos, int op, int pattern, int slot, ItemStack stack, int amount) {
	public static final int SET_INPUT = 0, SET_OUTPUT = 1, SET_MODE = 2, SET_PULL = 3, SET_BLOCKING = 4, CLEAR = 5;

	public void encode(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
		buf.writeVarInt(op);
		buf.writeVarInt(pattern);
		buf.writeVarInt(slot);
		buf.writeItem(stack);
		buf.writeVarInt(amount);
	}

	public static ProviderEdit decode(FriendlyByteBuf buf) {
		return new ProviderEdit(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readItem(), buf.readVarInt());
	}

	public static void handle(ProviderEdit e, ServerPlayer player) {

		if (!(player.containerMenu instanceof PatternProviderMenu menu)
			|| !menu.pos.equals(e.pos) || !menu.stillValid(player))
			return;
		if (!(player.level().getBlockEntity(e.pos) instanceof PatternProviderBlockEntity be))
			return;
		if (e.op == SET_PULL) {
			be.pullResults = e.amount != 0;
		} else if (e.op == SET_BLOCKING) {
			be.blocking = e.amount != 0;
		} else {
			if (e.pattern < 0 || e.pattern >= PatternProviderBlockEntity.PATTERNS)
				return;
			Pattern p = be.patterns[e.pattern];
			int amount = Math.max(0, Math.min(Pattern.MAX_AMOUNT, e.amount));
			switch (e.op) {
				case SET_INPUT -> {
					int cells = p.mode == Pattern.Mode.MECHANICAL ? Pattern.INPUTS : Pattern.SMALL;
					if (e.slot < 0 || e.slot >= cells)
						return;
					boolean clear = e.stack.isEmpty() || amount == 0;
					p.inputs[e.slot] = clear ? ItemStack.EMPTY : e.stack.copyWithCount(1);
					p.inputAmounts[e.slot] = clear ? 0 : (p.mode == Pattern.Mode.PROCESSING ? amount : 1);
				}
				case SET_OUTPUT -> {
					int outs = p.mode == Pattern.Mode.PROCESSING ? Pattern.OUTPUTS : p.mode == Pattern.Mode.MECHANICAL ? 1 : 0;
					if (e.slot < 0 || e.slot >= outs)
						return;
					boolean clear = e.stack.isEmpty() || amount == 0;
					p.outputs[e.slot] = clear ? ItemStack.EMPTY : e.stack.copyWithCount(1);
					p.outputAmounts[e.slot] = clear ? 0 : amount;
				}
				case SET_MODE -> {
					Pattern.Mode[] modes = Pattern.Mode.values();
					Pattern.Mode mode = e.amount >= 0 && e.amount < modes.length ? modes[e.amount] : Pattern.Mode.PROCESSING;
					if (mode == Pattern.Mode.MECHANICAL && !dev.travelboy.tomsapplicableenergies.Config.mechanicalPatterns())
						mode = Pattern.Mode.PROCESSING;
					p.switchMode(mode);
				}
				case CLEAR -> {
					Pattern.Mode mode = p.mode;
					p.clear();
					p.mode = mode;
				}
				default -> {
					return;
				}
			}
		}
		be.patternsChanged();
	}
}
