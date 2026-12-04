package fabisafio.momento;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Los Momentos Peñis que se eligen en la ruleta roja, para el panel de operador. Esta copia viene VACÍA: el servidor manda cada
 * momento con su texto y sus reglas (cuáles chocan entre sí, cuáles son maldiciones) cuando el operador abre el panel.
 */
public final class Momentos {
	/** reloj = el contador es el tiempo para ponerse a salvo. listo = ya se puede lanzar. */
	public record Momento(String id, String nombre, String texto, boolean reloj, boolean listo) {
	}

	public static List<Momento> TODOS = List.of();
	private static volatile Set<String> maldiciones = Set.of();
	private static volatile Set<String> sinCielo = Set.of();
	private static volatile Map<String, Set<String>> choca = Map.of();

	private Momentos() {
	}

	/** Lo que mandó el servidor: "id␟nombre␟texto␟reloj␟listo␟maldición␟sinCielo␟choca,choca". Vacío = olvidar todo. */
	public static void cargar(List<String> lineas) {
		List<Momento> todos = new ArrayList<>();
		Set<String> mal = new HashSet<>(), cielo = new HashSet<>();
		Map<String, Set<String>> ch = new HashMap<>();
		for (String linea : lineas) {
			String[] x = linea.split("\u001f", -1);
			if (x.length != 8) {
				continue;
			}
			todos.add(new Momento(x[0], x[1], x[2], Boolean.parseBoolean(x[3]), Boolean.parseBoolean(x[4])));
			if (Boolean.parseBoolean(x[5])) {
				mal.add(x[0]);
			}
			if (Boolean.parseBoolean(x[6])) {
				cielo.add(x[0]);
			}
			Set<String> c = new HashSet<>();
			for (String o : x[7].split(",")) {
				if (!o.isBlank()) {
					c.add(o);
				}
			}
			ch.put(x[0], Set.copyOf(c));
		}
		maldiciones = Set.copyOf(mal);
		sinCielo = Set.copyOf(cielo);
		choca = Map.copyOf(ch);
		TODOS = List.copyOf(todos);
	}

	public static Momento de(String id) {
		for (Momento m : TODOS) {
			if (m.id().equals(id)) {
				return m;
			}
		}
		return null;
	}

	/** Si dos momentos se contradicen (lo dice el servidor). */
	public static boolean chocan(String a, String b) {
		if (a.equals(b)) {
			return false;
		}
		Set<String> c = choca.get(a);
		return c != null && c.contains(b);
	}

	public static boolean chocaCon(String id, Collection<String> elegidos) {
		for (String o : elegidos) {
			if (chocan(o, id)) {
				return true;
			}
		}
		return false;
	}

	/** Duran hasta que alguien cae (la Luna y las demás maldiciones): sin contador. */
	public static boolean esMaldicion(String id) {
		return maldiciones.contains(id);
	}

	/** Para el panel: "Cama" en vez de "Maldición de la Cama". */
	public static String corto(Momento m) {
		return m.nombre().replace("Maldición de la ", "").replace("Maldición del ", "");
	}

	/** Alguno de los elegidos necesita el cielo a la vista: con él no hay cielo rojo. */
	public static boolean sinCielo(Collection<String> elegidos) {
		Set<String> s = sinCielo;
		for (String id : elegidos) {
			if (s.contains(id)) {
				return true;
			}
		}
		return false;
	}

	public static boolean conReloj(Collection<String> elegidos) {
		for (String id : elegidos) {
			Momento m = de(id);
			if (m != null && m.reloj()) {
				return true;
			}
		}
		return false;
	}

	/** Lo que sale en el anuncio si no se escribe otro texto. */
	public static String textoDe(Collection<String> elegidos) {
		StringBuilder s = new StringBuilder();
		for (String id : elegidos) {
			Momento m = de(id);
			if (m != null) {
				if (s.length() > 0) {
					s.append(' ');
				}
				s.append(m.texto());
			}
		}
		return s.toString();
	}

	/** "05:00", "1:30:00" o minutos sueltos ("5"). 0 = sin contador; -1 = no válido. */
	public static int leerContador(String s) {
		if (s == null || s.isBlank()) {
			return 0;
		}
		try {
			String[] p = s.trim().split(":");
			int total = 0;
			if (p.length == 1) {
				total = Integer.parseInt(p[0]) * 60;
			} else if (p.length <= 3) {
				for (String x : p) {
					total = total * 60 + Integer.parseInt(x.isEmpty() ? "0" : x);
				}
			} else {
				return -1;
			}
			return total > 86400 ? -1 : total;
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
