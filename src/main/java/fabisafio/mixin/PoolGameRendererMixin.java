package fabisafio.mixin;

import fabisafio.cliente.pool.PoolCamara;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con la cámara de la mesa (o en una cinemática desde afuera) no se dibuja la mano ni el contorno del bloque al que miraba el jugador. */
@Mixin(GameRenderer.class)
public abstract class PoolGameRendererMixin {
	@Shadow
	@Final
	MinecraftClient client;

	@Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolMano(Camera camara, float delta, Matrix4f matriz, CallbackInfo ci) {
		if (PoolCamara.activo() || fabisafio.cliente.cine.CineExterior.activa()) {
			ci.cancel();
		}
	}

	@Inject(method = "updateCrosshairTarget", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolMira(float delta, CallbackInfo ci) {
		if (PoolCamara.activo() || fabisafio.cliente.cine.CineExterior.activa()) {
			this.client.crosshairTarget = BlockHitResult.createMissed(Vec3d.ZERO, Direction.UP, BlockPos.ORIGIN);
			ci.cancel();
		}
	}
}
