package fabisafio.cliente.guia;

import java.util.ArrayList;
import java.util.List;

/** Lo que manda el servidor para la pestaña Activos de la guía: cambios de dificultad (naranja) y Momentos Peñis (rojo). */
public final class ActivosCliente {
	public record Entrada(boolean rojo, String titulo, String texto) {
	}

	private static volatile List<Entrada> lista = List.of();

	private ActivosCliente() {
	}

	public static List<Entrada> lista() {
		return lista;
	}

	public static void recibir(String datos) {
		List<Entrada> l = new ArrayList<>();
		if (datos != null && !datos.isEmpty()) {
			for (String e : datos.split("\u001e")) {
				String[] c = e.split("\u001f", -1);
				if (c.length >= 3) {
					l.add(new Entrada("rojo".equals(c[0]), c[1], c[2]));
				}
			}
		}
		lista = List.copyOf(l);
	}
}
