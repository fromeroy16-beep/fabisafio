package fabisafio.mixin;

import fabisafio.cliente.MomentoCliente;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sin nubes mientras dura el Momento Peñis (como NubesReviil del prototipo) y para quien eligió el cielo morado. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
	@Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinNubes(CallbackInfo ci) {
		if (MomentoCliente.activo() || fabisafio.cliente.CieloMorado.sinNubes() || fabisafio.cliente.agujero.AgujeroCliente.nivel() > 0.0F) {
			ci.cancel();
		}
	}

	/** Luna sangrienta: la luna se ve roja (justo después de elegir su textura, antes de dibujarla). */
	@Inject(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/util/Identifier;)V",
		ordinal = 1, shift = At.Shift.AFTER), require = 0)
	private void fabisafio$lunaRoja(CallbackInfo ci) {
		if (MomentoCliente.activos().contains("luna_sangrienta")) {
			float[] c = com.mojang.blaze3d.systems.RenderSystem.getShaderColor();
			com.mojang.blaze3d.systems.RenderSystem.setShaderColor(c[0], c[1] * 0.22F, c[2] * 0.18F, c[3]);
		}
	}
}
