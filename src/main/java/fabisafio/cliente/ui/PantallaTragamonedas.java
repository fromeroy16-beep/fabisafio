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
	private static final String[] PESTANAS = {"Rodillos", "Premios", "Cobro"};
	private ConfigTragamonedas cfg;
	private String guardado;
	private int pestana;
	private double[] prob = new double[0];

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
			p.poner(c);
			p.avisar("Guardado");
		} else if (mc.currentScreen instanceof PantallaEditor e && !(e instanceof PantallaTragamonedas)) {
			// editando un premio u objeto: no se pisa el trabajo en curso
			return;
		} else {
			mc.setScreen(new PantallaTragamonedas(mc.currentScreen, c));
		}
	}

	public static void pedir() {
		if (ClientPlayNetworking.canSend(CasinoPedirC2S.ID)) {
			ClientPlayNetworking.send(new CasinoPedirC2S());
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
		cabecera(c, "TRAGAMONEDAS", "Qué cobra, qué símbolos tiene y qué premios da");
		boolean cambios = modificado();
		principal(c, mx, my, ox + ancho - 192, oy + 8, 92, 19, cambios ? "Guardar" : "Guardado", 0xF2B83A, cambios, this::guardar);
		boton(c, mx, my, ox + ancho - 92, oy + 8, 76, 19, "Cerrar", false, this::close);
		for (int i = 0; i < PESTANAS.length; i++) {
			int idx = i;
			chip(c, mx, my, ox + 16 + i * 96, oy + 44, 90, 24, PESTANAS[i], pestana == i, Ui.ORO, false, () -> {
				pestana = idx;
				scroll = 0;
			});
		}
		prob = cfg.probabilidades();
		switch (pestana) {
			case 0 -> rodillos(c, mx, my);
			case 1 -> premios(c, mx, my);
			default -> cobro(c, mx, my);
		}
		// pie: cuánto devuelve en promedio
		int py = oy + alto - 24;
		c.fill(ox + 1, py - 10, ox + ancho - 1, py - 9, Ui.LINEA);
		double devuelve = cfg.fabitasPorTirada();
		double ratio = devuelve / Math.max(1, cfg.cobro);
		String t = "Devuelve en promedio " + String.format(Locale.forLanguageTag("es-CL"), "%.2f", devuelve) + " fabitas por cada " + num(cfg.cobro) + " que cobra ("
			+ porcentaje(ratio) + ")";
		Ui.tx(c, t, ox + 16, py + 4, ratio > 1.0 ? ROJO : (ratio >= 0.8 ? VERDE : Ui.ORO), Ui.MEDIO);
		double gana = 0;
		for (double x : prob) {
			gana += x;
		}
		Ui.tx(c, (ratio > 1.0 ? "¡Paga más de lo que cobra! " : "Los premios en objetos no cuentan en esta cuenta. ") + "Se gana en el " + porcentaje(gana)
			+ " de las tiradas", ox + 16, py + 17, Ui.GRIS, Ui.CHICA);
		pieAviso(c, ox + ancho - 300, oy + 57);
	}

	// ---- rodillos ----

	private void rodillos(DrawContext c, int mx, int my) {
		Ui.tx(c, "Objeto", ox + 60, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Peso", ox + 330, oy + 86, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Cuánto sale", ox + 410, oy + 86, Ui.GRIS, Ui.CHICA);
		int n = cfg.simbolos.size();
		abrirLista(c, ox + 16, oy + 96, ancho - 40, alto - 96 - 56, n * 34 + 40);
		double total = 0;
		for (ConfigTragamonedas.Simbolo s : cfg.simbolos) {
			total += Math.max(0, s.peso);
		}
		for (int i = 0; i < n; i++) {
			ConfigTragamonedas.Simbolo s = cfg.simbolos.get(i);
			int idx = i;
			int y = vy + i * 34 - (int) scroll;
			Ui.rrb(c, vx, y, vw, 30, 7, Ui.CARTA, Ui.LINEA);
			boolean hov = Ui.sobre(mx, my, vx + 5, y + 3, 24, 24) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.rrb(c, vx + 5, y + 3, 24, 24, 5, hov ? 0xFF2C282D : Ui.CARTA2, hov ? Ui.ORO : Ui.LINEA);
			ItemStack pila = PantallaObjeto.pila(s.item);
			c.drawItem(pila, vx + 9, y + 7);
			zonaLista(vx + 5, y + 3, 24, 24, () -> client.setScreen(new PantallaObjeto(this, "Símbolo", false, false, id -> s.item = id)));
			Ui.tx(c, PantallaObjeto.nombre(s.item), vx + 40, y + 16, Ui.TXT, Ui.SEMI);
			numero(c, mx, my, vx + 304, y + 5, 56, 20, "peso" + idx, s.peso, 1, 1000, true, v -> s.peso = v);
			double p = total <= 0 ? 0 : Math.max(0, s.peso) / total;
			int bx = vx + 394;
			Ui.rr(c, bx, y + 11, 120, 8, 4, 0xFF262326);
			Ui.rr(c, bx, y + 11, Math.max(4, (int) (120 * p)), 8, 4, Ui.ORO);
			Ui.tx(c, porcentaje(p), bx + 128, y + 16, Ui.TXT, Ui.MEDIO);
			if (n > 1) {
				boolean hx = Ui.sobre(mx, my, vx + vw - 24, y + 5, 18, 20) && Ui.sobre(mx, my, vx, vy, vw, vh);
				Ui.txc(c, "×", vx + vw - 15, y + 15, hx ? ROJO : Ui.GRIS, Ui.H2);
				zonaLista(vx + vw - 24, y + 5, 18, 20, () -> cfg.simbolos.remove(idx));
			}
		}
		if (n < ConfigTragamonedas.MAX_SIMBOLOS) {
			boton(c, mx, my, vx, vy + n * 34 - (int) scroll + 2, 150, 24, "+ Añadir símbolo", true,
				() -> client.setScreen(new PantallaObjeto(this, "Símbolo nuevo", false, false, id -> cfg.simbolos.add(new ConfigTragamonedas.Simbolo(id, 10)))));
		}
		cerrarLista(c);
		Ui.tx(c, "Cada rodillo tiene 8 caras que repiten estos símbolos. Más peso = sale más seguido.", ox + 16, oy + alto - 58, Ui.GRIS, Ui.CHICA);
	}

	// ---- premios ----

	private String resumenRecompensas(ConfigTragamonedas.Premio p) {
		StringBuilder sb = new StringBuilder();
		boolean una = ConfigTragamonedas.MODO_UNA.equals(p.modo);
		int mostradas = 0;
		for (ConfigTragamonedas.Recompensa r : p.recompensas) {
			if (mostradas == 2) {
				sb.append(" +").append(p.recompensas.size() - 2).append(" más");
				break;
			}
			if (mostradas > 0) {
				sb.append(una ? " o " : " + ");
			}
			long v = r.fabitasPorUnidad();
			String cant = r.maximo > r.cantidad ? num(r.cantidad * Math.max(1L, v)) + "–" + num(r.maximo * Math.max(1L, v)) : num(r.cantidad * Math.max(1L, v));
			sb.append(cant).append(v > 0L ? " fabitas" : " " + PantallaObjeto.nombre(r.item));
			mostradas++;
		}
		return sb.length() == 0 ? "Sin recompensas" : sb.toString();
	}

	private void premios(DrawContext c, int mx, int my) {
		Ui.tx(c, "Cada tirada paga un solo premio: el de más arriba que coincida. Pon arriba los más difíciles.", ox + 16, oy + 86, Ui.GRIS, Ui.CHICA);
		int n = cfg.premios.size();
		abrirLista(c, ox + 16, oy + 96, ancho - 40, alto - 96 - 56, n * 40 + 40);
		for (int i = 0; i < n; i++) {
			ConfigTragamonedas.Premio p = cfg.premios.get(i);
			int idx = i;
			int y = vy + i * 40 - (int) scroll;
			boolean hov = Ui.sobre(mx, my, vx, y, vw - 110, 36) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.rrb(c, vx, y, vw, 36, 7, hov ? 0xFF211F23 : Ui.CARTA, p.recompensas.isEmpty() ? ROJO : (hov ? Ui.GRIS : Ui.LINEA));
			zonaLista(vx, y, vw - 110, 36, () -> client.setScreen(new PantallaPremioEd(this, cfg, p)));
			Ui.tx(c, String.valueOf(i + 1), vx + 12, y + 19, Ui.GRIS, Ui.SEMI);
			// cuándo gana
			int x = vx + 30;
			if (ConfigTragamonedas.TIPO_IGUALES.equals(p.tipo)) {
				Ui.tx(c, p.iguales >= 3 ? "3 iguales" : "2 iguales", x, y + 19, Ui.ORO, Ui.SEMI);
				x += 62;
				if (p.items.isEmpty()) {
					Ui.tx(c, "cualquiera", x, y + 19, Ui.GRIS, Ui.CHICA);
				}
				for (int k = 0; k < Math.min(4, p.items.size()); k++) {
					c.drawItem(PantallaObjeto.pila(p.items.get(k)), x + k * 20, y + 10);
				}
			} else {
				for (int k = 0; k < 3; k++) {
					String it = p.combinacion.size() > k ? p.combinacion.get(k) : ConfigTragamonedas.COMODIN;
					Ui.rrb(c, x + k * 26, y + 6, 24, 24, 5, Ui.CARTA2, Ui.LINEA);
					ItemStack pila = PantallaObjeto.pila(it);
					if (pila.isEmpty()) {
						Ui.txc(c, "?", x + k * 26 + 12, y + 18, Ui.GRIS, Ui.SEMI);
					} else {
						c.drawItem(pila, x + k * 26 + 4, y + 10);
					}
				}
			}
			Ui.tx(c, resumenRecompensas(p), vx + 190, y + 19, p.recompensas.isEmpty() ? ROJO : Ui.TXT, Ui.MEDIO);
			double pr = idx < prob.length ? prob[idx] : 0;
			String veces = pr <= 0 ? "no sale" : "1 de " + num(Math.max(1, Math.round(1.0 / pr)));
			Ui.txd(c, veces, vx + vw - 118, y + 19, pr <= 0 ? ROJO : Ui.GRIS, Ui.CHICA);
			// subir, bajar, borrar
			int bx = vx + vw - 104;
			boolean sube = idx > 0;
			boolean baja = idx < n - 1;
			boolean hs = sube && Ui.sobre(mx, my, bx, y + 8, 20, 20) && Ui.sobre(mx, my, vx, vy, vw, vh);
			boolean hb = baja && Ui.sobre(mx, my, bx + 26, y + 8, 20, 20) && Ui.sobre(mx, my, vx, vy, vw, vh);
			boolean hd = Ui.sobre(mx, my, bx + 60, y + 8, 40, 20) && Ui.sobre(mx, my, vx, vy, vw, vh);
			Ui.rrb(c, bx, y + 8, 20, 20, 5, hs ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
			Ui.txc(c, "▲", bx + 10, y + 18, sube ? Ui.TXT : Ui.TENUE, Ui.CHICA);
			Ui.rrb(c, bx + 26, y + 8, 20, 20, 5, hb ? 0xFF2C282D : Ui.CARTA2, Ui.LINEA);
			Ui.txc(c, "▼", bx + 36, y + 18, baja ? Ui.TXT : Ui.TENUE, Ui.CHICA);
			Ui.rrb(c, bx + 60, y + 8, 40, 20, 5, hd ? 0xFF5E1A23 : 0xFF4A141B, 0xFF9E2B38);
			Ui.txc(c, "Quitar", bx + 80, y + 18, 0xFFFFC4CA, Ui.CHICA);
			if (sube) {
				zonaLista(bx, y + 8, 20, 20, () -> intercambiar(idx, idx - 1));
			}
			if (baja) {
				zonaLista(bx + 26, y + 8, 20, 20, () -> intercambiar(idx, idx + 1));
			}
			zonaLista(bx + 60, y + 8, 40, 20, () -> cfg.premios.remove(idx));
		}
		if (n < ConfigTragamonedas.MAX_PREMIOS) {
			boton(c, mx, my, vx, vy + n * 40 - (int) scroll + 2, 150, 24, "+ Añadir premio", true, () -> {
				ConfigTragamonedas.Premio nuevo = new ConfigTragamonedas.Premio();
				nuevo.combinacion.add(ConfigTragamonedas.COMODIN);
				nuevo.combinacion.add(ConfigTragamonedas.COMODIN);
				nuevo.combinacion.add(ConfigTragamonedas.COMODIN);
				nuevo.recompensas.add(new ConfigTragamonedas.Recompensa(ConfigTragamonedas.FABITAS, 1));
				cfg.premios.add(nuevo);
				client.setScreen(new PantallaPremioEd(this, cfg, nuevo));
			});
		}
		cerrarLista(c);
	}

	private void intercambiar(int a, int b) {
		ConfigTragamonedas.Premio t = cfg.premios.get(a);
		cfg.premios.set(a, cfg.premios.get(b));
		cfg.premios.set(b, t);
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
		Ui.tx(c, "Se descuentan del saldo del jugador cada vez que tira de la palanca.", ox + 16, oy + 168, Ui.GRIS, Ui.MEDIO);
		Ui.tx(c, "Si no le alcanza, no gira. Los premios en fabitas se suman a su saldo y los objetos salen por la bandeja.", ox + 16, oy + 186, Ui.GRIS, Ui.MEDIO);
		Ui.tx(c, "Ganancias de 100 fabitas o más se avisan a todo el servidor.", ox + 16, oy + 204, Ui.GRIS, Ui.MEDIO);
	}
}
