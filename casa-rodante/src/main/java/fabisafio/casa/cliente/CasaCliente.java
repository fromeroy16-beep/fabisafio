package fabisafio.casa.cliente;

import fabisafio.casa.CasaRodante;
import fabisafio.casa.CasaRodanteEntity;
import fabisafio.casa.Choques;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.text.Text;

public class CasaCliente implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(CasaRodante.TIPO, CasaRenderer::new);
		CasaRodanteEntity.CLIENTE = new CasaRodanteEntity.Cliente() {
			@Override
			public int entrada() {
				GameOptions o = MinecraftClient.getInstance().options;
				int r = 0;
				if (o.forwardKey.isPressed()) {
					r |= CasaRodanteEntity.ADELANTE;
				}
				if (o.backKey.isPressed()) {
					r |= CasaRodanteEntity.ATRAS;
				}
				if (o.jumpKey.isPressed()) {
					r |= CasaRodanteEntity.SUBIR;
				}
				if (o.sprintKey.isPressed()) {
					r |= CasaRodanteEntity.BAJAR;
				}
				return r;
			}

			@Override
			public void aviso() {
				MinecraftClient.getInstance().inGameHud.setOverlayMessage(
					Text.literal("W avanzar · Espacio subir · Ctrl bajar · Shift salir"), false);
			}
		};
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player != null && mc.world != null && !mc.isPaused()) {
				Choques.tickJugador(mc.player, mc.options.forwardKey.isPressed(), mc.options.jumpKey.isPressed());
			}
		});
	}
}
