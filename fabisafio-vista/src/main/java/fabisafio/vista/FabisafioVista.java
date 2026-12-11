package fabisafio.vista;

import fabisafio.aldeano.Aldeano;
import fabisafio.aurorita.Aurorita;
import fabisafio.cambios.Ojos;
import fabisafio.corazones.Corazones;
import fabisafio.economia.Cajero;
import fabisafio.economia.CajeroRed;
import fabisafio.economia.Tragamonedas;
import fabisafio.economia.Fabitas;
import fabisafio.economia.mesa.Mesa;
import fabisafio.economia.mesa.MesaRed;
import fabisafio.pilar.Pilar;
import fabisafio.red.AvisoS2C;
import fabisafio.red.BaileS2C;
import fabisafio.red.CambiosS2C;
import fabisafio.red.PenisS2C;
import fabisafio.red.RuletaS2C;
import fabisafio.red.SkinS2C;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Registra lo mismo que el servidor (objetos, bloques, efectos y paquetes) para que el cliente lo reconozca. */
public class FabisafioVista implements ModInitializer {
	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(RuletaS2C.ID, RuletaS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(AvisoS2C.ID, AvisoS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(SkinS2C.ID, SkinS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(BaileS2C.ID, BaileS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(CambiosS2C.ID, CambiosS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(PenisS2C.ID, PenisS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.ReglasS2C.ID, fabisafio.red.ReglasS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.GuiaDatosS2C.ID, fabisafio.red.GuiaDatosS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.SacudidaS2C.ID, fabisafio.red.SacudidaS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.PenisFinalS2C.ID, fabisafio.red.PenisFinalS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(fabisafio.red.JabalinaS2C.ID, fabisafio.red.JabalinaS2C.CODEC);
		fabisafio.guia.RecetaGuia.registrar();
		PalosVista.registrar();
		fabisafio.coliseo.PenisEntity.registrar();
		fabisafio.hermandad.CandadoRed.registrarTipos();
		Ojos.cargar();
		fabisafio.bunker.ZonaSegura.cargar();
		Pilar.registrar();
		fabisafio.silvestrita.Silvestrita.registrar();
		Aurorita.registrar();
		fabisafio.estelita.Estelita.registrar();
		Corazones.registrar();
		fabisafio.totem.Totems.registrar();
		fabisafio.bunker.PuertaBunker.registrar();
		CajeroRed.registrarTipos();
		Fabitas.registrar();
		Cajero.registrar();
		Tragamonedas.registrar();
		fabisafio.economia.epica.Epica.registrar();
		fabisafio.decoracion.Galaxias.registrar();
		MesaRed.registrarTipos();
		Mesa.registrar();
		Aldeano.registrar();
		fabisafio.pool.Pool.registrar();
		fabisafio.meteoritos.Meteoritos.registrar();
		fabisafio.supernova.Supernova.registrar();
		fabisafio.agujero.Agujeros.registrar();
		PestanasEconomia.registrar();
	}
}
