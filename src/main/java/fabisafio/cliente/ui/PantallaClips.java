package fabisafio.cliente.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fabisafio.red.ClipsPedirC2S;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Los clips de la caja negra (solo el dueño): la lista a la izquierda y la línea de tiempo del elegido a la derecha. */
public class PantallaClips extends PantallaEditor {
	private static final int FILAS = 12;

	private record Fila(String id, String t, String k) {
	}

	private record Renglon(String texto, int color) {
	}

	private List<Fila> clips = new ArrayList<>();
	private String sel = "";
	private List<String> lineas = new ArrayList<>();
	private List<Renglon> renglones = new ArrayList<>();
	private int anchoRenglones = -1;
	private int pagina;
	private boolean confirmar;

	private PantallaClips(Screen padre) {
		super("Clips", padre, 680, 420);
	}

	public static void pedir(String accion, String id) {
		if (ClientPlayNetworking.canSend(ClipsPedirC2S.ID)) {
			ClientPlayNetworking.send(new ClipsPedirC2S(accion, id));
		}
	}

	/** Llega la lista (y la línea de tiempo del clip elegido, si hay). */
	public static void recibir(String json) {
		JsonObject o;
		try {
			o = JsonParser.parseString(json).getAsJsonObject();
		} catch (RuntimeException e) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		PantallaClips p;
		if (mc.currentScreen instanceof PantallaClips actual) {
			p = actual;
		} else if (!(mc.currentScreen instanceof PantallaEditor)) {
			p = new PantallaClips(mc.currentScreen);
			mc.setScreen(p);
		} else {
			return;
		}
		p.clips = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("clips")) {
			JsonObject c = e.getAsJsonObject();
			p.clips.add(new Fila(c.get("id").getAsString(), c.get("t").getAsString(), c.get("k").getAsString()));
		}
		String nueva = o.get("sel").getAsString();
		if (!nueva.equals(p.sel)) {
			p.scroll = 0;
		}
		p.sel = nueva;
		p.lineas = new ArrayList<>();
		JsonArray ls = o.getAsJsonArray("lineas");
		for (JsonElement e : ls) {
			p.lineas.add(e.getAsString());
		}
		p.anchoRenglones = -1;
		p.confirmar = false;
		int paginas = Math.max(1, (p.clips.size() + FILAS - 1) / FILAS);
		p.pagina = Math.min(p.pagina, paginas - 1);
	}

	private static int colorDe(String clase) {
		return switch (clase) {
			case "muerte", "peligro" -> ROJO;
			case "manual" -> VERDE;
			default -> Ui.ORO;
		};
	}

	/** Parte cada línea en renglones que caben en el ancho de la lista. */
	private void envolver(int ancho) {
		renglones = new ArrayList<>();
		for (int i = 0; i < lineas.size(); i++) {
			String l = lineas.get(i);
			int color = i == 0 ? Ui.GRIS : l.contains("Explosión") ? Ui.ORO : l.contains(" usó ") ? ROJO
				: l.contains("(antes)") || l.contains("se movió") ? Ui.GRIS : Ui.TXT;
			String resto = l;
			boolean primero = true;
			while (!resto.isEmpty()) {
				String pre = primero ? "" : "      ";
				int corte = resto.length();
				while (corte > 1 && Ui.ancho(pre + resto.substring(0, corte), Ui.CHICA) > ancho) {
					int esp = resto.lastIndexOf(' ', corte - 1);
					corte = esp > 0 ? esp : corte - 1;
				}
				renglones.add(new Renglon(pre + resto.substring(0, corte), color));
				resto = resto.substring(corte).stripLeading();
				primero = false;
			}
		}
		anchoRenglones = ancho;
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "CLIPS", "Caja negra");
		boton(c, mx, my, ox + ancho - 92, oy + 8, 76, 19, "Cerrar", false, this::close);
		boton(c, mx, my, ox + ancho - 176, oy + 8, 76, 19, "Actualizar", false, () -> pedir(sel.isEmpty() ? "lista" : "ver", sel));
		// lista
		int x = ox + 16;
		int paginas = Math.max(1, (clips.size() + FILAS - 1) / FILAS);
		for (int i = 0; i < FILAS; i++) {
			int k = pagina * FILAS + i;
			if (k >= clips.size()) {
				break;
			}
			Fila f = clips.get(k);
			chip(c, mx, my, x, oy + 46 + i * 27, 250, 24, f.t() + "   " + f.k(), f.id().equals(sel), colorDe(f.k()), false,
				() -> {
					confirmar = false;
					pedir("ver", f.id());
				});
		}
		if (clips.isEmpty()) {
			Ui.tx(c, "Sin clips", x + 4, oy + 58, Ui.GRIS, Ui.CHICA);
		}
		if (paginas > 1) {
			boton(c, mx, my, x, oy + alto - 34, 40, 20, "<", false, () -> pagina = Math.max(0, pagina - 1));
			boton(c, mx, my, x + 210, oy + alto - 34, 40, 20, ">", false, () -> pagina = Math.min(paginas - 1, pagina + 1));
			Ui.txc(c, (pagina + 1) + " / " + paginas, x + 125, oy + alto - 24, Ui.GRIS, Ui.CHICA);
		}
		// línea de tiempo
		int rx = ox + 282;
		int rw = ancho - 282 - 24;
		if (sel.isEmpty()) {
			return;
		}
		boton(c, mx, my, rx + rw - 90, oy + 44, 90, 22, confirmar ? "¿Borrar?" : "Borrar", false, () -> {
			if (confirmar) {
				pedir("borrar", sel);
			} else {
				confirmar = true;
			}
		});
		if (anchoRenglones != rw - 12) {
			envolver(rw - 12);
		}
		abrirLista(c, rx, oy + 74, rw, alto - 74 - 16, renglones.size() * 12 + 8);
		for (int i = 0; i < renglones.size(); i++) {
			Renglon r = renglones.get(i);
			Ui.tx(c, r.texto(), rx + 4, vy + 8 + i * 12 - (int) scroll, r.color(), Ui.CHICA);
		}
		cerrarLista(c);
	}
}
