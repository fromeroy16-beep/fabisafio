package fabisafio.aldeano;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Los tratos del Aldeano Fabisafío, en fabitas. Hay varias listas (al activarlo sale una al azar, distinta de la anterior); cada trato es una
 * compra (el jugador paga fabitas y recibe objetos) o una venta (entrega objetos y recibe fabitas). Vive en el servidor
 * (config/fabisafio_aldeano.json) y los operadores lo editan desde el panel.
 */
public final class ConfigAldeano {
	public static final int VERSION = 1;
	public static final int MAX_LISTAS = 16;
	public static final int MAX_TRATOS = 16;
	public static final int NIVEL_MAX = 7;
	/** Experiencia que hace falta para cada nivel (el aldeano sube comerciando; con el nivel se abren tratos). */
	public static final int[] UMBRAL = {0, 10, 70, 150, 250, 370, 510};
	public static final int MAX_PRECIO = 1_000_000;
	public static final int MAX_CANTIDAD = 64;
	public static final int MAX_USOS = 99;
	public static final String COMPRA = "compra";
	public static final String VENTA = "venta";
	private static final Gson GSON = new Gson();

	public static class Trato {
		/** "compra": el jugador paga fabitas y recibe el objeto. "venta": entrega el objeto y recibe fabitas. */
		public String tipo = COMPRA;
		public String item = "minecraft:iron_ingot";
		/** Cuántos objetos entran en cada operación. */
		public int cantidad = 1;
		/** Cuántas fabitas valen esos objetos. */
		public int precio = 1;
		/** Cuántas veces se puede hacer entre reposiciones (para todos los jugadores juntos). */
		public int usos = 4;
		/** Nivel del aldeano que abre este trato. */
		public int nivel = 1;

		public Trato() {
		}

		public Trato(String tipo, String item, int cantidad, int precio, int usos, int nivel) {
			this.tipo = tipo;
			this.item = item;
			this.cantidad = cantidad;
			this.precio = precio;
			this.usos = usos;
			this.nivel = nivel;
		}

		public boolean esCompra() {
			return !VENTA.equals(tipo);
		}

		/** Identifica el trato para llevar la cuenta de sus usos. */
		public String clave() {
			return tipo + "|" + item + "|" + cantidad + "|" + precio;
		}

		/** Experiencia que da hacerlo. */
		public int xp() {
			return xpDeNivel(nivel);
		}
	}

	public static class Lista {
		public int id;
		public List<Trato> tratos = new ArrayList<>();

		public Lista() {
		}

		public Lista(int id, List<Trato> tratos) {
			this.id = id;
			this.tratos = tratos;
		}
	}

	public int version = VERSION;
	/** Cada cuántos ticks se reponen los usos (24000 = un día de juego). */
	public int reposicion = 24000;
	/** Lo que cobra el aldeano por recargar de golpe todos sus usos (fabitas). */
	public int precioRecarga = 10;
	/** Lo que cobra por volver a ser bloque (fabitas). */
	public int precioBloque = 100;
	public List<Lista> listas = new ArrayList<>();

	public static int xpDeNivel(int nivel) {
		return nivel <= 1 ? 2 : (nivel == 2 ? 10 : (nivel == 3 ? 20 : 30));
	}

	public static int nivelDe(int xp) {
		int n = 1;
		while (n < NIVEL_MAX && xp >= UMBRAL[n]) {
			n++;
		}
		return n;
	}

	/** Cuánto falta para el nivel siguiente, de 0 a 1. */
	public static float progreso(int xp) {
		int n = nivelDe(xp);
		return n >= NIVEL_MAX ? 1.0F : (float) (xp - UMBRAL[n - 1]) / (UMBRAL[n] - UMBRAL[n - 1]);
	}

	public Lista lista(int id) {
		for (Lista l : listas) {
			if (l.id == id) {
				return l;
			}
		}
		return null;
	}

	/** Elige una lista con tratos, distinta de la anterior si hay otra. */
	public int sortear(int anterior, IntUnaryOperator azar) {
		List<Lista> llenas = listas.stream().filter(l -> !l.tratos.isEmpty()).toList();
		List<Lista> otras = llenas.stream().filter(l -> l.id != anterior).toList();
		List<Lista> bombo = otras.isEmpty() ? llenas : otras;
		return bombo.isEmpty() ? listas.get(0).id : bombo.get(azar.applyAsInt(bombo.size())).id;
	}

	public Lista nuevaLista() {
		if (listas.size() >= MAX_LISTAS) {
			return null;
		}
		int id = listas.stream().mapToInt(l -> l.id).max().orElse(0) + 1;
		Lista l = new Lista(id, new ArrayList<>());
		listas.add(l);
		return l;
	}

	private static String completo(String id) {
		return id.indexOf(':') >= 0 ? id : "minecraft:" + id;
	}

	/** El objeto, si existe. */
	public static Item item(String id) {
		Identifier i = Identifier.tryParse(id == null ? "" : id);
		if (i == null || !Registries.ITEM.containsId(i)) {
			return null;
		}
		Item it = Registries.ITEM.get(i);
		return it == net.minecraft.item.Items.AIR ? null : it;
	}

	private static Trato compra(String item, int cantidad, int precio, int usos, int nivel) {
		return new Trato(COMPRA, completo(item), cantidad, precio, usos, nivel);
	}

	private static Trato venta(String item, int cantidad, int precio, int usos, int nivel) {
		return new Trato(VENTA, completo(item), cantidad, precio, usos, nivel);
	}

	/**
	 * Tratos de partida: lo que se vende da muy poco y lo que se compra cuesta mucho, para que las fabitas sean difíciles de juntar
	 * y no se puedan sacar vendiendo en grande. Se ajustan desde el panel.
	 */
	public static ConfigAldeano porDefecto() {
		ConfigAldeano c = new ConfigAldeano();
		c.listas.add(new Lista(1, new ArrayList<>(List.of(
			venta("iron_ingot", 16, 1, 4, 1),
			venta("gold_ingot", 8, 1, 4, 1),
			venta("emerald", 2, 1, 4, 2),
			venta("diamond", 1, 3, 2, 3),
			compra("experience_bottle", 1, 14, 8, 2),
			compra("golden_apple", 1, 40, 2, 3),
			compra("ender_pearl", 1, 28, 4, 4),
			compra("totem_of_undying", 1, 900, 1, 7)))));
		c.listas.add(new Lista(2, new ArrayList<>(List.of(
			venta("coal", 32, 1, 4, 1),
			venta("redstone", 24, 1, 4, 1),
			venta("lapis_lazuli", 16, 1, 4, 2),
			venta("blaze_rod", 4, 2, 2, 3),
			compra("cooked_beef", 8, 6, 8, 1),
			compra("arrow", 16, 8, 4, 2),
			compra("shield", 1, 60, 2, 4),
			compra("elytra", 1, 1500, 1, 7)))));
		c.listas.add(new Lista(3, new ArrayList<>(List.of(
			venta("wheat", 32, 1, 4, 1),
			venta("carrot", 24, 1, 4, 1),
			venta("raw_copper", 24, 1, 4, 2),
			venta("quartz", 8, 2, 2, 3),
			compra("bread", 6, 4, 8, 1),
			compra("saddle", 1, 120, 1, 4),
			compra("name_tag", 1, 80, 2, 5),
			compra("netherite_scrap", 1, 700, 1, 7)))));
		return sanear(c);
	}

	/** Tira lo que no sirve (objetos que no existen, topes) para que cada lista siempre se pueda usar. */
	public static ConfigAldeano sanear(ConfigAldeano c) {
		if (c.listas == null) {
			c.listas = new ArrayList<>();
		}
		List<Lista> nuevas = new ArrayList<>();
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		for (Lista l : c.listas) {
			if (l == null || nuevas.size() >= MAX_LISTAS) {
				continue;
			}
			int id = l.id;
			while (id <= 0 || !ids.add(id)) {
				id = ids.stream().mapToInt(x -> x).max().orElse(0) + 1;
			}
			l.id = id;
			List<Trato> ts = new ArrayList<>();
			if (l.tratos != null) {
				for (Trato t : l.tratos) {
					if (t == null || ts.size() >= MAX_TRATOS || item(completo(t.item == null ? "" : t.item)) == null) {
						continue;
					}
					t.item = completo(t.item);
					t.tipo = VENTA.equals(t.tipo) ? VENTA : COMPRA;
					t.cantidad = Math.max(1, Math.min(MAX_CANTIDAD, t.cantidad));
					t.precio = Math.max(1, Math.min(MAX_PRECIO, t.precio));
					t.usos = Math.max(1, Math.min(MAX_USOS, t.usos));
					t.nivel = Math.max(1, Math.min(NIVEL_MAX, t.nivel));
					ts.add(t);
				}
			}
			l.tratos = ts;
			nuevas.add(l);
		}
		c.listas = nuevas;
		if (c.listas.isEmpty()) {
			c.listas = new ArrayList<>(porDefecto().listas);
		}
		c.reposicion = Math.max(1200, Math.min(24000 * 30, c.reposicion));
		c.precioRecarga = Math.max(0, Math.min(MAX_PRECIO, c.precioRecarga));
		c.precioBloque = Math.max(0, Math.min(MAX_PRECIO, c.precioBloque));
		c.version = VERSION;
		return c;
	}

	public String aJson() {
		return GSON.toJson(this);
	}

	/** Para el editor del panel: lee tal cual, sin tirar nada (quizá el servidor tiene objetos de mods que el panel no tiene). */
	public static ConfigAldeano leerBorrador(String json) {
		try {
			ConfigAldeano c = GSON.fromJson(json, ConfigAldeano.class);
			if (c == null) {
				return null;
			}
			if (c.listas == null) {
				c.listas = new ArrayList<>();
			}
			for (Lista l : c.listas) {
				if (l.tratos == null) {
					l.tratos = new ArrayList<>();
				}
			}
			return c;
		} catch (Exception e) {
			return null;
		}
	}

	/** null si el texto no es una configuración válida. */
	public static ConfigAldeano desdeJson(String json) {
		try {
			ConfigAldeano c = GSON.fromJson(json, ConfigAldeano.class);
			return c == null ? null : sanear(c);
		} catch (Exception e) {
			return null;
		}
	}
}
