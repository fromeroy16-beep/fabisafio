package fabisafio.mixin;

import fabisafio.cliente.MomentoCliente;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Balanceo de la cámara durante el temblor del Momento Peñis. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "tiltViewWhenHurt", at = @At("TAIL"))
	private void fabisafio$balanceo(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
		float[] t = MomentoCliente.temblor();
		if (t != null) {
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t[2]));
		}
	}
}
