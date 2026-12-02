package fabisafio.angeles.vista;

import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Sonidos del mod (se definen en sounds.json; no hace falta registrarlos). */
final class ModSonidos {
	static final SoundEvent SALVADO_EPICO = de("salvado.epico");
	static final SoundEvent SALVADO_LEYENDA = de("salvado.leyenda");
	static final SoundEvent MUERTE = de("muerte");

	private ModSonidos() {
	}

	private static SoundEvent de(String path) {
		return SoundEvent.of(Identifier.of("fabisafio_angeles", path));
	}

	static SoundEvent vanilla(String path) {
		return Registries.SOUND_EVENT.get(Identifier.of("minecraft", path));
	}
}
