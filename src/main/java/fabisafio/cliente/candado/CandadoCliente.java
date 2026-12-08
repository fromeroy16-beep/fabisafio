package fabisafio.cliente.candado;

import fabisafio.hermandad.CandadoRed;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

/** Recibe la orden de abrir el menú del candado de un bloque. */
public final class CandadoCliente {
	private CandadoCliente() {
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(CandadoRed.AbrirS2C.ID, (m, ctx) -> MinecraftClient.getInstance().setScreen(new PantallaCandado(m)));
	}
}
