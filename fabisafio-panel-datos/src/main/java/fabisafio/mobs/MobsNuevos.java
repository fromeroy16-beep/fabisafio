package fabisafio.mobs;

import java.util.ArrayList;
import java.util.List;

/**
 * Los mobs nuevos que el panel muestra. Esta copia no sabe cuáles son: el servidor manda los grupos ("Nombre|id,id") cuando
 * el operador abre el panel.
 */
public final class MobsNuevos {
	/** Un mod de mobs nuevos y sus mobs (pestaña del panel). */
	public record Grupo(String nombre, List<String> ids) {
	}

	private MobsNuevos() {
	}

	/** Sin datos del servidor no hay nada que mostrar. */
	public static List<Grupo> grupos() {
		return List.of();
	}

	/** Lo que mandó el servidor: líneas "Nombre|id,id". */
	public static List<Grupo> gruposDeTexto(List<String> lineas) {
		List<Grupo> g = new ArrayList<>();
		for (String l : lineas) {
			int i = l.indexOf('|');
			if (i <= 0) {
				continue;
			}
			List<String> ids = new ArrayList<>();
			for (String id : l.substring(i + 1).split(",")) {
				if (!id.isBlank()) {
					ids.add(id.trim());
				}
			}
			if (!ids.isEmpty()) {
				g.add(new Grupo(l.substring(0, i), List.copyOf(ids)));
			}
		}
		return List.copyOf(g);
	}
}
