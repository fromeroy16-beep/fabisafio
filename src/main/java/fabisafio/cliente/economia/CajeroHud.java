package fabisafio.cliente.economia;

import fabisafio.cliente.Opciones;
import fabisafio.economia.Fabitas;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** El saldo arriba a la derecha, con las monedas que lo forman. */
public final class CajeroHud {
	private static final int MARGEN = 4;
	private static final int ALTO = 17;
	private static final int RELLENO = 5;
	private static final int ENTRE_TEXTO_Y_FICHA = 3;
	private static final int ENTRE_PARTES = 6;

	private CajeroHud() {
	}

	private static final NumberFormat FORMATO = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));
	private static final long DURACION_AVISO = 2200L;
	private static final int ORO = 0xFFFFD84A;
	private static long ultimo = -1L;
	private static long diferencia;
	private static long cuando;

	public static void dibujar(DrawContext g) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) {
			ultimo = -1L;
			return;
		}
		long saldo = CajeroCliente.saldo;
		long ahora = System.currentTimeMillis();
		if (ultimo < 0L || mc.player.age < 100) {
			ultimo = saldo;
		} else if (saldo != ultimo) {
			diferencia = (ahora - cuando < DURACION_AVISO ? diferencia : 0L) + (saldo - ultimo);
			ultimo = saldo;
			cuando = ahora;
		}
		if (mc.options.hudHidden || !Opciones.verSaldo) {
			return;
		}
		TextRenderer f = mc.textRenderer;
		long[] p = CajeroCliente.partes(saldo);
		boolean[] ver = {p[0] > 0L, p[1] > 0L, p[2] > 0L};
		String total = FORMATO.format(saldo);
		int contenido = f.getWidth(total);
		for (int i = 0; i < 3; i++) {
			if (ver[i]) {
				contenido += ENTRE_PARTES + f.getWidth(Long.toString(p[i])) + ENTRE_TEXTO_Y_FICHA + CajeroCliente.FICHA;
			}
		}
		int w = contenido + RELLENO * 2 + 2;
		int x = g.getScaledWindowWidth() - w - MARGEN;
		int y = MARGEN;
		caja(g, x, y, w, ALTO);
		int cx = x + 1 + RELLENO;
		g.drawText(f, total, cx, y + 5, ORO, true);
		cx += f.getWidth(total);
		for (int i = 0; i < 3; i++) {
			if (ver[i]) {
				String t = Long.toString(p[i]);
				cx += ENTRE_PARTES;
				g.drawText(f, t, cx, y + 5, -1, true);
				cx += f.getWidth(t) + ENTRE_TEXTO_Y_FICHA;
				g.drawTexture(CajeroCliente.icono(i), cx, y + 2, 0.0F, 0.0F, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA, CajeroCliente.FICHA);
				cx += CajeroCliente.FICHA;
			}
		}
		// lo que acaba de subir o bajar, un momento bajo la caja
		long pasado = ahora - cuando;
		if (diferencia != 0L && pasado < DURACION_AVISO) {
			int alfa = (int) Math.max(8L, Math.min(255L, (DURACION_AVISO - pasado) * 255L / 700L));
			String d = (diferencia > 0L ? "+" : "-") + FORMATO.format(Math.abs(diferencia));
			int color = (alfa << 24) | (diferencia > 0L ? 0x6CE86C : 0xFF6C6C);
			g.drawText(f, d, x + w - 2 - f.getWidth(d), y + ALTO + 3, color, true);
		}
	}

	private static void caja(DrawContext g, int x, int y, int w, int h) {
		g.fill(x + 1, y, x + w - 1, y + h, -16777216);
		g.fill(x, y + 1, x + w, y + h - 1, -16777216);
		g.fill(x + 2, y + 1, x + w - 2, y + h - 1, -7697782);
		g.fill(x + 1, y + 2, x + w - 1, y + h - 2, -7697782);
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, -266724581);
	}
}
