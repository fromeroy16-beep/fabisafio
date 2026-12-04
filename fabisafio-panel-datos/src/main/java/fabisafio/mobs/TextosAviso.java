package fabisafio.mobs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mensajes ya escritos para las ruletas amarilla (mobs nuevos) y naranja (cambios de dificultad). Esta copia viene VACÍA: la
 * descripción de cada mob y de cada cambio la manda el servidor cuando el operador abre el panel. Aquí solo está la forma de
 * armar el anuncio con ellas.
 */
public final class TextosAviso {
	/** Cuántas frases distintas hay para anunciar mobs. */
	public static final int FRASES_MOBS = 4;

	private record Mob(String nombre, boolean fem, String que) {
	}

	private static volatile Map<String, Mob> MOBS = Map.of();
	private static volatile Map<String, String> CAMBIOS = Map.of();

	private TextosAviso() {
	}

	/** Lo que mandó el servidor: "M␟id␟nombre␟fem␟descripción" y "C␟id␟texto". Vacío = olvidar todo. */
	public static void cargar(List<String> lineas) {
		Map<String, Mob> mobs = new HashMap<>();
		Map<String, String> cambios = new HashMap<>();
		for (String linea : lineas) {
			String[] x = linea.split("\u001f", -1);
			if (x.length == 5 && x[0].equals("M")) {
				mobs.put(x[1], new Mob(x[2], Boolean.parseBoolean(x[3]), x[4]));
			} else if (x.length == 3 && x[0].equals("C")) {
				cambios.put(x[1], x[2]);
			}
		}
		MOBS = Map.copyOf(mobs);
		CAMBIOS = Map.copyOf(cambios);
	}

	/** Nombre propio del mob nuevo, o null si el servidor no lo mandó. */
	public static String nombre(String id) {
		Mob m = MOBS.get(id);
		return m == null ? null : m.nombre;
	}

	private static String un(Mob m) {
		return (m.fem ? "una " : "un ") + m.nombre;
	}

	private static String el(Mob m) {
		return (m.fem ? "la " : "el ") + m.nombre;
	}

	private static String lista(List<String> l) {
		if (l.size() <= 1) {
			return l.isEmpty() ? "" : l.get(0);
		}
		return String.join(", ", l.subList(0, l.size() - 1)) + " y " + l.get(l.size() - 1);
	}

	/**
	 * Anuncio de mobs nuevos con su descripción. frase = cuál de las {@link #FRASES_MOBS} variantes. alterno = nombre a usar
	 * si el mob no está en la lista (otro mod).
	 */
	public static String mobs(List<String> ids, int frase, java.util.function.Function<String, String> alterno) {
		Map<String, Mob> conocidos = MOBS;
		List<Mob> ms = new ArrayList<>();
		for (String id : ids) {
			Mob m = conocidos.get(id);
			ms.add(m != null ? m : new Mob(alterno.apply(id), false, ""));
		}
		if (ms.isEmpty()) {
			return "";
		}
		int v = Math.floorMod(frase, FRASES_MOBS);
		StringBuilder fin = new StringBuilder();
		for (Mob m : ms) {
			if (m.que.isEmpty()) {
				continue;
			}
			if (fin.length() > 0) {
				fin.append(' ');
			}
			fin.append(ms.size() == 1 ? m.que : m.nombre + ": " + m.que);
		}
		String cola = fin.length() == 0 ? "" : " " + fin;
		if (ms.size() == 1) {
			Mob m = ms.get(0);
			return switch (v) {
				case 0 -> "¡Se ha avistado " + un(m) + "! " + (cola.isEmpty() ? "" : cola.trim());
				case 1 -> "¡" + capital(el(m)) + " ha emergido!" + cola;
				case 2 -> "Se ha visto una nueva criatura enviada por Peñis: " + el(m) + "." + cola;
				default -> "Ahora spawneará " + el(m) + "." + cola;
			};
		}
		List<String> nombres = new ArrayList<>(), conArticulo = new ArrayList<>();
		for (Mob m : ms) {
			nombres.add(m.nombre);
			conArticulo.add(el(m));
		}
		return switch (v) {
			case 0 -> "¡Se han avistado nuevas criaturas: " + lista(nombres) + "!" + cola;
			case 1 -> "¡Han emergido " + lista(conArticulo) + "!" + cola;
			case 2 -> "Se han visto nuevas criaturas enviadas por Peñis: " + lista(nombres) + "." + cola;
			default -> "Ahora spawnearán " + lista(conArticulo) + "." + cola;
		};
	}

	private static String capital(String s) {
		return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
	}

	/** Anuncio de los cambios de dificultad elegidos (el texto de cada uno, seguidos). */
	public static String cambios(List<String> ids) {
		Map<String, String> conocidos = CAMBIOS;
		StringBuilder s = new StringBuilder();
		for (String id : ids) {
			String t = conocidos.get(id);
			if (t == null) {
				continue;
			}
			if (s.length() > 0) {
				s.append(' ');
			}
			s.append(t);
		}
		return s.toString();
	}
}
