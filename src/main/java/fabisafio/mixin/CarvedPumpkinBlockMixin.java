package fabisafio.mixin;

import fabisafio.cambios.Cambios;
import net.minecraft.block.CarvedPumpkinBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sin gólems: la calabaza ya no arma gólems de hierro ni de nieve (los bloques se quedan como están). */
@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinBlockMixin {
	@Inject(method = "trySpawnEntity", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinGolems(World w, BlockPos pos, CallbackInfo ci) {
		if (!w.isClient() && Cambios.activo("sin-golems")) {
			ci.cancel();
		}
	}
}
