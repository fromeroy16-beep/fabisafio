package fabisafio.mixin;

import fabisafio.cliente.MomentoCliente;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Temblor de la entrada del Momento Peñis (giro y cabeceo; el balanceo va en GameRendererMixin). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	public abstract float getYaw();

	@Shadow
	public abstract float getPitch();

	@Inject(method = "update", at = @At("TAIL"))
	private void fabisafio$temblor(BlockView area, Entity foco, boolean terceraPersona, boolean invertida, float tickDelta, CallbackInfo ci) {
		float[] t = MomentoCliente.temblor();
		if (t != null) {
			this.setRotation(this.getYaw() + t[0], this.getPitch() + t[1]);
		}
	}
}
