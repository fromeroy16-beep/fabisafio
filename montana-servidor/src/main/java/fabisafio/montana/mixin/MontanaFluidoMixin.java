package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El agua y la lava que vienen de afuera no se meten a la montaña. */
@Mixin(FlowableFluid.class)
public abstract class MontanaFluidoMixin {
	@Inject(method = "flow", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$montana(WorldAccess wa, BlockPos pos, BlockState estado, Direction dir, FluidState fluido, CallbackInfo ci) {
		if (wa instanceof World w && !w.isClient && Montana.protegido(w, pos)) {
			ci.cancel();
		}
	}
}
