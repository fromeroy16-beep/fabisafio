package fabisafio.reglas;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;

/**
 * Lo que guarda config/fabisafio_reglas.json: quién es el dueño y los roleplayers, qué puede tener y usar cada grupo y a quiénes se les anotan los objetos.
 * Es solo datos (el servidor y el panel la comparten); la lógica que aplica las reglas está en {@link Reglas}.
 */
public final class ReglasDatos {
	public static final List<String> BASICOS = List.of("help", "list", "me", "msg", "tell", "w", "teammsg", "tm", "trigger");
	private static final Gson GSON = new Gson();

	/** El único que no tiene reglas y el único que las maneja (nombre de jugador). */
	public String dueno = "R0m3roUndPanzer";
	public List<String> roleplayers = new ArrayList<>();
	/** Si está apagado nadie pierde ningún comando. */
	public boolean comandosActivo = false;
	public boolean objetosActivo = true;
	public Grupo jugador = new Grupo();
	public Grupo roleplayer = new Grupo();
	/** De quiénes se anota lo que sueltan y lo que agarran. */
	public List<String> vigilados = new ArrayList<>();
	/** Si cada anotación le llega al dueño por el chat apenas se escribe. */
	public boolean enVivo = false;

	public ReglasDatos() {
		jugador.objetos.add("*_spawn_egg");
	}

	public static final class Grupo {
		/** Los objetos que se bloquean; con {@code soloEsos}, los únicos que se permiten. */
		public List<String> objetos = new ArrayList<>();
		/** Objetos que la lista de arriba no alcanza (se marcan uno a uno desde el panel). */
		public List<String> excepciones = new ArrayList<>();
		public boolean soloEsos;
		public List<String> comandos = new ArrayList<>(BASICOS);

		public boolean prohibido(ItemStack pila) {
			return Patrones.prohibido(pila, soloEsos, objetos, excepciones);
		}

		/** Deja un objeto prohibido o permitido tocando lo menos posible de las listas. */
		public void poner(ItemStack pila, String id, boolean prohibir) {
			if (pila.isEmpty() || prohibido(pila) == prohibir) {
				return;
			}
			if (prohibir != soloEsos) {
				// tiene que quedar dentro de la lista
				excepciones.removeIf(s -> s.equalsIgnoreCase(id));
				if (prohibido(pila) != prohibir && !objetos.contains(id)) {
					objetos.add(id);
				}
			} else {
				// tiene que quedar fuera de la lista
				objetos.removeIf(s -> s.equalsIgnoreCase(id));
				if (prohibido(pila) != prohibir && !excepciones.contains(id)) {
					excepciones.add(id);
				}
			}
		}

		/** Lo mismo con un patrón cualquiera (comodín o etiqueta), para el comando. */
		public void ponerPatron(String patron, boolean prohibir) {
			if (prohibir != soloEsos) {
				excepciones.remove(patron);
				if (!objetos.contains(patron)) {
					objetos.add(patron);
				}
			} else if (!objetos.remove(patron) && !excepciones.contains(patron)) {
				excepciones.add(patron);
			}
		}

		public void todoProhibido() {
			soloEsos = true;
			objetos.clear();
			excepciones.clear();
		}

		public void todoPermitido() {
			soloEsos = false;
			objetos.clear();
			excepciones.clear();
		}
	}

	/** Lo que el servidor le manda al panel: las reglas y los nombres de todos los comandos que existen. */
	public static final class Paquete {
		public ReglasDatos d;
		public List<String> r = new ArrayList<>();
		/** Los últimos registros de objetos (el más nuevo primero). */
		public List<String> reg = new ArrayList<>();
		/** Quiénes están conectados ahora. */
		public List<String> conectados = new ArrayList<>();
	}

	public static String aJson(ReglasDatos d, List<String> raices, List<String> registro, List<String> conectados) {
		Paquete p = new Paquete();
		p.d = d;
		p.r = raices;
		p.reg = registro;
		p.conectados = conectados;
		return GSON.toJson(p);
	}

	public static Paquete leer(String json) {
		try {
			Paquete p = GSON.fromJson(json, Paquete.class);
			return p == null || p.d == null ? null : p;
		} catch (Exception e) {
			return null;
		}
	}
}
