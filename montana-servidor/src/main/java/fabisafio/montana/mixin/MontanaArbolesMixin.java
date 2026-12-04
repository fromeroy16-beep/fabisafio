package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Donde la montaña pisa el terreno no crece ningún árbol del mundo: así ninguno queda cortado ni enterrado a medias. */
@Mixin(ConfiguredFeature.class)
public abstract class MontanaArbolesMixin {
	@Inject(method = "generate", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$sinArboles(StructureWorldAccess w, ChunkGenerator g, Random r, BlockPos origen, CallbackInfoReturnable<Boolean> cir) {
		if (Montana.sinArboles(w, origen) && ((ConfiguredFeature<?, ?>) (Object) this).feature() instanceof TreeFeature) {
			cir.setReturnValue(false);
		}
	}
}
