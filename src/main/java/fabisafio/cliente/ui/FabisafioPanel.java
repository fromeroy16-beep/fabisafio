package fabisafio.cliente.ui;

import fabisafio.cliente.ClienteDatos;
import fabisafio.cliente.FabisafioCliente;
import fabisafio.red.CatalogoS2C;
import fabisafio.red.PanelRed;
import fabisafio.red.PanelS2C;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Arranque del panel de operador: se enchufa a la vista y recibe los datos del servidor. */
public class FabisafioPanel implements ModInitializer, ClientModInitializer {
	@Override
	public void onInitialize() {
		PanelRed.registrar();
	}

	@Override
	public void onInitializeClient() {
		FabisafioCliente.panelOperador = Selector::new;
		ClientPlayNetworking.registerGlobalReceiver(PanelS2C.ID, (p, ctx) -> ClienteDatos.recibir(p));
		ClientPlayNetworking.registerGlobalReceiver(CatalogoS2C.ID, (p, ctx) -> ClienteDatos.recibirCatalogo(p));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.CasinoDatosS2C.ID, (p, ctx) -> PantallaTragamonedas.recibir(p.json()));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.ApuestasDatosS2C.ID, (p, ctx) -> PantallaApuestas.recibir(p.json()));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.AldeanoDatosS2C.ID, (p, ctx) -> PantallaAldeanoPanel.recibir(p.json()));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.ReglasDatosS2C.ID, (p, ctx) -> PantallaReglas.recibir(p.json()));
		ClientPlayNetworking.registerGlobalReceiver(fabisafio.red.ClipsDatosS2C.ID, (p, ctx) -> PantallaClips.recibir(p.json()));
		// se presenta al servidor al entrar: sin esto (paneles anteriores a la 2.42.0) el servidor lo echa
		ClientPlayConnectionEvents.JOIN.register((h, sender, c) -> {
			if (ClientPlayNetworking.canSend(fabisafio.red.PanelHolaC2S.ID)) {
				ClientPlayNetworking.send(new fabisafio.red.PanelHolaC2S(fabisafio.red.PanelHolaC2S.CLAVE));
			}
		});
		// al salir del servidor el panel se queda sin nada: lo que sabe es de ese servidor
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> ClienteDatos.olvidarCatalogo());
	}
}
