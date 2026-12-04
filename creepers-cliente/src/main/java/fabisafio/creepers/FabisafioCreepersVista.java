package fabisafio.creepers;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class FabisafioCreepersVista implements ModInitializer {
	@Override
	public void onInitialize() {
		ModSounds.init();
		ModEntities.init();
		PayloadTypeRegistry.playS2C().register(PastelPayload.ID, PastelPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(RaicesPayload.ID, RaicesPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(TeclaPayload.ID, TeclaPayload.CODEC);
	}
}
