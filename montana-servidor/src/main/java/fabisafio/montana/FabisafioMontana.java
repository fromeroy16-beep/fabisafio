package fabisafio.montana;

import net.fabricmc.api.ModInitializer;

/** La montaña del spawn, como mod aparte que solo va en el servidor. */
public class FabisafioMontana implements ModInitializer {
	@Override
	public void onInitialize() {
		Montana.registrar();
	}
}
