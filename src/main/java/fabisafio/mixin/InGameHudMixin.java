package fabisafio.mixin;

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

/** Antes del HUD: el filtro del Momento Chamis se aplica solo al mundo (como en el prototipo). */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
	@Shadow
	@Final
	private MinecraftClient client;

	@Inject(method = "render", at = @At("HEAD"))
	private void fabisafio$antesDelHud(DrawContext ctx, RenderTickCounter tiempo, CallbackInfo ci) {
		if (!this.client.options.hudHidden) {
			Baile.filtro(tiempo.getTickDelta(false));
		}
	}
}
