package fabisafio.cliente.guia;

import fabisafio.red.GuiaDatosS2C;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** La guía en el cliente: la tecla y lo último que mandó el servidor (solo lo que ya se desbloqueó). */
public final class GuiaCliente {
	public static final KeyBinding ABRIR = new KeyBinding("key.fabisafio.guia", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.fabisafio");

	/** Un crafteo desbloqueado: mesa = los nueve huecos de la rejilla ("" = vacío). */
	public record Receta(String familia, String nombreFamilia, String resultado, int cantidad, String[] mesa) {
	}

	/** Un mob revelado. nombre vacío = el que traiga el juego. */
	public record Mob(String id, String nombre, String descripcion) {
	}

	public enum Tipo { VACIO, INCOGNITA, RULETA, ITEM, MOB }

	public record Celda(Tipo tipo, String id) {
		static final Celda VACIA = new Celda(Tipo.VACIO, "");
		static final Celda INCOGNITA = new Celda(Tipo.INCOGNITA, "");
		static final Celda RULETA = new Celda(Tipo.RULETA, "");
	}

	private static volatile List<Receta> recetas = List.of();
	private static volatile List<List<Mob>> filas = List.of();
	private static volatile List<String> familias = List.of();
	/** Objetos que esconde cada familia aún cerrada. */
	private static volatile List<Integer> pendientes = List.of();
	/** Mobs nuevos que faltan por revelar (lo cuenta el servidor: la lista de mobs no viene en el jar de los jugadores). */
	private static volatile int mobsPend = 0;

	private GuiaCliente() {
	}

	public static void registrar() {
		KeyBindingHelper.registerKeyBinding(ABRIR);
		ClientPlayNetworking.registerGlobalReceiver(GuiaDatosS2C.ID, (m, ctx) -> recibir(m.lineas()));
	}

	/** Se llama cada tick del cliente: abre la guía con la tecla. */
	public static void alTick(MinecraftClient c) {
		while (ABRIR.wasPressed()) {
			if (c.currentScreen == null && c.player != null) {
				c.setScreen(new PantallaGuia(null));
			}
		}
	}

	private static void recibir(List<String> lineas) {
		List<Receta> rs = new ArrayList<>();
		Map<String, Boolean> fams = new LinkedHashMap<>();
		java.util.TreeMap<Integer, List<Mob>> filasMob = new java.util.TreeMap<>();
		List<Integer> pend = new ArrayList<>();
		int mp = 0;
		for (String l : lineas) {
			String[] x = l.split("\u001f", -1);
			if (x.length == 14 && x[0].equals("R")) {
				String[] mesa = new String[9];
				System.arraycopy(x, 5, mesa, 0, 9);
				int n = 1;
				try {
					n = Integer.parseInt(x[4]);
				} catch (NumberFormatException e) {
					// se queda en 1
				}
				rs.add(new Receta(x[1], x[2], x[3], n, mesa));
				fams.put(x[1], true);
			} else if (x.length == 2 && x[0].equals("P")) {
				try {
					pend.add(Integer.parseInt(x[1]));
				} catch (NumberFormatException e) {
					// línea rara
				}
			} else if (x.length == 2 && x[0].equals("MP")) {
				try {
					mp = Math.max(0, Integer.parseInt(x[1]));
				} catch (NumberFormatException e) {
					// línea rara
				}
			} else if (x.length == 5 && x[0].equals("M")) {
				try {
					filasMob.computeIfAbsent(Integer.parseInt(x[4]), k -> new ArrayList<>()).add(new Mob(x[1], x[2], x[3]));
				} catch (NumberFormatException e) {
					// línea rara
				}
			}
		}
		int max = filasMob.isEmpty() ? -1 : filasMob.lastKey();
		List<List<Mob>> fs = new ArrayList<>();
		for (int i = 0; i <= max; i++) {
			fs.add(filasMob.getOrDefault(i, List.of()));
		}
		recetas = List.copyOf(rs);
		familias = List.copyOf(fams.keySet());
		filas = List.copyOf(fs);
		pendientes = List.copyOf(pend);
		mobsPend = mp;
	}

	public static Receta receta(String resultado) {
		for (Receta r : recetas) {
			if (r.resultado().equals(resultado)) {
				return r;
			}
		}
		return null;
	}

	public static final int MOB_COLS = 9, OBJ_COLS = 14;

	/**
	 * Cuántos mobs nuevos faltan por revelar. Lo manda el servidor (línea "MP"): la lista de mobs (MobsNuevos) solo existe en el
	 * servidor y en el panel, y leerla aquí hacía crashear la guía a los jugadores (NoClassDefFoundError).
	 */
	private static int mobsPendientes() {
		return mobsPend;
	}

	/** Pestaña de mobs: cada anuncio es una fila con la ruleta y sus mobs; después, solo las incógnitas que de verdad esconden un mob. */
	public static List<Celda> paginaMobs() {
		List<List<Mob>> fs = filas;
		int pend = mobsPendientes();
		List<Celda> l = new ArrayList<>();
		for (List<Mob> fila : fs) {
			fila(l, fila.size(), fila);
		}
		while (pend > 0) {
			int n = Math.min(5, pend);
			fila(l, n, List.of());
			pend -= n;
		}
		return l;
	}

	private static void fila(List<Celda> l, int n, List<Mob> mobs) {
		for (int c = 0; c < MOB_COLS; c++) {
			if (c == 0) {
				l.add(Celda.RULETA);
			} else if (c <= 5 && c - 1 < n) {
				l.add(c - 1 < mobs.size() ? new Celda(Tipo.MOB, mobs.get(c - 1).id()) : Celda.INCOGNITA);
			} else {
				l.add(Celda.VACIA);
			}
		}
	}

	/** Pestaña de objetos: cada familia ocupa un bloque de seis casillas (dos por fila, con hueco en medio); las cerradas, solo tantas incógnitas como objetos esconden. */
	public static List<Celda> paginaObjetos() {
		List<String> fams = familias;
		List<Integer> pend = pendientes;
		int bloques = fams.size() + pend.size();
		int n = (bloques + 1) / 2;
		Celda[] g = new Celda[n * OBJ_COLS];
		java.util.Arrays.fill(g, Celda.VACIA);
		for (int b = 0; b < bloques; b++) {
			int fila = b / 2, col = b % 2 == 0 ? 0 : 8, k = 0;
			if (b < fams.size()) {
				List<String> vistos = new ArrayList<>();
				for (Receta r : recetas) {
					if (r.familia().equals(fams.get(b)) && !vistos.contains(r.resultado()) && k < 6) {
						vistos.add(r.resultado());
						g[fila * OBJ_COLS + col + k++] = new Celda(Tipo.ITEM, r.resultado());
					}
				}
			} else {
				for (; k < pend.get(b - fams.size()); k++) {
					g[fila * OBJ_COLS + col + k] = Celda.INCOGNITA;
				}
			}
		}
		return List.of(g);
	}

	public static Mob mob(String id) {
		for (List<Mob> f : filas) {
			for (Mob m : f) {
				if (m.id().equals(id)) {
					return m;
				}
			}
		}
		return null;
	}
}
