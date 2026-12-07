package fabisafio.economia.casino;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Qué cobra el tragamonedas y qué da cada símbolo. El premio es el objeto que se repite en la pantalla (2 o 3 veces) y
 * el operador decide la cantidad; solo las monedas de fabitas dan fabitas. El archivo vive solo en el servidor (ver
 * ArchivoCasino); los operadores lo editan desde el panel y los jugadores nunca reciben nada de esto.
 */
public final class ConfigTragamonedas {
	/** Valores que usa el selector de objetos del panel. */
	public static final String COMODIN = "*";
	public static final String FABITAS = "fabitas";
	/** Versión del formato del archivo: la 2 es "el premio es el objeto que se repite". */
	public static final int VERSION = 2;
	public static final int MAX_SIMBOLOS = 8;
	public static final int MAX_CANTIDAD = 2304;
	public static final long MAX_COBRO = 10_000L;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Gson GSON_COMPACTO = new Gson();

	/** Qué tragamonedas es: 0 clásica, 1 Aurorita, 2 Negra. Cada una tiene su archivo y su tabla. */
	public int nivel;
	/** 0 si el archivo es del formato anterior (con lista de premios). */
	public int version;
	/** Fabitas que cuesta cada tirada. */
	public long cobro = 5L;
	/** De cada 100 tiradas que saldrían con premio, cuántas la casa deja sin premio (se rompe la repetición). */
	public int casa = 25;
	public List<Simbolo> simbolos = new ArrayList<>();

	/** Una cara de los rodillos: cuánto sale y cuántos de ese objeto da cuando se repite 2 o 3 veces. */
	public static class Simbolo {
		public String item;
		public int peso = 1;
		public int dosMin = 1;
		public int dosMax = 1;
		public int tresMin = 3;
		public int tresMax = 3;

		public Simbolo() {
		}

		public Simbolo(String item, int peso, int dosMin, int dosMax, int tresMin, int tresMax) {
			this.item = item;
			this.peso = peso;
			this.dosMin = dosMin;
			this.dosMax = dosMax;
			this.tresMin = tresMin;
			this.tresMax = tresMax;
		}

		/** Si el símbolo es una moneda de fabitas, cuánto vale cada una (1, 10 o 100); 0 si es un objeto cualquiera. */
		public long valorMoneda() {
			return ConfigTragamonedas.valorMoneda(item);
		}

		public int min(int iguales) {
			return iguales >= 3 ? tresMin : dosMin;
		}

		public int max(int iguales) {
			return iguales >= 3 ? tresMax : dosMax;
		}

		/** Cantidad que sale esta vez (entre el mínimo y el máximo). */
		public int cantidad(int iguales, IntUnaryOperator azar) {
			int lo = Math.max(0, min(iguales));
			int hi = Math.max(lo, max(iguales));
			return hi > lo ? lo + azar.applyAsInt(hi - lo + 1) : lo;
		}
	}

	/** Lo que pasó en una tirada: qué símbolo se repitió y cuántas veces (2 o 3). */
	public record Resultado(Simbolo simbolo, int iguales) {
	}

	public static long valorMoneda(String item) {
		if ("fabisafio:fabita_1".equals(item)) {
			return 1L;
		}
		if ("fabisafio:fabita_10".equals(item)) {
			return 10L;
		}
		if ("fabisafio:fabita_100".equals(item)) {
			return 100L;
		}
		return 0L;
	}

	private static Simbolo s(String item, int peso, int dos, int tres) {
		return new Simbolo(item, peso, dos, dos, tres, tres);
	}

	public static ConfigTragamonedas porDefecto() {
		return porDefecto(0);
	}

	/** La tabla de cada tragamonedas: las de nivel cobran mucho más y dan monedas grandes y objetos raros. */
	public static ConfigTragamonedas porDefecto(int nivel) {
		if (nivel == 1) {
			return aurorita();
		}
		if (nivel == 2) {
			return negra();
		}
		ConfigTragamonedas c = new ConfigTragamonedas();
		c.version = VERSION;
		c.cobro = 5L;
		c.simbolos.add(s("minecraft:iron_ingot", 30, 1, 2));
		c.simbolos.add(s("minecraft:gold_ingot", 20, 1, 2));
		c.simbolos.add(s("minecraft:emerald", 12, 1, 3));
		c.simbolos.add(s("minecraft:diamond", 6, 1, 3));
		c.simbolos.add(s("fabisafio:fabita_1", 22, 1, 8));
		c.simbolos.add(s("fabisafio:fabita_10", 9, 1, 5));
		c.simbolos.add(s("fabisafio:fabita_100", 3, 0, 2));
		return c;
	}

	private static ConfigTragamonedas aurorita() {
		ConfigTragamonedas c = new ConfigTragamonedas();
		c.version = VERSION;
		c.nivel = 1;
		c.cobro = 500L;
		c.simbolos.add(new Simbolo("fabisafio:fabita_100", 28, 4, 6, 18, 30));
		c.simbolos.add(new Simbolo("fabisafio:fabita_10", 28, 40, 60, 200, 300));
		c.simbolos.add(new Simbolo("minecraft:diamond", 10, 2, 4, 8, 12));
		c.simbolos.add(new Simbolo("fabisafio:aurorita", 14, 3, 5, 10, 20));
		c.simbolos.add(new Simbolo("minecraft:netherite_scrap", 10, 1, 2, 4, 6));
		c.simbolos.add(new Simbolo("minecraft:netherite_ingot", 10, 0, 1, 2, 4));
		return c;
	}

	private static ConfigTragamonedas negra() {
		ConfigTragamonedas c = new ConfigTragamonedas();
		c.version = VERSION;
		c.nivel = 2;
		c.cobro = 1000L;
		c.simbolos.add(new Simbolo("fabisafio:fabita_100", 28, 8, 12, 40, 64));
		c.simbolos.add(new Simbolo("fabisafio:fabita_10", 26, 80, 130, 400, 650));
		c.simbolos.add(new Simbolo("minecraft:diamond_block", 8, 1, 2, 4, 8));
		c.simbolos.add(new Simbolo("fabisafio:aurorita_block", 8, 1, 2, 3, 6));
		c.simbolos.add(new Simbolo("minecraft:netherite_ingot", 12, 2, 3, 6, 10));
		c.simbolos.add(new Simbolo("minecraft:enchanted_golden_apple", 8, 0, 1, 2, 4));
		c.simbolos.add(new Simbolo("minecraft:nether_star", 6, 0, 0, 1, 2));
		c.simbolos.add(new Simbolo("minecraft:beacon", 4, 0, 0, 1, 1));
		return c;
	}

	public static List<String> carasPorDefecto() {
		List<String> l = new ArrayList<>();
		for (Simbolo s : porDefecto().simbolos) {
			l.add(s.item);
		}
		return l;
	}

	public String aJson() {
		return GSON.toJson(this);
	}

	public String aJsonCompacto() {
		return GSON_COMPACTO.toJson(this);
	}

	public static ConfigTragamonedas desdeJson(String json) {
		try {
			ConfigTragamonedas c = GSON.fromJson(json, ConfigTragamonedas.class);
			return c == null ? null : sanear(c);
		} catch (Exception e) {
			return null;
		}
	}

	/** Para el editor del panel: lee sin tirar nada, para poder tener filas a medio llenar. */
	public static ConfigTragamonedas leerBorrador(String json) {
		try {
			ConfigTragamonedas c = GSON.fromJson(json, ConfigTragamonedas.class);
			if (c != null && c.simbolos == null) {
				c.simbolos = new ArrayList<>();
			}
			return c;
		} catch (Exception e) {
			return null;
		}
	}

	public static boolean itemExiste(String id) {
		Identifier rl = id == null ? null : Identifier.tryParse(id);
		return rl != null && Registries.ITEM.containsId(rl);
	}

	/** Un símbolo nuevo para el editor: con la cantidad de otro objeto parecido, o 1 y 3 si es de los de siempre. */
	public static Simbolo simboloNuevo(String item) {
		for (Simbolo d : porDefecto().simbolos) {
			if (d.item.equals(item)) {
				return d;
			}
		}
		return new Simbolo(item, 10, 1, 1, 3, 3);
	}

	/**
	 * Tira lo que no sirve (objetos que no existen, repetidos, topes) para que la tabla siempre se pueda jugar.
	 * Un archivo del formato anterior (con lista de premios) se reemplaza por la tabla por defecto: ArchivoCasino deja antes una copia.
	 */
	public static ConfigTragamonedas sanear(ConfigTragamonedas c) {
		c.nivel = Math.max(0, Math.min(2, c.nivel));
		if (c.version < VERSION) {
			return porDefecto(c.nivel);
		}
		List<Simbolo> sim = new ArrayList<>();
		if (c.simbolos != null) {
			for (Simbolo s : c.simbolos) {
				if (s == null || !itemExiste(s.item) || sim.size() >= MAX_SIMBOLOS || yaEsta(sim, s.item)) {
					continue;
				}
				s.peso = Math.max(1, Math.min(1000, s.peso));
				s.dosMin = Math.max(0, Math.min(MAX_CANTIDAD, s.dosMin));
				s.dosMax = Math.max(s.dosMin, Math.min(MAX_CANTIDAD, s.dosMax));
				s.tresMin = Math.max(0, Math.min(MAX_CANTIDAD, s.tresMin));
				s.tresMax = Math.max(s.tresMin, Math.min(MAX_CANTIDAD, s.tresMax));
				sim.add(s);
			}
		}
		if (sim.isEmpty()) {
			sim = porDefecto(c.nivel).simbolos;
		}
		c.simbolos = sim;
		c.cobro = Math.max(1L, Math.min(MAX_COBRO, c.cobro));
		c.casa = Math.max(0, Math.min(90, c.casa));
		c.version = VERSION;
		return c;
	}

	private static boolean yaEsta(List<Simbolo> lista, String item) {
		for (Simbolo s : lista) {
			if (s.item.equals(item)) {
				return true;
			}
		}
		return false;
	}

	/** Qué pasó con estas tres caras: el objeto que se repite y cuántas veces, o null si no se repite ninguno. */
	public Resultado resultadoPara(String a, String b, String c) {
		String repetido;
		int iguales;
		if (a.equals(b) && b.equals(c)) {
			repetido = a;
			iguales = 3;
		} else if (a.equals(b) || a.equals(c)) {
			repetido = a;
			iguales = 2;
		} else if (b.equals(c)) {
			repetido = b;
			iguales = 2;
		} else {
			return null;
		}
		for (Simbolo s : simbolos) {
			if (s.item.equals(repetido)) {
				return new Resultado(s, iguales);
			}
		}
		return null;
	}

	private double total() {
		double t = 0;
		for (Simbolo s : simbolos) {
			t += Math.max(0, s.peso);
		}
		return t;
	}

	/** Probabilidad de que salga este símbolo en un rodillo. */
	public double probabilidad(Simbolo s) {
		double t = total();
		return t <= 0 ? 0 : Math.max(0, s.peso) / t;
	}

	/** Probabilidad de que el símbolo se repita en las tres. */
	public double probabilidadTres(Simbolo s) {
		double p = probabilidad(s);
		return p * p * p * (1.0 - casa / 100.0);
	}

	/** Probabilidad de que se repita en exactamente dos. */
	public double probabilidadDos(Simbolo s) {
		double p = probabilidad(s);
		return 3 * p * p * (1 - p) * (1.0 - casa / 100.0);
	}

	/** Probabilidad de ganar algo (que se repita un símbolo que da al menos un objeto). */
	public double probabilidadGanar() {
		double g = 0;
		for (Simbolo s : simbolos) {
			if (s.max(2) > 0) {
				g += probabilidadDos(s);
			}
			if (s.max(3) > 0) {
				g += probabilidadTres(s);
			}
		}
		return g;
	}

	/** Fabitas que devuelve en promedio cada tirada: solo cuentan las monedas, los demás objetos no. */
	public double fabitasPorTirada() {
		double suma = 0;
		for (Simbolo s : simbolos) {
			long v = s.valorMoneda();
			if (v > 0L) {
				suma += v * (probabilidadDos(s) * (s.dosMin + s.dosMax) / 2.0 + probabilidadTres(s) * (s.tresMin + s.tresMax) / 2.0);
			}
		}
		return suma;
	}
}
