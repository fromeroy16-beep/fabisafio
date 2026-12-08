package fabisafio.hermandad;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Un equipo de jugadores. El fundador es Maestro y es quien puede invitar, expulsar y disolver. */
public final class Hermandad {
	public static final int MAX_MIEMBROS = 16;

	public final UUID id;
	public String nombre;
	public UUID fundador;
	public int color = 0xFFFFFF;
	public final Map<UUID, Rango> miembros = new LinkedHashMap<>();

	public Hermandad(UUID id, String nombre, UUID fundador) {
		this.id = id;
		this.nombre = nombre;
		this.fundador = fundador;
	}

	public boolean esMiembro(UUID j) {
		return miembros.containsKey(j);
	}

	public boolean gestiona(UUID j) {
		Rango r = miembros.get(j);
		return r == Rango.MAESTRO || r == Rango.OFICIAL;
	}
}
