package fabisafio.mercado.vista;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class MercadoVistaCliente implements ClientModInitializer {
	private static Item armado;

	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.INSTANCE.putBlock(MercadoVista.planta, RenderLayer.getCutout());
		HudRenderCallback.EVENT.register(MercadoVistaCliente::dibujarArmado);
	}

	/** Mientras fumas en primera persona: el armado sube a la boca, se mueve un poco, la brasa brilla y sube humo. */
	private static void dibujarArmado(DrawContext ctx, RenderTickCounter tc) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientPlayerEntity p = mc.player;
		if (p == null || !p.isUsingItem() || !mc.options.getPerspective().isFirstPerson() || mc.options.hudHidden) {
			return;
		}
		if (armado == null) {
			armado = Registries.ITEM.get(Identifier.of(MercadoVista.ID, "armado"));
		}
		ItemStack pila = p.getActiveItem();
		if (pila.isEmpty() || pila.getItem() != armado) {
			return;
		}
		float delta = tc.getTickDelta(true);
		float progreso = MathHelper.clamp((60 - p.getItemUseTimeLeft() + delta) / 60.0F, 0.0F, 1.0F);
		float sube = MathHelper.clamp(progreso / 0.15F, 0.0F, 1.0F);
		float suave = sube * sube * (3.0F - 2.0F * sube);
		int w = ctx.getScaledWindowWidth();
		int h = ctx.getScaledWindowHeight();
		float t = (p.age + delta);
		float calada = (float) Math.sin(t * 0.35F) * 2.0F * suave;
		float x = w * 0.66F + (w * 0.52F - w * 0.66F) * suave;
		float y = h * 0.92F + (h * 0.66F - h * 0.92F) * suave + calada;
		float escala = 5.0F;

		ctx.getMatrices().push();
		ctx.getMatrices().translate(x, y, 0.0F);
		ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-8.0F * suave));
		ctx.getMatrices().scale(escala, escala, 1.0F);
		ctx.drawItem(pila, -8, -8);
		ctx.getMatrices().pop();

		// punta del cigarro (esquina superior derecha de la textura)
		float tx = x + 5.0F * escala - 1.0F * escala * suave;
		float ty = y - 5.0F * escala + 1.0F * escala * suave;
		float brillo = 0.55F + 0.45F * (float) Math.sin(t * 0.5F);
		int brasa = ((int) (200 * brillo) << 24) | 0xFF5A14;
		int bx = Math.round(tx);
		int by = Math.round(ty);
		ctx.fill(bx - 3, by - 3, bx + 3, by + 3, brasa);

		if (suave > 0.5F) {
			for (int i = 0; i < 4; i++) {
				float fase = ((t * 0.03F) + i * 0.25F) % 1.0F;
				float hx = tx + (float) Math.sin(fase * 7.0F + i * 1.7F) * 9.0F;
				float hy = ty - 6.0F - fase * 70.0F;
				int alfa = (int) ((1.0F - fase) * 110.0F);
				int tam = 3 + (int) (fase * 6.0F);
				int c = (alfa << 24) | 0xD0D0D0;
				ctx.fill(Math.round(hx), Math.round(hy), Math.round(hx) + tam, Math.round(hy) + tam, c);
			}
		}
	}
}
