package fabisafio.creepers.metal;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Identifier;

/** Dibujo del creeper metálico y el escudo roto que avisa de que la armadura está apagada. */
public class CreeperMetalCliente implements ClientModInitializer {
	private static final Identifier ESCUDO = Identifier.of("fabisafio_creepers", "textures/gui/escudo_roto.png");
	private static final int ANCHO = 14, ALTO = 17;
	private static int ticks;
	private static ClientPlayerEntity ultimo;

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(CreeperMetalVista.TIPO, MetalCreeperRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(ArmaduraPayload.ID, (payload, ctx) -> ticks = Math.max(0, payload.ticks()));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player != ultimo) {
				ultimo = mc.player;
				ticks = 0;
			}
			if (ticks > 0) {
				ticks--;
			}
		});
		HudRenderCallback.EVENT.register((DrawContext g, net.minecraft.client.render.RenderTickCounter tc) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (ticks <= 0 || mc.player == null || mc.interactionManager == null || !mc.interactionManager.hasStatusBars()) {
				return;
			}
			// en el último segundo titila
			if (ticks < 16 && (ticks / 2) % 2 == 1) {
				return;
			}
			int x = g.getScaledWindowWidth() / 2 - 91;
			int y = g.getScaledWindowHeight() - 39 - ALTO - 1;
			g.drawTexture(ESCUDO, x, y, 0, 0, ANCHO, ALTO, ANCHO, ALTO);
		});
	}
}
