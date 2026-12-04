package fabisafio.economia.casino;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Qué cobra el tragamonedas, qué caras tiene y qué premios da. El archivo vive solo en el servidor (ver ArchivoCasino);
 * los operadores lo editan desde el panel y los jugadores nunca reciben nada de esto.
 */
public final class ConfigTragamonedas {
	public static final String COMODIN = "*";
	public static final String TIPO_COMBINACION = "combinacion";
	public static final String TIPO_IGUALES = "iguales";
	public static final String MODO_TODAS = "todas";
	public static final String MODO_UNA = "una";
	public static final String LIBRO = "minecraft:enchanted_book";
	/** Recompensa especial: no es un objeto, se suma al saldo del jugador. */
	public static final String FABITAS = "fabitas";
	public static final int MAX_SIMBOLOS = 8;
	public static final int MAX_PREMIOS = 40;
	public static final int MAX_RECOMPENSAS = 6;
	public static final long MAX_COBRO = 10_000L;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Gson GSON_COMPACTO = new Gson();

	/** Fabitas que cuesta cada tirada. */
	public long cobro = 1L;
	public List<Simbolo> simbolos = new ArrayList<>();
	public List<Premio> premios = new ArrayList<>();

	public static class Encantamiento {
		public String id;
		public int nivelMin = 1;
		public int nivelMax = 1;

		public Encantamiento() {
		}

		public Encantamiento(String id, int min, int max) {
			this.id = id;
			this.nivelMin = min;
			this.nivelMax = max;
		}
	}

	public static class Recompensa {
		public String item;
		public int cantidad = 1;
		public int maximo = 1;
		public int peso = 1;
		public List<Encantamiento> encantamientos = new ArrayList<>();

		public Recompensa() {
		}

		public Recompensa(String item, int cantidad) {
			this.item = item;
			this.cantidad = cantidad;
			this.maximo = cantidad;
		}

		public boolean esLibro() {
			return LIBRO.equals(item);
		}

		public boolean esFabitas() {
			return FABITAS.equals(item);
		}

		/** Si el objeto es una moneda física, cuántas fabitas vale (1, 10 o 100); 0 si no es una moneda. */
		public long valorMoneda() {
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

		/** Fabitas que vale cada unidad de esta recompensa: 1 si es en fabitas, lo que vale la moneda si es una moneda, 0 si es otro objeto. */
		public long fabitasPorUnidad() {
			return esFabitas() ? 1L : valorMoneda();
		}
	}

	public static class Premio {
		public String tipo = TIPO_COMBINACION;
		public List<String> combinacion = new ArrayList<>();
		public int iguales = 2;
		public List<String> items = new ArrayList<>();
		public String modo = MODO_TODAS;
		public List<Recompensa> recompensas = new ArrayList<>();

		public Premio() {
		}

		public Premio(String a, String b, String c, Recompensa... r) {
			combinacion.add(a);
			combinacion.add(b);
			combinacion.add(c);
			recompensas.addAll(List.of(r));
		}
	}

	public static class Simbolo {
		public String item;
		public int peso = 1;

		public Simbolo() {
		}

		public Simbolo(String item, int peso) {
			this.item = item;
			this.peso = peso;
		}
	}

	private static Premio triple(String simbolo, int fabitas) {
		return new Premio(simbolo, simbolo, simbolo, new Recompensa(FABITAS, fabitas));
	}

	private static Premio dos(int fabitas, String... items) {
		Premio p = new Premio();
		p.tipo = TIPO_IGUALES;
		p.iguales = 2;
		p.items = new ArrayList<>(List.of(items));
		p.recompensas.add(new Recompensa(FABITAS, fabitas));
		return p;
	}

	public static ConfigTragamonedas porDefecto() {
		ConfigTragamonedas c = new ConfigTragamonedas();
		c.simbolos.add(new Simbolo("minecraft:iron_ingot", 30));
		c.simbolos.add(new Simbolo("minecraft:gold_ingot", 24));
		c.simbolos.add(new Simbolo("minecraft:emerald", 16));
		c.simbolos.add(new Simbolo("minecraft:diamond", 10));
		c.simbolos.add(new Simbolo("fabisafio:fabita_100", 8));
		c.premios.add(triple("fabisafio:fabita_100", 200));
		c.premios.add(triple("minecraft:diamond", 50));
		c.premios.add(triple("minecraft:emerald", 20));
		c.premios.add(triple("minecraft:gold_ingot", 8));
		c.premios.add(triple("minecraft:iron_ingot", 4));
		c.premios.add(dos(3, "minecraft:diamond", "fabisafio:fabita_100"));
		c.premios.add(dos(1, "minecraft:emerald"));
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
			if (c != null) {
				if (c.simbolos == null) {
					c.simbolos = new ArrayList<>();
				}
				if (c.premios == null) {
					c.premios = new ArrayList<>();
				}
			}
			return c;
		} catch (Exception e) {
			return null;
		}
	}

	public static boolean itemExiste(String id) {
		if (FABITAS.equals(id)) {
			return true;
		}
		Identifier rl = id == null ? null : Identifier.tryParse(id);
		return rl != null && Registries.ITEM.containsId(rl);
	}

	/** Tira lo que no sirve (objetos que no existen, topes) para que la tabla siempre se pueda jugar. */
	public static ConfigTragamonedas sanear(ConfigTragamonedas c) {
		List<Simbolo> sim = new ArrayList<>();
		if (c.simbolos != null) {
			for (Simbolo s : c.simbolos) {
				if (s != null && !FABITAS.equals(s.item) && itemExiste(s.item) && sim.size() < MAX_SIMBOLOS) {
					s.peso = Math.max(1, Math.min(1000, s.peso));
					sim.add(s);
				}
			}
		}
		if (sim.isEmpty()) {
			sim = porDefecto().simbolos;
		}
		c.simbolos = sim;
		List<Premio> prem = new ArrayList<>();
		if (c.premios != null) {
			for (Premio p : c.premios) {
				if (p == null || prem.size() >= MAX_PREMIOS) {
					continue;
				}
				p.tipo = TIPO_IGUALES.equals(p.tipo) ? TIPO_IGUALES : TIPO_COMBINACION;
				p.modo = MODO_UNA.equals(p.modo) ? MODO_UNA : MODO_TODAS;
				p.iguales = p.iguales >= 3 ? 3 : 2;
				List<String> comb = new ArrayList<>();
				for (int i = 0; i < 3; i++) {
					String x = p.combinacion != null && i < p.combinacion.size() ? p.combinacion.get(i) : COMODIN;
					comb.add(!COMODIN.equals(x) && (FABITAS.equals(x) || !itemExiste(x)) ? COMODIN : x);
				}
				p.combinacion = comb;
				List<String> validos = new ArrayList<>();
				if (p.items != null) {
					for (String it : p.items) {
						if (!FABITAS.equals(it) && itemExiste(it) && !validos.contains(it) && validos.size() < MAX_SIMBOLOS) {
							validos.add(it);
						}
					}
				}
				p.items = validos;
				List<Recompensa> rec = new ArrayList<>();
				if (p.recompensas != null) {
					for (Recompensa r : p.recompensas) {
						if (r == null || !itemExiste(r.item) || r.cantidad <= 0 || rec.size() >= MAX_RECOMPENSAS) {
							continue;
						}
						int tope = r.esFabitas() ? 1_000_000 : r.esLibro() ? 64 : 2304;
						r.cantidad = Math.min(tope, r.cantidad);
						r.maximo = Math.max(r.cantidad, Math.min(tope, r.maximo));
						r.peso = Math.max(1, Math.min(1000, r.peso));
						List<Encantamiento> enc = new ArrayList<>();
						if (r.esLibro() && r.encantamientos != null) {
							for (Encantamiento e : r.encantamientos) {
								if (e != null && e.id != null && Identifier.tryParse(e.id) != null && enc.size() < 80) {
									e.nivelMin = Math.max(1, Math.min(255, e.nivelMin));
									e.nivelMax = Math.max(e.nivelMin, Math.min(255, e.nivelMax));
									enc.add(e);
								}
							}
						}
						r.encantamientos = enc;
						rec.add(r);
					}
				}
				if (!rec.isEmpty()) {
					p.recompensas = rec;
					prem.add(p);
				}
			}
		}
		c.premios = prem;
		c.cobro = Math.max(1L, Math.min(MAX_COBRO, c.cobro));
		return c;
	}

	// ---- cuentas de probabilidad (las usan el servidor y el panel) ----

	private static boolean encaja(String patron, String simbolo) {
		return COMODIN.equals(patron) || patron.equals(simbolo);
	}

	public static boolean coincide(Premio p, String a, String b, String c) {
		if (TIPO_IGUALES.equals(p.tipo)) {
			String repetido = null;
			if (p.iguales >= 3) {
				if (a.equals(b) && b.equals(c)) {
					repetido = a;
				}
			} else if (a.equals(b) && !b.equals(c)) {
				repetido = a;
			} else if (a.equals(c) && !a.equals(b)) {
				repetido = a;
			} else if (b.equals(c) && !a.equals(b)) {
				repetido = b;
			}
			return repetido != null && (p.items.isEmpty() || p.items.contains(repetido));
		}
		return p.combinacion.size() == 3 && encaja(p.combinacion.get(0), a) && encaja(p.combinacion.get(1), b) && encaja(p.combinacion.get(2), c);
	}

	/** El premio que paga con estas tres caras (el primero de la lista que coincide), o null. */
	public Premio premioPara(String a, String b, String c) {
		for (Premio p : premios) {
			if (coincide(p, a, b, c)) {
				return p;
			}
		}
		return null;
	}

	/** Probabilidad de que cada premio sea el que paga en una tirada (el primero de la lista que coincide). */
	public double[] probabilidades() {
		double[] res = new double[premios.size()];
		double total = 0;
		for (Simbolo s : simbolos) {
			total += Math.max(0, s.peso);
		}
		if (total <= 0) {
			return res;
		}
		int n = simbolos.size();
		for (int i = 0; i < n; i++) {
			for (int j = 0; j < n; j++) {
				for (int k = 0; k < n; k++) {
					double pr = Math.max(0, simbolos.get(i).peso) / total * Math.max(0, simbolos.get(j).peso) / total * Math.max(0, simbolos.get(k).peso) / total;
					Premio ganador = premioPara(simbolos.get(i).item, simbolos.get(j).item, simbolos.get(k).item);
					if (ganador != null) {
						res[premios.indexOf(ganador)] += pr;
					}
				}
			}
		}
		return res;
	}

	/** Fabitas que devuelve en promedio cada tirada (cuenta las recompensas en fabitas y en monedas, no los demás objetos). */
	public double fabitasPorTirada() {
		double[] pr = probabilidades();
		double suma = 0;
		for (int i = 0; i < premios.size(); i++) {
			Premio p = premios.get(i);
			double valor = 0;
			if (MODO_UNA.equals(p.modo)) {
				double pesos = 0;
				for (Recompensa r : p.recompensas) {
					pesos += Math.max(1, r.peso);
				}
				for (Recompensa r : p.recompensas) {
					if (r.fabitasPorUnidad() > 0L) {
						valor += Math.max(1, r.peso) / Math.max(1.0, pesos) * (r.cantidad + r.maximo) / 2.0 * r.fabitasPorUnidad();
					}
				}
			} else {
				for (Recompensa r : p.recompensas) {
					if (r.fabitasPorUnidad() > 0L) {
						valor += (r.cantidad + r.maximo) / 2.0 * r.fabitasPorUnidad();
					}
				}
			}
			suma += pr[i] * valor;
		}
		return suma;
	}
}
