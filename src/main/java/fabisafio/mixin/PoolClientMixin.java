package fabisafio.mixin;

import fabisafio.cliente.pool.PoolCamara;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jugando al pool los clics son del tiro (no pegan ni usan nada) y Esc sale de la mesa antes de abrir el menú. */
@Mixin(MinecraftClient.class)
public abstract class PoolClientMixin {
	@Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolAtaque(CallbackInfoReturnable<Boolean> ci) {
		if (PoolCamara.activo()) {
			ci.setReturnValue(false);
		}
	}

	@Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolUso(CallbackInfo ci) {
		if (PoolCamara.activo()) {
			ci.cancel();
		}
	}

	@Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolRomper(boolean romper, CallbackInfo ci) {
		if (PoolCamara.activo()) {
			ci.cancel();
		}
	}

	@Inject(method = "openGameMenu", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolEsc(boolean soloPausa, CallbackInfo ci) {
		if (PoolCamara.activo() && ((MinecraftClient) (Object) this).currentScreen == null) {
			PoolCamara.salirPorEsc();
			ci.cancel();
		}
	}
}
