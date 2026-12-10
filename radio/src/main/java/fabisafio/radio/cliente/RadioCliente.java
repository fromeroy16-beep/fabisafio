package fabisafio.radio.cliente;

import fabisafio.radio.Radio;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class RadioCliente implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Radio.abrirPantalla = PantallaRadio::abrir;
		Radio.abrirPantallaMano = PantallaRadio::abrirMano;
		Radio.latido = Sonido::visto;
		ClientTickEvents.END_CLIENT_TICK.register(Sonido::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Sonido.cerrarTodo());
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Sonido.cerrarTodo());
	}
}
