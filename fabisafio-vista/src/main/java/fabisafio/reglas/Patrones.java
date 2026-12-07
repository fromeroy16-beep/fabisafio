package fabisafio.reglas;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

/**
 * Cómo se reconoce un objeto en las listas de reglas: un id ("minecraft:bedrock"), un nombre sin espacio ("bedrock" sirve para
 * cualquier espacio de nombres), un comodín con * ("*_spawn_egg", "minecraft:*_ore") o una etiqueta ("#minecraft:planks").
 * Lo usan el servidor y la vista, por eso es igual en los dos.
 */
public final class Patrones {
	private Patrones() {
	}

	/**
	 * Si el objeto está prohibido: en el modo normal lo están los de la lista (menos las excepciones); en el modo "solo estos"
	 * lo están todos menos los de la lista (más las excepciones).
	 */
	public static boolean prohibido(ItemStack pila, boolean soloEsos, List<String> objetos, List<String> excepciones) {
		if (pila.isEmpty()) {
			return false;
		}
		boolean afectado = coincide(pila, objetos) && !coincide(pila, excepciones);
		return soloEsos != afectado;
	}

	public static boolean coincide(ItemStack pila, List<String> patrones) {
		if (pila.isEmpty() || patrones.isEmpty()) {
			return false;
		}
		Identifier id = Registries.ITEM.getId(pila.getItem());
		for (String p : patrones) {
			if (coincide(pila, id, p)) {
				return true;
			}
		}
		return false;
	}

	private static boolean coincide(ItemStack pila, Identifier id, String patron) {
		String p = patron.trim().toLowerCase();
		if (p.isEmpty()) {
			return false;
		}
		if (p.charAt(0) == '#') {
			Identifier etiqueta = Identifier.tryParse(p.substring(1));
			return etiqueta != null && pila.isIn(TagKey.of(RegistryKeys.ITEM, etiqueta));
		}
		return comodin(p, p.indexOf(':') >= 0 ? id.toString() : id.getPath());
	}

	/** Compara con * como "cualquier cosa" (varias veces si hace falta). */
	static boolean comodin(String patron, String texto) {
		int p = 0;
		int t = 0;
		int estrella = -1;
		int marca = 0;
		while (t < texto.length()) {
			if (p < patron.length() && patron.charAt(p) == '*') {
				estrella = p++;
				marca = t;
			} else if (p < patron.length() && patron.charAt(p) == texto.charAt(t)) {
				p++;
				t++;
			} else if (estrella >= 0) {
				p = estrella + 1;
				t = ++marca;
			} else {
				return false;
			}
		}
		while (p < patron.length() && patron.charAt(p) == '*') {
			p++;
		}
		return p == patron.length();
	}
}
