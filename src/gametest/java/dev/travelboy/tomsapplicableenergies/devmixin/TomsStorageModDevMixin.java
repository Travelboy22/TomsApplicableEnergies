package dev.travelboy.tomsapplicableenergies.devmixin;

import java.util.function.Supplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.tom.storagemod.StorageMod;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Dev runs only (not in the mod jar; only the server and GameTest runs load this config). In dev, Forge checks
 * DistExecutor.safeRunWhenOn suppliers by calling them, which loads Tom's client classes on a dedicated server
 * and stops it from starting. Production servers skip that check, so this just does what production does.
 */
@Mixin(value = StorageMod.class, remap = false)
public abstract class TomsStorageModDevMixin {
	@Redirect(method = "<init>", at = @At(value = "INVOKE",
		target = "Lnet/minecraftforge/fml/DistExecutor;safeRunWhenOn(Lnet/minecraftforge/api/distmarker/Dist;Ljava/util/function/Supplier;)V"),
		require = 0)
	private void tae$runWhenOn(Dist dist, Supplier<DistExecutor.SafeRunnable> toRun) {
		if (FMLEnvironment.dist == dist)
			toRun.get().run();
	}
}
