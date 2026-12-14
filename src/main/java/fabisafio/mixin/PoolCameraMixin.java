package fabisafio.mixin;

import fabisafio.cliente.pool.PoolCamara;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mientras se juega al pool, la cámara la manda la mesa (detrás de la blanca o girando alrededor). */
@Mixin(Camera.class)
public abstract class PoolCameraMixin {
	@Shadow
	private Vec3d pos;
	@Shadow
	private float yaw;
	@Shadow
	private float pitch;
	@Shadow
	private boolean thirdPerson;

	@Shadow
	protected abstract void setPos(double x, double y, double z);

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Inject(method = "update", at = @At("TAIL"))
	private void fabisafio$pool(BlockView area, Entity foco, boolean tercera, boolean inversa, float delta, CallbackInfo ci) {
		if (!PoolCamara.activo()) {
			return;
		}
		double[] r = PoolCamara.poseDe(this.pos.x, this.pos.y, this.pos.z, this.yaw, this.pitch);
		if (r != null) {
			this.setPos(r[0], r[1], r[2]);
			this.setRotation((float) r[3], (float) r[4]);
			this.thirdPerson = false;
		}
	}

	/** El golpe de cámara de los efectos grandes (meteoritos, supernova). */
	@Inject(method = "update", at = @At("TAIL"))
	private void fabisafio$sacudida(BlockView area, Entity foco, boolean tercera, boolean inversa, float delta, CallbackInfo ci) {
		float[] d = fabisafio.cliente.Sacudida.desvio();
		if (d != null) {
			this.setRotation(this.yaw + d[0], this.pitch + d[1]);
		}
	}

	/** Cinemáticas desde afuera (bomba, supernova, agujeros): la cámara sale del jugador, como una película (sin su cuerpo ni sus brazos). */
	@Inject(method = "update", at = @At("TAIL"))
	private void fabisafio$cineExterior(BlockView area, Entity foco, boolean tercera, boolean inversa, float delta, CallbackInfo ci) {
		double[] r = fabisafio.cliente.cine.CineExterior.pose();
		if (r != null) {
			this.setPos(r[0], r[1], r[2]);
			this.setRotation((float) r[3], (float) r[4]);
			this.thirdPerson = false;
		}
	}
}
