package dev.travelboy.tomsapplicableenergies.provider;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.travelboy.tomsapplicableenergies.api.RecipeSource;
import dev.travelboy.tomsapplicableenergies.api.StepKey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** One pattern slot of a Pattern Provider. */
public record PatternKey(ResourceKey<Level> dimension, BlockPos pos, int index) implements StepKey {
	public static final Codec<PatternKey> CODEC = RecordCodecBuilder.create(i -> i.group(
		ResourceKey.codec(Registries.DIMENSION).fieldOf("dim").forGetter(PatternKey::dimension),
		BlockPos.CODEC.fieldOf("pos").forGetter(PatternKey::pos),
		Codec.INT.fieldOf("index").forGetter(PatternKey::index)
	).apply(i, PatternKey::new));

	public static final String TYPE = "tomsapplicableenergies:pattern";

	@Override
	public String type() {
		return TYPE;
	}

	@Override
	public net.minecraft.nbt.CompoundTag save() {
		return (net.minecraft.nbt.CompoundTag) CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, this).result().orElseThrow();
	}

	@Nullable
	public static PatternKey load(net.minecraft.nbt.CompoundTag data) {
		return CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, data).result().orElse(null);
	}

	@Override
	@Nullable
	public RecipeSource source(MinecraftServer server) {
		ServerLevel level = server.getLevel(dimension);
		if (level == null || !level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PatternProviderBlockEntity be))
			return null;
		return be.source(index);
	}
}
