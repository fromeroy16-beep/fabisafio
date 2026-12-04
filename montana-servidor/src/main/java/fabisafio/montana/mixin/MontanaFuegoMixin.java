package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.block.FireBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El fuego no quema ni se pasa a los bloques de la montaña (árboles del borde). */
@Mixin(FireBlock.class)
public abstract class MontanaFuegoMixin {
	@Inject(method = "trySpreadingFire", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$montana(World w, BlockPos pos, int factor, Random r, int edad, CallbackInfo ci) {
		if (!w.isClient && Montana.protegido(w, pos)) {
			ci.cancel();
		}
	}
}
