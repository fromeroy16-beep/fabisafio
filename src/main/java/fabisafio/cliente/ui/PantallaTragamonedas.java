package fabisafio.cliente.ui;

import fabisafio.economia.casino.ConfigTragamonedas;
import fabisafio.red.CasinoGuardarC2S;
import fabisafio.red.CasinoPedirC2S;
import java.text.NumberFormat;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;

/** Editor del tragamonedas (solo operadores): rodillos, premios y cuánto cobra. La tabla vive en el servidor. */
public class PantallaTragamonedas extends PantallaEditor {
	private static final String[] PESTANAS = {"Rodillos", "Cobro"};
	/** Las tres tragamonedas, en el orden del nivel (0 clásica, 1 Aurorita, 2 Negra). */
	private static final String[] NOMBRES = {"Clásica", "Aurorita", "Negra"};
	private ConfigTragamonedas cfg;
	private String guardado;
	private int pestana;

	public PantallaTragamonedas(Screen padre, ConfigTragamonedas cfg) {
		super("Tragamonedas", padre, 680, 420);
		poner(cfg);
	}

	private void poner(ConfigTragamonedas nueva) {
		cfg = nueva;
		guardado = nueva.aJsonCompacto();
	}

	/** Llega la configuración del servidor (al abrir o después de guardar). */
	public static void recibir(String json) {
		ConfigTragamonedas c = ConfigTragamonedas.leerBorrador(json);
		if (c == null) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof PantallaTragamonedas p) {
			boolean mismo = p.cfg.nivel == c.nivel;
			p.poner(c);
			p.scroll = 0;
			if (mismo) {
				p.avisar("Guardado");
			}
		} else if (mc.currentScreen instanceof PantallaEditor e && !(e instanceof PantallaTragamonedas)) {
			// editando un premio u objeto: no se pisa el trabajo en curso
			return;
		} else {
			mc.setScreen(new PantallaTragamonedas(mc.currentScreen, c));
		}
	}

	public static void pedir() {
		pedir(0);
	}

	/** Pide la tabla de una tragamonedas: 0 clásica, 1 Aurorita, 2 Negra. */
	public static void pedir(int nivel) {
		if (ClientPlayNetworking.canSend(CasinoPedirC2S.ID)) {
			ClientPlayNetworking.send(new CasinoPedirC2S(nivel));
		}
	}

	private boolean modificado() {
		return !cfg.aJsonCompacto().equals(guardado);
	}

	private void guardar() {
		String json = cfg.aJsonCompacto();
		if (json.length() > CasinoGuardarC2S.MAXIMO) {
			avisar("Es demasiado grande para guardar: quita premios o encantamientos");
			return;
		}
		if (ClientPlayNetworking.canSend(CasinoGuardarC2S.ID)) {
			ClientPlayNetworking.send(new CasinoGuardarC2S(json));
		}
	}

	private static String num(long n) {
		return NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(n);
	}

	private static String porcentaje(double x) {
		return String.format(Locale.forLanguageTag("es-CL"), "%.1f", x * 100.0) + " %";
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "TRAGAMONEDAS", "Qué cobra y qué da cada símbolo");
		boolean cambios = modificado();
		// cada tragamonedas (clásica, Aurorita y Negra) tiene su propia tabla
		for (int i = 0; i < NOMBRES.length; i++) {
			int nivel = i;
			chip(c, mx, my, ox + ancho - 192 - 8 - (3 - i) * 66, oy + 8, 62, 19, NOMBRES[i], cfg.nivel == i, Ui.ORO, false, () -> {
				if (nivel == cfg.nivel) {
					return;
				}
				if (modificado()) {
					avisar("Guarda antes de cambiar");
				} else {
					pedir(nivel);
				}
			});
		}
		principal(c, mx, my, ox + ancho - 192, oy + 8, 92, 19, cambios ? "Guardar" : "Guardado", 0xF2B83A, cambios, this::guardar);
		boton(c, mx, my, ox + ancho - 92, oy + 8, 76, 19, "Cerrar", false, this::close);
		for (int i = 0; i < PESTANAS.length; i++) {
			int idx = i;
			chip(c, mx, my, ox + 16 + i * 96, oy + 44, 90, 24, PESTANAS[i], pestana == i, Ui.ORO, false, () -> {
				pestana = idx;
				scroll = 0;
			});
		}
		if (pestana == 0) {
			rodillos(c, mx, my);
		} else {
			cobro(c, mx, my);
		}
		// pie: cuánto devuelve en promedio
		int py = oy + alto - 24;
		c.fill(ox + 1, py - 10, ox + ancho - 1, py - 9, Ui.LINEA);
		double devuelve = cfg.fabitasPorTirada();
		double ratio = devuelve / Math.max(1, cfg.cobro);
		String t = "Devuelve en promedio " + String.format(Locale.forLanguageTag("es-CL"), "%.2f", devuelve) + " fabitas por cada " + num(cfg.cobro) + " que cobra ("
			+ porcentaje(ratio) + ")";
		Ui.tx(c, t, ox + 16, py + 4, ratio > 1.0 ? ROJO : (ratio >= 0.8 ? VERDE : Ui.ORO), Ui.MEDIO);
		Ui.tx(c, (ratio > 1.0 ? "¡Paga más de lo que cobra! " : "Solo las monedas dan fabitas; los demás objetos no cuentan aquí. ") + "Hay premio en el "
			+ porcentaje(cfg.probabilidadGanar()) + " de las tiradas", ox + 16, py + 17, Ui.GRIS, Ui.CHICA);
		pieAviso(c, ox + ancho - 300, oy + 57);
	}

	// ---- rodillos ----

	private static String unaDe(double p) {
		return p <= 0 ? "nunca" : "1 de " + num(Math.max(1, Math.round(1.0 / p)));
	}

	private void rodillos(DrawContext c, int mx, int my) {
		int x0 = ox + 16;
		Ui.tx(c, "Objeto", x0 + 40, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Peso", x0 + 160, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Con 2 iguales da", x0 + 212, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Con 3 iguales da", x0 + 330, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Cada cuántas tiradas", x0 + 452, oy + 86, Ui.GRIS, Ui.CHICA);
		int n = cfg.simbolos.size();
		abrirLista(c, x0, oy + 96, ancho - 40, alto - 96 - 56, n * 38 + 40);
		for (int i = 0; i < n; i++) {
			ConfigTragamonedas.Simbolo s = cfg.simbolos.get(i);
			int idx = i;
			int y = vy + i * 38 - (int) scroll;
			long moneda = s.valorMoneda();
			Ui.rrb(c, vx, y, vw, 34, 7, Ui.CARTA, moneda > 0 ? 0xFF6B5420 : Ui.LINEA);
			boolean hov = Ui.sobre(mx, my, vx + 5, y + 5, 24, 24) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.rrb(c, vx + 5, y + 5, 24, 24, 5, hov ? 0xFF2C282D : Ui.CARTA2, hov ? Ui.ORO : Ui.LINEA);
			c.drawItem(PantallaObjeto.pila(s.item), vx + 9, y + 9);
			zonaLista(vx + 5, y + 5, 24, 24, () -> client.setScreen(new PantallaObjeto(this, "Símbolo", false, false, id -> s.item = id)));
			Ui.tx(c, PantallaObjeto.nombre(s.item), vx + 40, y + (moneda > 0 ? 13 : 18), Ui.TXT, Ui.SEMI);
			if (moneda > 0) {
				Ui.tx(c, "da fabitas", vx + 40, y + 25, Ui.ORO, Ui.CHICA);
			}
			numero(c, mx, my, vx + 148, y + 7, 52, 20, "peso" + idx, s.peso, 1, 1000, true, v -> s.peso = v);
			numero(c, mx, my, vx + 212, y + 7, 44, 20, "dosmin" + idx, s.dosMin, 0, ConfigTragamonedas.MAX_CANTIDAD, true, v -> {
				s.dosMin = v;
				s.dosMax = Math.max(s.dosMax, v);
			});
			Ui.txc(c, "a", vx + 264, y + 18, Ui.GRIS, Ui.CHICA);
			numero(c, mx, my, vx + 272, y + 7, 44, 20, "dosmax" + idx, s.dosMax, 0, ConfigTragamonedas.MAX_CANTIDAD, true, v -> s.dosMax = Math.max(v, s.dosMin));
			numero(c, mx, my, vx + 330, y + 7, 44, 20, "tresmin" + idx, s.tresMin, 0, ConfigTragamonedas.MAX_CANTIDAD, true, v -> {
				s.tresMin = v;
				s.tresMax = Math.max(s.tresMax, v);
			});
			Ui.txc(c, "a", vx + 382, y + 18, Ui.GRIS, Ui.CHICA);
			numero(c, mx, my, vx + 390, y + 7, 44, 20, "tresmax" + idx, s.tresMax, 0, ConfigTragamonedas.MAX_CANTIDAD, true, v -> s.tresMax = Math.max(v, s.tresMin));
			Ui.tx(c, "2 iguales: " + (s.dosMax <= 0 ? "nada" : unaDe(cfg.probabilidadDos(s))), vx + 452, y + 13, Ui.TXT, Ui.CHICA);
			Ui.tx(c, "3 iguales: " + (s.tresMax <= 0 ? "nada" : unaDe(cfg.probabilidadTres(s))), vx + 452, y + 25, Ui.TXT, Ui.CHICA);
			if (n > 1) {
				boolean hx = Ui.sobre(mx, my, vx + vw - 24, y + 7, 18, 20) && Ui.sobre(mx, my, vx, vy, vw, vh);
				Ui.txc(c, "×", vx + vw - 15, y + 17, hx ? ROJO : Ui.GRIS, Ui.H2);
				zonaLista(vx + vw - 24, y + 7, 18, 20, () -> cfg.simbolos.remove(idx));
			}
		}
		if (n < ConfigTragamonedas.MAX_SIMBOLOS) {
			boton(c, mx, my, vx, vy + n * 38 - (int) scroll + 2, 150, 24, "+ Añadir símbolo", true,
				() -> client.setScreen(new PantallaObjeto(this, "Símbolo nuevo", false, false, id -> {
					if (cfg.simbolos.stream().noneMatch(x -> id.equals(x.item))) {
						cfg.simbolos.add(ConfigTragamonedas.simboloNuevo(id));
					}
				})));
		}
		cerrarLista(c);
		Ui.tx(c, "Cada rodillo tiene 8 caras que repiten estos símbolos. El premio es el objeto que se repite, en la cantidad que pongas.", ox + 16, oy + alto - 58, Ui.GRIS, Ui.CHICA);
	}

	// ---- cobro ----

	private void cobro(DrawContext c, int mx, int my) {
		Ui.etiqueta(c, "FABITAS POR TIRADA", ox + 16, oy + 96);
		numero(c, mx, my, ox + 16, oy + 108, 110, 34, "cobro", (int) cfg.cobro, 1, (int) ConfigTragamonedas.MAX_COBRO, false, v -> cfg.cobro = v);
		int[] rapidos = {1, 2, 5, 10, 25, 50, 100};
		for (int i = 0; i < rapidos.length; i++) {
			int v = rapidos[i];
			chip(c, mx, my, ox + 140 + i * 56, oy + 115, 50, 22, String.valueOf(v), cfg.cobro == v, Ui.ORO, false, () -> cfg.cobro = v);
		}
		Ui.tx(c, "Se cobran al tirar de la palanca: del saldo, o de las monedas si lleva una en la mano.", ox + 16, oy + 168, Ui.GRIS, Ui.MEDIO);
		Ui.tx(c, "Si el mismo objeto sale 2 o 3 veces, el jugador recibe ese objeto en la cantidad de la tabla.", ox + 16, oy + 186, Ui.GRIS, Ui.MEDIO);
		Ui.tx(c, "Solo las monedas de fabitas dan fabitas. Ganancias de 100 fabitas o más se avisan a todo el servidor.", ox + 16, oy + 204, Ui.GRIS, Ui.MEDIO);
	}
}
