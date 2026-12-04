package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BucketItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** En la montaña no se vacía agua ni lava, salvo los operadores. */
@Mixin(BucketItem.class)
public abstract class MontanaCuboMixin {
	@Inject(method = "placeFluid", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$montana(PlayerEntity p, World w, BlockPos pos, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
		if (!w.isClient && Montana.protegido(w, pos) && (p == null || !Montana.puedeEditar(p))) {
			cir.setReturnValue(false);
		}
	}
}
