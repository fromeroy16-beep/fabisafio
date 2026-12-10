package fabisafio.limusina.cliente;

import fabisafio.limusina.Limusina;
import fabisafio.limusina.LimusinaEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.text.Text;

public class LimusinaCliente implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(Limusina.TIPO, LimusinaRenderer::new);
		LimusinaEntity.CLIENTE = new LimusinaEntity.Cliente() {
			@Override
			public int entrada() {
				GameOptions o = MinecraftClient.getInstance().options;
				int r = 0;
				if (o.forwardKey.isPressed()) {
					r |= LimusinaEntity.ADELANTE;
				}
				if (o.backKey.isPressed()) {
					r |= LimusinaEntity.ATRAS;
				}
				if (o.jumpKey.isPressed()) {
					r |= LimusinaEntity.SUBIR;
				}
				if (o.sprintKey.isPressed()) {
					r |= LimusinaEntity.BAJAR;
				}
				return r;
			}

			@Override
			public void aviso() {
				MinecraftClient.getInstance().inGameHud.setOverlayMessage(
					Text.literal("W avanzar · Espacio subir · Ctrl bajar · Shift salir"), false);
			}
		};
	}
}
