package fabisafio.mixin;

import fabisafio.cliente.MisOjos;
import fabisafio.cliente.baile.Baile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Antes del HUD: filtros del Momento Chamis y de Mis Ojos solo sobre el mundo (como en el prototipo); sin corazones con Mis Ojos. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
	@Shadow
	@Final
	private MinecraftClient client;

	@Inject(method = "render", at = @At("HEAD"))
	private void fabisafio$antesDelHud(DrawContext ctx, RenderTickCounter tiempo, CallbackInfo ci) {
		if (!this.client.options.hudHidden) {
			Baile.filtro(tiempo.getTickDelta(false));
			fabisafio.cliente.MomentoCliente.filtro(tiempo.getTickDelta(false));
			MisOjos.antesDelHud(tiempo.getTickDelta(false));
		}
	}

	@Inject(method = "renderHealthBar", at = @At("HEAD"), cancellable = true)
	private void fabisafio$sinCorazones(CallbackInfo ci) {
		if (MisOjos.ocultarCorazones() || fabisafio.cliente.MomentoCliente.vidaOculta() || fabisafio.cliente.PenisHud.vidaOculta()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void fabisafio$poolSinMira(DrawContext ctx, RenderTickCounter tiempo, CallbackInfo ci) {
		if (fabisafio.cliente.pool.PoolCamara.activo()) {
			ci.cancel();
		}
	}
}
