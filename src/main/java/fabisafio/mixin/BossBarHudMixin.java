package fabisafio.mixin;

import fabisafio.cliente.BarrasJefe;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cuando hay una barra de jefe del coliseo o del Peñis, dibuja esas con arte propio y las demás como siempre. */
@Mixin(BossBarHud.class)
public abstract class BossBarHudMixin {
	@Shadow
	@Final
	private MinecraftClient client;

	@Shadow
	@Final
	private Map<UUID, ClientBossBar> bossBars;

	@Shadow
	protected abstract void renderBossBar(DrawContext context, int x, int y, BossBar bossBar);

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void fabisafio$barrasDeJefe(DrawContext ctx, CallbackInfo ci) {
		boolean alguna = false;
		for (ClientBossBar b : this.bossBars.values()) {
			if (BarrasJefe.tipo(b) >= 0) {
				alguna = true;
				break;
			}
		}
		if (!alguna) {
			return;
		}
		ci.cancel();
		int ancho = ctx.getScaledWindowWidth();
		int y = 12;
		for (ClientBossBar b : this.bossBars.values()) {
			if (BarrasJefe.tipo(b) >= 0) {
				y += BarrasJefe.dibujar(ctx, b, ancho / 2, y, this.client.textRenderer);
			} else {
				this.renderBossBar(ctx, ancho / 2 - 91, y, b);
				Text nombre = b.getName();
				int w = this.client.textRenderer.getWidth(nombre);
				ctx.drawTextWithShadow(this.client.textRenderer, nombre, ancho / 2 - w / 2, y - 9, 0xFFFFFF);
				y += 19;
			}
			if (y >= ctx.getScaledWindowHeight() / 2) {
				break;
			}
		}
	}
}
