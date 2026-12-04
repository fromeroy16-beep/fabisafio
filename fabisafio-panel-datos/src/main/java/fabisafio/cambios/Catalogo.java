package fabisafio.cambios;

import java.util.ArrayList;
import java.util.List;

/**
 * Cambios de dificultad de la ruleta naranja, para el panel de operador. Esta copia viene VACÍA: el servidor manda la lista
 * (qué cambios hay, en qué pestaña) cuando el operador abre el panel y aquí solo se guarda mientras dura la conexión.
 */
public final class Catalogo {
	public static String[] PESTANAS = new String[0];

	public record Cambio(String id, int pestana, String nombre) {
	}

	public static List<Cambio> LISTA = List.of();

	private Catalogo() {
	}

	public static Cambio de(String id) {
		for (Cambio c : LISTA) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}

	public static int cuantos(int pestana) {
		int n = 0;
		for (Cambio c : LISTA) {
			if (c.pestana() == pestana) {
				n++;
			}
		}
		return n;
	}

	/** Lo que mandó el servidor: nombres de pestañas y líneas "id␟pestaña␟nombre". Vacío = olvidar todo. */
	public static void cargar(List<String> pestanas, List<String> cambios) {
		List<Cambio> l = new ArrayList<>();
		for (String linea : cambios) {
			String[] x = linea.split("\u001f", -1);
			if (x.length != 3) {
				continue;
			}
			try {
				l.add(new Cambio(x[0], Integer.parseInt(x[1]), x[2]));
			} catch (NumberFormatException ignorado) {
				// línea rara: se salta
			}
		}
		PESTANAS = pestanas.toArray(new String[0]);
		LISTA = List.copyOf(l);
	}
}
