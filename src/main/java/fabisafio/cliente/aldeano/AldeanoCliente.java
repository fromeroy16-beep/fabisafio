package fabisafio.cliente.aldeano;

import fabisafio.aldeano.Aldeano;
import fabisafio.aldeano.AldeanoRed;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

/** Lo que el cliente registra para el Aldeano Fabisafío: dibujo de la entidad, del bloque, del objeto y la pantalla de tratos. */
public final class AldeanoCliente {
	private AldeanoCliente() {
	}

	public static void registrar() {
		EntityRendererRegistry.register(Aldeano.ENTIDAD, AldeanoRender::new);
		BlockEntityRendererFactories.register(Aldeano.BE, AldeanoBloqueRender::new);
		BuiltinItemRendererRegistry.INSTANCE.register(Aldeano.ITEM, (pila, modo, ps, buf, luz, overlay) -> AldeanoItemRender.dibujar(ps, buf, luz, overlay));
		ClientPlayNetworking.registerGlobalReceiver(AldeanoRed.EstadoS2C.ID, (m, ctx) -> recibir(m));
	}

	private static void recibir(AldeanoRed.EstadoS2C m) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof PantallaAldeano p && p.es(m.entidad())) {
			p.actualizar(m.json());
		} else if (m.abrir()) {
			mc.setScreen(new PantallaAldeano(m.entidad(), m.json()));
		}
	}
}
