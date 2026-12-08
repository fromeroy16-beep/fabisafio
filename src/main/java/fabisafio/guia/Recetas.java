package fabisafio.guia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.Fabisafio;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Los crafteos de Fabisafío. No son recetas del datapack (JEI, EMI y REI las verían): viven en esta tabla, que solo existe en el
 * servidor, y se comprueban desde una única receta comodín ({@link RecetaGuia}). Cada crafteo pertenece a una familia y solo
 * funciona cuando la ruleta amarilla (o el panel) desbloquea esa familia.
 */
public final class Recetas {
	/** Un grupo de crafteos que se desbloquean juntos. */
	public record Familia(String id, String nombre, List<String> recetas) {
	}

	/** conForma: la rejilla recortada tal cual; si no, solo cuenta qué objetos y cuántos. */
	public record Receta(String id, String familia, boolean conForma, int ancho, int alto, Item[] rejilla, Item resultado, int cantidad,
		String[] mesa) {
	}

	private static final Map<String, Familia> FAMILIAS = new LinkedHashMap<>();
	private static final Map<String, Receta> RECETAS = new LinkedHashMap<>();

	private Recetas() {
	}

	public static synchronized void cargar() {
		if (!RECETAS.isEmpty()) {
			return;
		}
		try (Reader r = new InputStreamReader(Recetas.class.getResourceAsStream("/data/fabisafio/guia/recetas.json"), StandardCharsets.UTF_8)) {
			JsonObject raiz = JsonParser.parseReader(r).getAsJsonObject();
			JsonObject rs = raiz.getAsJsonObject("recetas");
			for (JsonElement fe : raiz.getAsJsonArray("familias")) {
				JsonObject f = fe.getAsJsonObject();
				List<String> ids = new ArrayList<>();
				for (JsonElement n : f.getAsJsonArray("recetas")) {
					ids.add(n.getAsString());
				}
				String fid = f.get("id").getAsString();
				FAMILIAS.put(fid, new Familia(fid, f.get("nombre").getAsString(), List.copyOf(ids)));
				for (String id : ids) {
					Receta rec = leer(id, fid, rs.getAsJsonObject(id));
					if (rec != null) {
						RECETAS.put(id, rec);
					}
				}
			}
		} catch (Exception e) {
			Fabisafio.LOG.error("No se pudo leer la tabla de crafteos", e);
		}
	}

	private static Item item(String id) {
		Identifier i = Identifier.tryParse(id);
		return i != null && Registries.ITEM.containsId(i) ? Registries.ITEM.get(i) : null;
	}

	private static Receta leer(String id, String familia, JsonObject o) {
		Item res = item(o.get("res").getAsString());
		if (res == null) {
			Fabisafio.LOG.warn("Crafteo {}: el resultado no existe", id);
			return null;
		}
		int n = o.has("n") ? o.get("n").getAsInt() : 1;
		String[] mesa = new String[9];
		Arrays.fill(mesa, "");
		if (o.get("tipo").getAsString().equals("forma")) {
			JsonArray filas = o.getAsJsonArray("filas");
			JsonObject clave = o.getAsJsonObject("clave");
			int h = filas.size(), w = 0;
			for (JsonElement f : filas) {
				w = Math.max(w, f.getAsString().length());
			}
			Item[] g = new Item[w * h];
			for (int y = 0; y < h; y++) {
				String f = filas.get(y).getAsString();
				for (int x = 0; x < f.length(); x++) {
					char c = f.charAt(x);
					if (c == ' ') {
						continue;
					}
					String ing = clave.get(String.valueOf(c)).getAsString();
					g[y * w + x] = item(ing);
					if (x < 3 && y < 3) {
						mesa[y * 3 + x] = ing;
					}
				}
			}
			return new Receta(id, familia, true, w, h, g, res, n, mesa);
		}
		JsonArray ing = o.getAsJsonArray("ing");
		Item[] g = new Item[ing.size()];
		for (int i = 0; i < g.length; i++) {
			g[i] = item(ing.get(i).getAsString());
			if (i < 9) {
				mesa[i] = ing.get(i).getAsString();
			}
		}
		return new Receta(id, familia, false, g.length, 1, g, res, n, mesa);
	}

	public static List<Familia> familias() {
		cargar();
		return List.copyOf(FAMILIAS.values());
	}

	public static Familia familia(String id) {
		cargar();
		return FAMILIAS.get(id);
	}

	public static Receta receta(String id) {
		cargar();
		return RECETAS.get(id);
	}

	/** Lo que sale de esta rejilla según los crafteos desbloqueados; vacío si no coincide con ninguno. */
	public static ItemStack resultado(CraftingRecipeInput in) {
		Set<String> abiertas = Guia.desbloqueadas();
		if (abiertas.isEmpty()) {
			return ItemStack.EMPTY;
		}
		cargar();
		int w = in.getWidth(), h = in.getHeight();
		Item[] g = new Item[w * h];
		for (int i = 0; i < g.length; i++) {
			ItemStack s = in.getStackInSlot(i);
			g[i] = s.isEmpty() ? null : s.getItem();
		}
		Forma hay = recortar(g, w, h);
		if (hay == null) {
			return ItemStack.EMPTY;
		}
		for (String f : abiertas) {
			Familia fam = FAMILIAS.get(f);
			if (fam == null) {
				continue;
			}
			for (String rid : fam.recetas()) {
				Receta r = RECETAS.get(rid);
				if (r != null && coincide(r, hay)) {
					return new ItemStack(r.resultado(), r.cantidad());
				}
			}
		}
		return ItemStack.EMPTY;
	}

	private record Forma(int ancho, int alto, Item[] items) {
	}

	/** Recorta los bordes vacíos. Devuelve null si no hay nada. */
	private static Forma recortar(Item[] g, int ancho, int alto) {
		int x0 = ancho, y0 = alto, x1 = -1, y1 = -1;
		for (int y = 0; y < alto; y++) {
			for (int x = 0; x < ancho; x++) {
				if (g[y * ancho + x] != null) {
					x0 = Math.min(x0, x);
					y0 = Math.min(y0, y);
					x1 = Math.max(x1, x);
					y1 = Math.max(y1, y);
				}
			}
		}
		if (x1 < 0) {
			return null;
		}
		int w = x1 - x0 + 1, h = y1 - y0 + 1;
		Item[] o = new Item[w * h];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				o[y * w + x] = g[(y + y0) * ancho + x + x0];
			}
		}
		return new Forma(w, h, o);
	}

	private static boolean coincide(Receta r, Forma f) {
		int w = f.ancho(), h = f.alto();
		Item[] hay = f.items();
		if (r.conForma()) {
			// el patrón de la receta también se recorta (no tiene bordes vacíos, pero por si acaso)
			if (r.ancho() != w || r.alto() != h) {
				return false;
			}
			boolean recto = true, espejo = true;
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					Item pide = r.rejilla()[y * w + x];
					if (pide != hay[y * w + x]) {
						recto = false;
					}
					if (pide != hay[y * w + (w - 1 - x)]) {
						espejo = false;
					}
				}
			}
			return recto || espejo;
		}
		Map<Item, Integer> pide = new HashMap<>();
		for (Item i : r.rejilla()) {
			pide.merge(i == null ? Items.AIR : i, 1, Integer::sum);
		}
		Map<Item, Integer> puesto = new HashMap<>();
		for (Item i : hay) {
			if (i != null) {
				puesto.merge(i, 1, Integer::sum);
			}
		}
		return pide.equals(puesto);
	}
}
