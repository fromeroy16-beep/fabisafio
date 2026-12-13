package fabisafio.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.cliente.MisOjos;
import fabisafio.cliente.pilar.PilarEfecto;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Durante la animación del pilar el cielo se vuelve negro y la niebla se acerca. */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
	@Shadow
	private static float red;
	@Shadow
	private static float green;
	@Shadow
	private static float blue;

	@Inject(method = "render", at = @At("TAIL"))
	private static void fabisafio$color(Camera camara, float tickDelta, ClientWorld w, int vista, float oscuridad, CallbackInfo ci) {
		float[] morado = fabisafio.cliente.CieloMorado.niebla(red, green, blue, tickDelta);
		if (morado != null) {
			red = morado[0];
			green = morado[1];
			blue = morado[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float[] agu = fabisafio.cliente.agujero.AgujeroCliente.niebla(red, green, blue);
		if (agu != null) {
			red = agu[0];
			green = agu[1];
			blue = agu[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float[] rojo = fabisafio.cliente.CieloRojo.niebla(red, green, blue);
		if (rojo != null) {
			red = rojo[0];
			green = rojo[1];
			blue = rojo[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float[] met = fabisafio.cliente.meteoritos.MeteoritosCliente.niebla(red, green, blue);
		if (met != null) {
			red = met[0];
			green = met[1];
			blue = met[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float[] sn = fabisafio.cliente.supernova.SupernovaEfectos.niebla(red, green, blue, tickDelta);
		if (sn != null) {
			red = sn[0];
			green = sn[1];
			blue = sn[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float[] nuke = fabisafio.cliente.bomba.NukeCliente.niebla(red, green, blue);
		if (nuke != null) {
			red = nuke[0];
			green = nuke[1];
			blue = nuke[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float nb = fabisafio.cliente.NieblaCliente.nivel();
		if (nb > 0.0F) {
			float luz = w.getSkyBrightness(tickDelta);
			float[] c = fabisafio.cliente.NieblaCliente.color(red, green, blue, nb, Math.max(0.18F, luz));
			red = c[0];
			green = c[1];
			blue = c[2];
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
		float k = PilarEfecto.nivelNiebla(camara);
		if (k > 0.0F) {
			red = MathHelper.lerp(k, red, 0.0F);
			green = MathHelper.lerp(k, green, 0.0F);
			blue = MathHelper.lerp(k, blue, 0.01F);
			RenderSystem.clearColor(red, green, blue, 0.0F);
		}
	}

	@Inject(method = "applyFog", at = @At("TAIL"))
	private static void fabisafio$niebla(Camera camara, BackgroundRenderer.FogType tipo, float lejos, boolean espesa, float tickDelta, CallbackInfo ci) {
		MisOjos.niebla(camara);
		// Niebla de Peñis: se ve unos 8 bloques (también el cielo, bajo el agua y en cuevas)
		float nb = fabisafio.cliente.NieblaCliente.nivel();
		if (nb > 0.0F) {
			RenderSystem.setShaderFogStart(MathHelper.lerp(nb, RenderSystem.getShaderFogStart(), 0.5F));
			RenderSystem.setShaderFogEnd(MathHelper.lerp(nb, RenderSystem.getShaderFogEnd(), 9.0F));
		}
		if (tipo != BackgroundRenderer.FogType.FOG_TERRAIN) {
			return;
		}
		float[] cerca = fabisafio.cliente.meteoritos.MeteoritosCliente.distanciaNiebla(RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd());
		if (cerca != null) {
			RenderSystem.setShaderFogStart(cerca[0]);
			RenderSystem.setShaderFogEnd(cerca[1]);
		}
		float k = PilarEfecto.nivelNiebla(camara);
		if (k > 0.0F) {
			RenderSystem.setShaderFogStart(MathHelper.lerp(k, RenderSystem.getShaderFogStart(), Math.min(8.0F, lejos * 0.1F)));
			RenderSystem.setShaderFogEnd(MathHelper.lerp(k, RenderSystem.getShaderFogEnd(), Math.max(48.0F, lejos * 0.6F)));
		}
	}
}
