package fabisafio.criaturas;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class FabisafioCriaturasVista implements ModInitializer {
	@Override
	public void onInitialize() {
		ModSounds.init();
		PayloadTypeRegistry.playS2C().register(FlashPayload.ID, FlashPayload.CODEC);
		ModEntities.init();
	}
}
