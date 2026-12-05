package dev.travelboy.tomsapplicableenergies.provider;

import dev.travelboy.tomsapplicableenergies.TomsApplicableEnergies;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: replaces one pattern of the open Pattern Provider with a whole recipe at once (a recipe moved
 * over from JEI or EMI). The pattern travels as its saved form and is checked again here.
 */
public record PatternFill(BlockPos pos, int pattern, CompoundTag data) implements CustomPacketPayload {
	public static final Type<PatternFill> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TomsApplicableEnergies.MOD_ID, "pattern_fill"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PatternFill> CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, PatternFill::pos, ByteBufCodecs.VAR_INT, PatternFill::pattern, ByteBufCodecs.COMPOUND_TAG,
		PatternFill::data, PatternFill::new);

	@Override
	public Type<PatternFill> type() {
		return TYPE;
	}

	public static void handle(PatternFill e, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			if (!(ctx.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof PatternProviderMenu menu)
				|| !menu.pos.equals(e.pos) || !menu.stillValid(player))
				return;
			if (!(player.level().getBlockEntity(e.pos) instanceof PatternProviderBlockEntity be))
				return;
			if (e.pattern < 0 || e.pattern >= PatternProviderBlockEntity.PATTERNS)
				return;
			Pattern p = new Pattern();
			p.load(e.data, player.registryAccess());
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
			be.patterns[e.pattern].load(p.save(player.registryAccess()), player.registryAccess());
			be.patternsChanged();
		});
	}
}
