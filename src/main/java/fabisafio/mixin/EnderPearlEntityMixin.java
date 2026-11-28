package fabisafio.mixin;

import fabisafio.cambios.Danos;
import fabisafio.cambios.Efectos;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Perla trae endermite y marca el daño de caída de la perla. */
@Mixin(EnderPearlEntity.class)
public abstract class EnderPearlEntityMixin {
	@Inject(method = "onCollision", at = @At("HEAD"))
	private void fabisafio$aterriza(HitResult hit, CallbackInfo ci) {
		EnderPearlEntity p = (EnderPearlEntity) (Object) this;
		if (!p.getWorld().isClient() && p.getOwner() instanceof ServerPlayerEntity j) {
			Danos.marcarPerla(j);
			Efectos.perla(j);
		}
	}
}
