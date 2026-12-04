package fabisafio.criaturas;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Los sonidos deben registrarse igual que en el servidor (mismos nombres). */
public class ModSounds {
	public static final SoundEvent BANG = reg("flashbang.bang");
	public static final SoundEvent TINNITUS = reg("flashbang.tinnitus");

	private static SoundEvent reg(String path) {
		Identifier id = Identifier.of("fabisafio_criaturas", path);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void init() {
	}
}
