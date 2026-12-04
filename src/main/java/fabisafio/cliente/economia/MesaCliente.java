package fabisafio.cliente.economia;

import fabisafio.economia.mesa.JuegoMesa;
import fabisafio.economia.mesa.MesaRed;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

/** La entrada de los paquetes de las mesas: abre la pantalla o refresca la que ya está abierta. */
public final class MesaCliente {
	private MesaCliente() {
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(MesaRed.EstadoS2C.ID, (m, ctx) -> recibir(m));
		net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(fabisafio.economia.mesa.Mesa.BE_RULETA, RuletaRender::new);
	}

	private static void recibir(MesaRed.EstadoS2C m) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof PantallaMesa p && p.es(m.pos())) {
			p.actualizar(m.json());
			return;
		}
		if (m.abrir()) {
			JuegoMesa j = JuegoMesa.de(m.juego());
			if (j != null) {
				mc.setScreen(new PantallaMesa(m.pos(), j, m.json()));
			}
		}
	}
}
