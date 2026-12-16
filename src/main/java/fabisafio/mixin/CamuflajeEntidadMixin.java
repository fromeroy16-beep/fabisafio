package fabisafio.mixin;

import fabisafio.reglas.OcultoTab;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El cuerpo del dueño camuflado no se le manda a nadie más (ni a espectadores). */
@Mixin({Entity.class, ServerPlayerEntity.class})
public abstract class CamuflajeEntidadMixin {
	@Inject(method = "canBeSpectated", at = @At("HEAD"), cancellable = true, require = 0)
	private void fabisafio$camuflaje(ServerPlayerEntity quien, CallbackInfoReturnable<Boolean> cir) {
		if (OcultoTab.camuflado(this) && OcultoTab.noVe(quien)) {
			cir.setReturnValue(false);
		}
	}
}
