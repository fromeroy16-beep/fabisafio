package fabisafio.angeles;

import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Sonidos del mod. No se registran: el servidor los manda por su identificador y el cliente los reproduce con su sounds.json. */
public final class ModSonidos {
	public static final SoundEvent SALVADO_EPICO = de("salvado.epico");
	public static final SoundEvent SALVADO_LEYENDA = de("salvado.leyenda");
	public static final SoundEvent MUERTE = de("muerte");

	private ModSonidos() {
	}

	private static SoundEvent de(String path) {
		return SoundEvent.of(Identifier.of("fabisafio_angeles", path));
	}

	public static SoundEvent vanilla(String path) {
		return Registries.SOUND_EVENT.get(Identifier.of("minecraft", path));
	}

	public static void init() {
	}
}
