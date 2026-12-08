package fabisafio.cliente.ui;

import fabisafio.Color;
import fabisafio.economia.mesa.ConfigApuestas;
import fabisafio.economia.mesa.JuegoMesa;
import fabisafio.red.ApuestasGuardarC2S;
import fabisafio.red.ApuestasPedirC2S;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Editor de las mesas de apuestas (solo operadores): límites de cada juego y cuánto paga cada apuesta. */
public class PantallaApuestas extends PantallaEditor {
	private static final String[] PESTANAS = {"Límites", "Color de la ruleta", "Dados y moneda", "Ruleta de casino"};
	private ConfigApuestas cfg;
	private String guardado;
	private int pestana;

	public PantallaApuestas(Screen padre, ConfigApuestas cfg) {
		super("Apuestas", padre, 680, 470);
		poner(cfg);
	}

	private void poner(ConfigApuestas nueva) {
		cfg = nueva;
		guardado = nueva.aJson();
	}

	/** Llega la configuración del servidor (al abrir o después de guardar). */
	public static void recibir(String json) {
		ConfigApuestas c = ConfigApuestas.desdeJson(json);
		if (c == null) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof PantallaApuestas p) {
			p.poner(c);
			p.avisar("Guardado");
		} else if (mc.currentScreen instanceof PantallaEditor) {
			// editando otra cosa: no se pisa
			return;
		} else {
			mc.setScreen(new PantallaApuestas(mc.currentScreen, c));
		}
	}

	public static void pedir() {
		if (ClientPlayNetworking.canSend(ApuestasPedirC2S.ID)) {
			ClientPlayNetworking.send(new ApuestasPedirC2S());
		}
	}

	private boolean modificado() {
		return !cfg.aJson().equals(guardado);
	}

	private void guardar() {
		String json = cfg.aJson();
		if (json.length() > ApuestasGuardarC2S.MAXIMO) {
			avisar("Es demasiado grande para guardar");
			return;
		}
		if (ClientPlayNetworking.canSend(ApuestasGuardarC2S.ID)) {
			ClientPlayNetworking.send(new ApuestasGuardarC2S(json));
		}
	}

	private static String porcentaje(double x) {
		return String.format(Locale.forLanguageTag("es-CL"), "%.1f", x * 100.0) + " %";
	}

	/** Un pago en décimas, como se lee: 23 → ×2,3. */
	private static String mult(int dec) {
		return dec % 10 == 0 ? "×" + dec / 10 : "×" + dec / 10 + "," + dec % 10;
	}

	private static int colorRetorno(double r) {
		return r > 1.0 ? ROJO : (r >= 0.85 ? VERDE : Ui.ORO);
	}

	@Override
	protected void dibujar(DrawContext c, int mx, int my, float d) {
		cabecera(c, "MESAS DE APUESTAS", "Cuánto se puede apostar y cuánto paga cada juego");
		boolean cambios = modificado();
		principal(c, mx, my, ox + ancho - 192, oy + 8, 92, 19, cambios ? "Guardar" : "Guardado", 0xF2B83A, cambios, this::guardar);
		boton(c, mx, my, ox + ancho - 92, oy + 8, 76, 19, "Cerrar", false, this::close);
		for (int i = 0; i < PESTANAS.length; i++) {
			int idx = i;
			chip(c, mx, my, ox + 16 + i * 150, oy + 44, 144, 24, PESTANAS[i], pestana == i, Ui.ORO, false, () -> pestana = idx);
		}
		switch (pestana) {
			case 0 -> limites(c, mx, my);
			case 1 -> colores(c, mx, my);
			case 2 -> dadosMoneda(c, mx, my);
			default -> casino(c, mx, my);
		}
		pieAviso(c, ox + ancho - 300, oy + 57);
	}

	// ---- límites ----

	private void limites(DrawContext c, int mx, int my) {
		Ui.tx(c, "Juego", ox + 16, oy + 92, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Apuesta mínima", ox + 280, oy + 92, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "Apuesta máxima", ox + 430, oy + 92, Ui.GRIS, Ui.CHICA);
		for (int i = 0; i < JuegoMesa.VALORES.length; i++) {
			JuegoMesa j = JuegoMesa.VALORES[i];
			ConfigApuestas.Limites l = cfg.limites.get(j.id);
			if (l == null) {
				l = new ConfigApuestas.Limites();
				cfg.limites.put(j.id, l);
			}
			final ConfigApuestas.Limites lim = l;
			int y = oy + 104 + i * 40;
			Ui.rrb(c, ox + 16, y, ancho - 32, 34, 7, Ui.CARTA, Ui.LINEA);
			Ui.tx(c, j.nombre, ox + 30, y + 17, j.disponible ? Ui.TXT : Ui.GRIS, Ui.SEMI);
			if (!j.disponible) {
				Ui.tx(c, "abre pronto", ox + 150, y + 17, Ui.TENUE, Ui.CHICA);
			}
			numero(c, mx, my, ox + 280, y + 5, 110, 24, "min" + j.id, (int) lim.min, 1, (int) ConfigApuestas.LIMITE_MAXIMO, false, v -> {
				lim.min = v;
				lim.max = Math.max(lim.max, v);
			});
			numero(c, mx, my, ox + 430, y + 5, 110, 24, "max" + j.id, (int) lim.max, 1, (int) ConfigApuestas.LIMITE_MAXIMO, false, v -> {
				lim.max = v;
				lim.min = Math.min(lim.min, v);
			});
		}
		int yp = oy + 104 + JuegoMesa.VALORES.length * 40 + 6;
		Ui.tx(c, "Partidas seguidas por juego", ox + 30, yp + 12, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, ox + 280, yp, 110, 24, "partidasMax", cfg.partidasMax, 1, 1000, false, v -> cfg.partidasMax = v);
		Ui.tx(c, "Espera (min)", ox + 420, yp + 12, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, ox + 520, yp, 70, 24, "esperaMin", cfg.esperaMin, 1, 1440, false, v -> cfg.esperaMin = v);
		Ui.tx(c, "En los dados, el máximo vale para cada zona. En el color de la ruleta, para cada apuesta.", ox + 16, oy + alto - 34, Ui.GRIS, Ui.CHICA);
	}

	// ---- color de la ruleta ----

	private void colores(DrawContext c, int mx, int my) {
		Ui.tx(c, "El pago va en décimas: 70 = ×7. Incluye la apuesta (apostar 10 con ×7 devuelve 70).", ox + 16, oy + 90, Ui.GRIS, Ui.CHICA);
		for (int i = 0; i < 8; i++) {
			Color col = Color.byIndex(i);
			int idx = i;
			int y = oy + 104 + i * 34;
			Ui.rrb(c, ox + 16, y, ancho - 32, 30, 7, Ui.CARTA, Ui.LINEA);
			Ui.rr(c, ox + 28, y + 8, 14, 14, 4, 0xFF000000 | col.rgb);
			Ui.tx(c, Character.toUpperCase(col.id.charAt(0)) + col.id.substring(1), ox + 52, y + 15, Ui.TXT, Ui.SEMI);
			Ui.tx(c, col.nombre, ox + 130, y + 15, Ui.GRIS, Ui.CHICA);
			numero(c, mx, my, ox + 300, y + 3, 70, 24, "color" + i, cfg.color[i], 11, 1000, false, v -> cfg.color[idx] = v);
			Ui.tx(c, "= " + mult(cfg.color[i]), ox + 384, y + 15, Ui.ORO, Ui.SEMI);
			double r = cfg.color[i] / 80.0;
			Ui.tx(c, "devuelve " + porcentaje(r) + " si sale parejo", ox + 450, y + 15, colorRetorno(r), Ui.CHICA);
		}
		Ui.tx(c, "Los operadores eligen el color de la ruleta, así que \"parejo\" es 1 de cada 8. Los operadores no pueden apostar.", ox + 16, oy + alto - 34, Ui.GRIS, Ui.CHICA);
	}

	// ---- dados y cara o cruz ----

	private void dadosMoneda(DrawContext c, int mx, int my) {
		Ui.tx(c, "El pago va en décimas: 23 = ×2,3. Incluye la apuesta.", ox + 16, oy + 90, Ui.GRIS, Ui.CHICA);
		Ui.tx(c, "DADOS (dos dados, se puede apostar a varias zonas a la vez)", ox + 16, oy + 106, Ui.ORO, Ui.SEMI);
		String[] nombres = {"Bajo (suma 2 a 6)", "Siete", "Alto (suma 8 a 12)", "Dobles (dos iguales)"};
		int[] casos = {15, 6, 15, 6};
		for (int i = 0; i < 4; i++) {
			int idx = i;
			int y = oy + 120 + i * 32;
			int dec = i == 0 ? cfg.dadosBajo : (i == 1 ? cfg.dadosSiete : (i == 2 ? cfg.dadosAlto : cfg.dadosDobles));
			Ui.rrb(c, ox + 16, y, ancho - 32, 28, 7, Ui.CARTA, Ui.LINEA);
			Ui.tx(c, nombres[i], ox + 30, y + 14, Ui.TXT, Ui.SEMI);
			Ui.tx(c, casos[i] + " de 36", ox + 200, y + 14, Ui.GRIS, Ui.CHICA);
			numero(c, mx, my, ox + 300, y + 2, 70, 24, "dado" + i, dec, 11, 1000, false, v -> {
				switch (idx) {
					case 0 -> cfg.dadosBajo = v;
					case 1 -> cfg.dadosSiete = v;
					case 2 -> cfg.dadosAlto = v;
					default -> cfg.dadosDobles = v;
				}
			});
			Ui.tx(c, "= " + mult(dec), ox + 384, y + 14, Ui.ORO, Ui.SEMI);
			double r = ConfigApuestas.retorno(casos[i], dec);
			Ui.tx(c, "devuelve " + porcentaje(r), ox + 450, y + 14, colorRetorno(r), Ui.CHICA);
		}
		Ui.tx(c, "CARA O CRUZ", ox + 16, oy + 266, Ui.ORO, Ui.SEMI);
		int y = oy + 280;
		Ui.rrb(c, ox + 16, y, ancho - 32, 28, 7, Ui.CARTA, Ui.LINEA);
		Ui.tx(c, "Si acierta el lado", ox + 30, y + 14, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, ox + 300, y + 2, 70, 24, "moneda", cfg.monedaPago, 11, 1000, false, v -> cfg.monedaPago = v);
		Ui.tx(c, "= " + mult(cfg.monedaPago), ox + 384, y + 14, Ui.ORO, Ui.SEMI);
		double rm = (1.0 - cfg.monedaCanto / 100.0) / 2.0 * cfg.monedaPago / 10.0;
		Ui.tx(c, "devuelve " + porcentaje(rm), ox + 450, y + 14, colorRetorno(rm), Ui.CHICA);
		int y2 = oy + 312;
		Ui.rrb(c, ox + 16, y2, ancho - 32, 28, 7, Ui.CARTA, Ui.LINEA);
		Ui.tx(c, "Cae de canto (pierde quien apostó), en %", ox + 30, y2 + 14, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, ox + 300, y2 + 2, 70, 24, "canto", cfg.monedaCanto, 0, 50, false, v -> cfg.monedaCanto = v);
		Ui.tx(c, "Blackjack paga 6 a 5 en blackjack natural y 1 a 1 el resto. No se cambia.", ox + 16, oy + alto - 34, Ui.GRIS, Ui.CHICA);
	}

	// ---- ruleta de casino ----

	private void casino(DrawContext c, int mx, int my) {
		Ui.tx(c, "El color sale por probabilidad. Rojo y negro se reparten lo que no es verde. El pago va en décimas: 20 = ×2.", ox + 16, oy + 90, Ui.GRIS, Ui.CHICA);
		double pv = cfg.ruletaVerdePct;
		double[] prob = {(100.0 - pv) / 2.0, (100.0 - pv) / 2.0, pv};
		String[] nombres = {"Rojo", "Negro", "Verde"};
		int[] colores = {0xFFC62828, 0xFF2A2A2E, 0xFF1B9A48};
		for (int i = 0; i < 3; i++) {
			int y = oy + 108 + i * 38;
			int dec = i == 2 ? cfg.ruletaVerde : cfg.ruletaRojoNegro;
			Ui.rrb(c, ox + 16, y, ancho - 32, 32, 7, Ui.CARTA, Ui.LINEA);
			Ui.rr(c, ox + 28, y + 9, 14, 14, 4, colores[i]);
			Ui.tx(c, nombres[i], ox + 52, y + 16, Ui.TXT, Ui.SEMI);
			Ui.tx(c, (prob[i] == Math.rint(prob[i]) ? String.valueOf((int) prob[i]) : String.valueOf(prob[i])) + " % de salir", ox + 120, y + 16, Ui.GRIS, Ui.CHICA);
			if (i == 0) {
				numero(c, mx, my, ox + 300, y + 4, 70, 24, "casinoRN", dec, 11, 1000, false, v -> cfg.ruletaRojoNegro = v);
			} else if (i == 2) {
				numero(c, mx, my, ox + 300, y + 4, 70, 24, "casinoV", dec, 11, 1000, false, v -> cfg.ruletaVerde = v);
			} else {
				Ui.tx(c, "igual que el rojo", ox + 300, y + 16, Ui.TENUE, Ui.CHICA);
			}
			Ui.tx(c, "= " + mult(dec), ox + 384, y + 16, Ui.ORO, Ui.SEMI);
			double r = prob[i] / 100.0 * dec / 10.0;
			Ui.tx(c, "devuelve " + porcentaje(r), ox + 450, y + 16, colorRetorno(r), Ui.CHICA);
		}
		int y = oy + 226;
		Ui.rrb(c, ox + 16, y, ancho - 32, 32, 7, Ui.CARTA, Ui.LINEA);
		Ui.tx(c, "Probabilidad de verde (%)", ox + 30, y + 16, Ui.TXT, Ui.SEMI);
		numero(c, mx, my, ox + 300, y + 4, 70, 24, "casinoVerdePct", cfg.ruletaVerdePct, 1, 20, false, v -> cfg.ruletaVerdePct = v);
		Ui.tx(c, "Los jugadores no ven las probabilidades. Con verde al 2 %, un pago de ×40 deja la casa ganando.", ox + 16, oy + alto - 34, Ui.GRIS, Ui.CHICA);
	}
}
