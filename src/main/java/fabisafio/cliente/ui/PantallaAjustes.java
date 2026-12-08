package fabisafio.cliente.ui;

import fabisafio.Color;
import fabisafio.cambios.Catalogo;
import fabisafio.cliente.ClienteDatos;
import fabisafio.mobs.MobsNuevos;
import fabisafio.red.LanzarC2S;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Encender y apagar a mano los cambios y los mobs nuevos (por si algo falla), sin pasar por la ruleta. */
public class PantallaAjustes extends Screen {
	private static final int W = 640, H = 360;
	private static final int FILA = 20;
	private final List<Object[]> zonas = new ArrayList<>();
	private int ox, oy, scroll, alto;

	public PantallaAjustes() {
		super(Text.literal("Cambios y mobs"));
	}

	@Override
	protected void init() {
		if (ClientPlayNetworking.canSend(fabisafio.red.PanelC2S.ID)) {
			ClientPlayNetworking.send(new fabisafio.red.PanelC2S());
		}
		Ui.ajustarEscala(this, W, H);
		ox = (width - W) / 2;
		oy = (height - H) / 2;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		Ui.restaurarEscala();
	}

	@Override
	public void renderBackground(DrawContext c, int mx, int my, float d) {
	}

	private void zona(int x, int y, int w, int h, Runnable r) {
		zonas.add(new Object[] {x, y, w, h, r});
	}

	/** -3 cambio, -4 mob; id "*" = todos. */
	private static void enviar(int que, String id, boolean encender) {
		ClientPlayNetworking.send(new LanzarC2S(que, id, "", "", encender, 0, "", "", ""));
		List<String> l = new ArrayList<>(que == -3 ? ClienteDatos.activos : ClienteDatos.mobs);
		if ("*".equals(id)) {
			l.clear();
		} else if (encender) {
			if (!l.contains(id)) {
				l.add(id);
			}
		} else {
			l.remove(id);
		}
		if (que == -3) {
			ClienteDatos.activos = List.copyOf(l);
		} else {
			ClienteDatos.mobs = List.copyOf(l);
		}
	}

	private static String nombreMob(String id) {
		String propio = fabisafio.mobs.TextosAviso.nombre(id);
		if (propio != null) {
			return propio;
		}
		Identifier i = Identifier.tryParse(id);
		return i != null && Registries.ENTITY_TYPE.containsId(i) ? Registries.ENTITY_TYPE.get(i).getName().getString() : id;
	}

	@Override
	public void render(DrawContext c, int mx, int my, float d) {
		zonas.clear();
		c.fill(0, 0, width, height, 0xE00C0B0D);
		int x0 = ox, y0 = oy;
		c.fill(x0, y0, x0 + W, y0 + 34, 0xFF131113);
		c.fill(x0, y0 + 34, x0 + W, y0 + 35, Ui.LINEA);
		boolean hovV = Ui.sobre(mx, my, x0 + 10, y0 + 8, 56, 19);
		Ui.rrb(c, x0 + 10, y0 + 8, 56, 19, 9, hovV ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
		Ui.txc(c, "Volver", x0 + 38, y0 + 18, Ui.TXT, Ui.SEMI);
		zona(x0 + 10, y0 + 8, 56, 19, () -> client.setScreen(new Selector()));
		Ui.tx(c, "CAMBIOS Y MOBS", x0 + 78, y0 + 18, Ui.ORO, Ui.CABECERA);

		int top = y0 + 44, bottom = y0 + H - 8;
		int cw = (W - 36) / 2;
		int naranja = Color.NARANJA.rgb, amarillo = Color.AMARILLO.rgb;
		// cabeceras de columna (fijas)
		Ui.etiqueta(c, "CAMBIOS", x0 + 14, top + 6);
		Ui.chip(c, mx, my, x0 + 12 + cw - 92, top, 92, 15, "Apagar todos", false, naranja);
		zona(x0 + 12 + cw - 92, top, 92, 15, () -> enviar(-3, "*", false));
		int x2 = x0 + 24 + cw;
		Ui.etiqueta(c, "MOBS NUEVOS", x2 + 2, top + 6);
		Ui.chip(c, mx, my, x2 + cw - 92, top, 92, 15, "Apagar todos", false, amarillo);
		zona(x2 + cw - 92, top, 92, 15, () -> enviar(-4, "*", false));
		top += 22;

		alto = 0;
		int listaTop = top;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, altoTotal(cw) - (bottom - listaTop))));
		c.enableScissor(x0, listaTop, x0 + W, bottom);
		// cambios por pestaña
		int y = listaTop - scroll;
		for (int p = 0; p < Catalogo.PESTANAS.length; p++) {
			Ui.tx(c, Catalogo.PESTANAS[p].toUpperCase(), x0 + 14, y + 6, Ui.TENUE, Ui.CHICA);
			y += 14;
			for (Catalogo.Cambio cam : Catalogo.LISTA) {
				if (cam.pestana() != p) {
					continue;
				}
				fila(c, mx, my, x0 + 12, y, cw, cam.nombre(), ClienteDatos.activos.contains(cam.id()), naranja, listaTop, bottom, -3, cam.id());
				y += FILA;
			}
			y += 6;
		}
		// mobs nuevos por mod
		y = listaTop - scroll;
		for (MobsNuevos.Grupo g : ClienteDatos.gruposMobs()) {
			Ui.tx(c, g.nombre().toUpperCase(), x2 + 2, y + 6, Ui.TENUE, Ui.CHICA);
			y += 14;
			for (String id : g.ids()) {
				fila(c, mx, my, x2, y, cw, nombreMob(id), ClienteDatos.mobs.contains(id), amarillo, listaTop, bottom, -4, id);
				y += FILA;
			}
			y += 6;
		}
		c.disableScissor();
		int total = altoTotal(cw), vista = bottom - listaTop;
		if (total > vista) {
			int barH = Math.max(20, vista * vista / total);
			int barY = listaTop + (vista - barH) * scroll / Math.max(1, total - vista);
			Ui.rr(c, x0 + W - 6, barY, 3, barH, 1, 0xFF4A464C);
		}
		super.render(c, mx, my, d);
	}

	private int altoTotal(int cw) {
		int a = 0;
		for (int p = 0; p < Catalogo.PESTANAS.length; p++) {
			a += 20 + Catalogo.cuantos(p) * FILA;
		}
		int b = 0;
		for (MobsNuevos.Grupo g : ClienteDatos.gruposMobs()) {
			b += 20 + g.ids().size() * FILA;
		}
		return Math.max(a, b);
	}

	private void fila(DrawContext c, int mx, int my, int x, int y, int w, String nombre, boolean on, int color, int top, int bottom, int que,
		String id) {
		if (y + FILA < top || y > bottom) {
			return;
		}
		boolean hov = Ui.sobre(mx, my, x, y, w, FILA - 3) && my >= top && my < bottom;
		Ui.rrb(c, x, y, w, FILA - 3, 5, on ? Ui.mezcla(0xFF1A181B, color, 0.18F) : hov ? 0xFF2A272C : Ui.CARTA2, on ? Ui.argb(color) : Ui.LINEA);
		Ui.tx(c, nombre, x + 8, y + (FILA - 3) / 2, on ? Ui.BLANCO : Ui.TXT, Ui.MEDIO);
		Ui.interruptor(c, x + w - 30, y + 2, on, color);
		if (y >= top && y + FILA - 3 <= bottom) {
			zona(x, y, w, FILA - 3, () -> enviar(que, id, !on));
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int b) {
		if (b == 0) {
			for (int i = zonas.size() - 1; i >= 0; i--) {
				Object[] z = zonas.get(i);
				if (Ui.sobre(mx, my, (int) z[0], (int) z[1], (int) z[2], (int) z[3])) {
					((Runnable) z[4]).run();
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, b);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		scroll -= (int) (v * 24.0);
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (key == GLFW.GLFW_KEY_ESCAPE && client != null) {
			client.setScreen(new Selector());
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}
}
