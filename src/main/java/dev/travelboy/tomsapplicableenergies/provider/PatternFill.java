package dev.travelboy.tomsapplicableenergies.provider;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client to server: replaces one pattern of the open Pattern Provider with a whole recipe at once (a recipe moved
 * over from JEI or EMI). The pattern travels as its saved form and is checked again here.
 */
public record PatternFill(BlockPos pos, int pattern, CompoundTag data) {
	public void encode(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
		buf.writeVarInt(pattern);
		buf.writeNbt(data);
	}

	public static PatternFill decode(FriendlyByteBuf buf) {
		BlockPos pos = buf.readBlockPos();
		int pattern = buf.readVarInt();
		CompoundTag data = buf.readNbt();
		return new PatternFill(pos, pattern, data == null ? new CompoundTag() : data);
	}

	public static void handle(PatternFill e, ServerPlayer player) {

		if (!(player.containerMenu instanceof PatternProviderMenu menu)
			|| !menu.pos.equals(e.pos) || !menu.stillValid(player))
			return;
		if (!(player.level().getBlockEntity(e.pos) instanceof PatternProviderBlockEntity be))
			return;
		if (e.pattern < 0 || e.pattern >= PatternProviderBlockEntity.PATTERNS)
			return;
		Pattern p = new Pattern();
		p.load(e.data);
		if (p.mode == Pattern.Mode.MECHANICAL && !dev.travelboy.tomsapplicableenergies.Config.mechanicalPatterns())
			return;
		// only the cells and outputs the mode has may be used
		for (int i = Pattern.cells(p.mode); i < Pattern.INPUTS; i++)
			if (!p.inputs[i].isEmpty())
				return;
		int outs = p.mode == Pattern.Mode.PROCESSING ? Pattern.OUTPUTS : 1;
		for (int i = outs; i < Pattern.OUTPUTS; i++)
			if (!p.outputs[i].isEmpty())
				return;
		for (int i = 0; i < Pattern.INPUTS; i++)
			if (!p.inputs[i].isEmpty() && p.mode != Pattern.Mode.PROCESSING)
				p.inputAmounts[i] = 1;
		be.patterns[e.pattern].load(p.save());
		be.patternsChanged();
	}
}
