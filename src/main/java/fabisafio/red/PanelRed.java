package fabisafio.red;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Los paquetes del panel de operador (solo los usa quien lo tiene: el servidor y el jar del panel). */
public final class PanelRed {
	private static boolean listo;

	private PanelRed() {
	}

	public static synchronized void registrar() {
		if (listo) {
			return;
		}
		listo = true;
		PayloadTypeRegistry.playS2C().register(PanelS2C.ID, PanelS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(CatalogoS2C.ID, CatalogoS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(LanzarC2S.ID, LanzarC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(PanelC2S.ID, PanelC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(PanelHolaC2S.ID, PanelHolaC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(VidaC2S.ID, VidaC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(CasinoPedirC2S.ID, CasinoPedirC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(CasinoGuardarC2S.ID, CasinoGuardarC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(CasinoDatosS2C.ID, CasinoDatosS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(ApuestasPedirC2S.ID, ApuestasPedirC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(ApuestasGuardarC2S.ID, ApuestasGuardarC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(ApuestasDatosS2C.ID, ApuestasDatosS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(ReglasPedirC2S.ID, ReglasPedirC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(ReglasEditarC2S.ID, ReglasEditarC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(ReglasDatosS2C.ID, ReglasDatosS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(ClipsPedirC2S.ID, ClipsPedirC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(ClipsDatosS2C.ID, ClipsDatosS2C.CODEC);
		PayloadTypeRegistry.playC2S().register(AldeanoPedirC2S.ID, AldeanoPedirC2S.CODEC);
		PayloadTypeRegistry.playC2S().register(AldeanoGuardarC2S.ID, AldeanoGuardarC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(AldeanoDatosS2C.ID, AldeanoDatosS2C.CODEC);
	}
}
