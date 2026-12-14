package fabisafio.cliente.ui;

import fabisafio.aldeano.ConfigAldeano;
import fabisafio.red.AldeanoGuardarC2S;
import fabisafio.red.AldeanoPedirC2S;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/**
 * Editor de los tratos del Aldeano Fabisafío (solo operadores): varias listas, cada una con compras y ventas en fabitas.
 * Al activarlo sale una lista al azar, distinta de la anterior. La configuración vive en el servidor.
 */
public class PantallaAldeanoPanel extends PantallaEditor {
	private ConfigAldeano cfg;
	private String guardado;
	private int lista;

	public PantallaAldeanoPanel(Screen padre, ConfigAldeano cfg) {
		super("Aldeano Fabisafío", padre, 680, 440);
		poner(cfg);
	}

	private void poner(ConfigAldeano nueva) {
		cfg = nueva;
		guardado = nueva.aJson();
		lista = Math.max(0, Math.min(lista, cfg.listas.size() - 1));
	}

	/** Llega la configuración del servidor (al abrir o después de guardar). */
	public static void recibir(String json) {
		ConfigAldeano c = ConfigAldeano.leerBorrador(json);
		if (c == null) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof PantallaAldeanoPanel p) {
			p.poner(c);
			p.avisar("Guardado");
		} else if (mc.currentScreen instanceof PantallaEditor) {
			// editando otra cosa (o eligiendo un objeto): no se pisa el trabajo en curso
			return;
		} else {
			mc.setScreen(new PantallaAldeanoPanel(mc.currentScreen, c));
		}
	}

	public static void pedir() {
		if (ClientPlayNetworking.canSend(AldeanoPedirC2S.ID)) {
			ClientPlayNetworking.send(new AldeanoPedirC2S());
		}
	}

	private boolean modificado() {
		return !cfg.aJson().equals(guardado);
	}

	private void guardar() {
		String json = cfg.aJson();
		if (json.length() > AldeanoGuardarC2S.MAXIMO) {
			avisar("Es demasiado grande para guardar: quita tratos");
			return;
		}
		if (ClientPlayNetworking.canSend(AldeanoGuardarC2S.ID)) {
			ClientPlayNetworking.send(new AldeanoGuardarC2S(json));
		}
	}

	private static String num(double v) {
		return String.format(Locale.forLanguageTag("es-CL"), "%.2f", v);
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "ALDEANO FABISAFÍO", "Qué compra y qué vende, en fabitas, cada lista de tratos");
		boolean cambios = modificado();
		principal(c, mx, my, ox + ancho - 192, oy + 8, 92, 19, cambios ? "Guardar" : "Guardado", 0xF2B83A, cambios, this::guardar);
		boton(c, mx, my, ox + ancho - 92, oy + 8, 76, 19, "Cerrar", false, this::close);
		// con más de 8 listas las pestañas se achican y solo llevan el número
		boolean chicas = cfg.listas.size() > 8;
		int paso = chicas ? 38 : 64, cw = chicas ? 34 : 60;
		for (int i = 0; i < cfg.listas.size(); i++) {
			int idx = i;
			String n = (chicas ? "" : "Lista ") + cfg.listas.get(i).id;
			chip(c, mx, my, ox + 16 + i * paso, oy + 44, cw, 24, n, lista == i, Ui.ORO, false, () -> {
				lista = idx;
				scroll = 0;
			});
		}
		if (cfg.listas.size() < ConfigAldeano.MAX_LISTAS) {
			chip(c, mx, my, ox + 16 + cfg.listas.size() * paso, oy + 44, chicas ? 34 : 80, 24, chicas ? "+" : "+ Lista", false, Ui.ORO, false, () -> {
				ConfigAldeano.Lista nueva = cfg.nuevaLista();
				if (nueva != null) {
					lista = cfg.listas.size() - 1;
					scroll = 0;
				}
			});
		}
		tratos(c, mx, my);
		pieAviso(c, cfg.listas.size() > 6 ? ox + ancho - 360 : ox + ancho - 300, cfg.listas.size() > 6 ? oy + 20 : oy + 57);
	}

	private void tratos(DrawContext c, int mx, int my) {
		ConfigAldeano.Lista l = cfg.listas.get(lista);
		int x0 = ox + 16;
		Ui.tx(c, "Trato", x0, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Objeto", x0 + 112, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Cantidad", x0 + 262, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Fabitas", x0 + 330, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Usos", x0 + 408, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Nivel", x0 + 466, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Por unidad", x0 + 520, oy + 86, Ui.GRIS, Ui.CHICA);
		int n = l.tratos.size();
		abrirLista(c, x0, oy + 96, ancho - 40, alto - 96 - 112, n * 38 + 40);
		for (int i = 0; i < n; i++) {
			ConfigAldeano.Trato t = l.tratos.get(i);
			int idx = i;
			int y = vy + i * 38 - (int) scroll;
			boolean compra = t.esCompra();
			Ui.rrb(c, vx, y, vw, 34, 7, Ui.CARTA, compra ? 0xFF3C6A4A : 0xFF6B5420);
			String key = lista + "_" + i;
			chip(c, mx, my, vx + 6, y + 5, 70, 24, compra ? "Compra" : "Venta", true, compra ? 0x58E07A : 0xF2B83A, true,
				() -> t.tipo = t.esCompra() ? ConfigAldeano.VENTA : ConfigAldeano.COMPRA);
			boolean hov = Ui.sobre(mx, my, vx + 86, y + 5, 24, 24) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.rrb(c, vx + 86, y + 5, 24, 24, 5, hov ? 0xFF2C282D : Ui.CARTA2, hov ? Ui.ORO : Ui.LINEA);
			c.drawItem(PantallaObjeto.pila(t.item), vx + 90, y + 9);
			zonaLista(vx + 86, y + 5, 24, 24, () -> client.setScreen(new PantallaObjeto(this, "Objeto del trato", false, false, id -> t.item = id)));
			String nombre = PantallaObjeto.nombre(t.item);
			while (nombre.length() > 3 && Ui.ancho(nombre, Ui.SEMI) > 128) {
				nombre = nombre.substring(0, nombre.length() - 2);
			}
			Ui.tx(c, nombre, vx + 118, y + 17, Ui.TXT, Ui.SEMI);
			numero(c, mx, my, vx + 246, y + 7, 52, 20, "cant" + key, t.cantidad, 1, ConfigAldeano.MAX_CANTIDAD, true, v -> t.cantidad = v);
			numero(c, mx, my, vx + 314, y + 7, 70, 20, "precio" + key, t.precio, 1, ConfigAldeano.MAX_PRECIO, true, v -> t.precio = v);
			numero(c, mx, my, vx + 392, y + 7, 46, 20, "usos" + key, t.usos, 1, ConfigAldeano.MAX_USOS, true, v -> t.usos = v);
			numero(c, mx, my, vx + 450, y + 7, 40, 20, "nivel" + key, t.nivel, 1, ConfigAldeano.NIVEL_MAX, true, v -> t.nivel = v);
			Ui.tx(c, num((double) t.precio / Math.max(1, t.cantidad)) + " fab", vx + 504, y + 17, Ui.ORO, Ui.CHICA);
			boolean hx = Ui.sobre(mx, my, vx + vw - 24, y + 7, 18, 20) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.txc(c, "×", vx + vw - 15, y + 17, hx ? ROJO : Ui.GRIS, Ui.H2);
			zonaLista(vx + vw - 24, y + 7, 18, 20, () -> l.tratos.remove(idx));
		}
		if (n < ConfigAldeano.MAX_TRATOS) {
			boton(c, mx, my, vx, vy + n * 38 - (int) scroll + 2, 150, 24, "+ Añadir trato", true,
				() -> client.setScreen(new PantallaObjeto(this, "Objeto del trato nuevo", false, false, id -> {
					if (l.tratos.size() < ConfigAldeano.MAX_TRATOS) {
						l.tratos.add(new ConfigAldeano.Trato(ConfigAldeano.VENTA, id, 1, 1, 4, 1));
					}
				})));
		}
		cerrarLista(c);
		int fy = oy + alto - 102;
		c.fill(ox + 1, fy - 6, ox + ancho - 1, fy - 5, Ui.LINEA);
		Ui.tx(c, "Reposición de los usos (minutos de juego)", x0, fy + 12, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, x0 + 270, fy + 2, 70, 20, "repo", Math.max(1, cfg.reposicion / 1200), 1, 36000, false, v -> cfg.reposicion = v * 1200);
		Ui.tx(c, "Recargar los usos al instante (fabitas)", x0, fy + 42, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, x0 + 270, fy + 32, 70, 20, "precioRecarga", cfg.precioRecarga, 0, ConfigAldeano.MAX_PRECIO, false, v -> cfg.precioRecarga = v);
		Ui.tx(c, "Volverlo a bloque (fabitas)", x0 + 360, fy + 42, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, x0 + 520, fy + 32, 70, 20, "precioBloque", cfg.precioBloque, 0, ConfigAldeano.MAX_PRECIO, false, v -> cfg.precioBloque = v);
		if (cfg.listas.size() > 1) {
			boton(c, mx, my, ox + ancho - 176, fy, 160, 24, "Eliminar esta lista", false, () -> {
				cfg.listas.remove(lista);
				lista = Math.max(0, lista - 1);
				scroll = 0;
			});
		}
		Ui.tx(c, "Compra: el jugador paga fabitas y recibe el objeto. Venta: entrega el objeto y recibe fabitas.", x0, fy + 64, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "El trato se abre cuando el aldeano llega a ese nivel (sube comerciando). Los usos son para todos los jugadores juntos: precios bajos al vender", x0, fy + 76, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "y altos al comprar hacen que las fabitas sean difíciles de juntar. Al activarlo sale una lista al azar, distinta de la anterior.", x0, fy + 88, Ui.GRIS, Ui.CHICA);
	}
}
