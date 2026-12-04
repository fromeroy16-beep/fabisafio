package fabisafio.cliente.pool;

import fabisafio.pool.PoolMedidas;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Lo que se ve en pantalla mientras se juega: los dos jugadores, las bolas que les quedan, el turno, la barra de fuerza y las ayudas. */
final class PoolHud {
	private static final int ORO = 0xFFF2C94C;
	private static final int VERDE = 0xFF58E07A;
	private static final int ROJO = 0xFFFF6B5E;
	private static final int GRIS = 0xFFC7D2CB;
	private static final int[] RULETA = {0xFFE63946, 0xFFF4A261, 0xFFF2E94E, 0xFF2EC27E, 0xFF3A86FF, 0xFF8E5CF0, 0xFFF06BB0};
	private static final NumberFormat FORMATO = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));

	private PoolHud() {
	}

	static void dibujar(DrawContext g) {
		if (!PoolCamara.activo()) {
			return;
		}
		MinecraftClient c = MinecraftClient.getInstance();
		if (c.options.hudHidden) {
			return;
		}
		TextRenderer tr = c.textRenderer;
		int w = g.getScaledWindowWidth();
		int h = g.getScaledWindowHeight();
		int cx = w / 2;
		tarjeta(g, tr, cx - 130, 6, 0);
		tarjeta(g, tr, cx + 10, 6, 1);
		String centro = "Pozo " + FORMATO.format(PoolCliente.pozo);
		g.drawCenteredTextWithShadow(tr, centro, cx, 10, ORO);
		g.drawCenteredTextWithShadow(tr, "gana " + FORMATO.format(PoolCliente.premio), cx, 22, VERDE);
		boolean mio = PoolCliente.yo == PoolCliente.turno;
		String turno = mio ? "Tu turno" : "Turno de " + PoolCliente.nombre(PoolCliente.turno);
		int seg = PoolCliente.restanAhora();
		g.drawCenteredTextWithShadow(tr, turno + "  ·  " + seg + " s", cx, 40, seg <= 10 ? ROJO : 0xFFFFFFFF);
		if (!PoolCliente.msg.isEmpty()) {
			g.drawCenteredTextWithShadow(tr, tr.trimToWidth(PoolCliente.msg, w - 40), cx, 54, GRIS);
		}
		long ahora = System.currentTimeMillis();
		if (ahora < PoolCliente.avisoHasta && !PoolCliente.aviso.isEmpty()) {
			g.drawCenteredTextWithShadow(tr, PoolCliente.aviso, cx, 68, ROJO);
		}
		boolean puede = PoolCliente.puedeTirar();
		if (PoolCamara.modo() == PoolCamara.TIRO && puede) {
			barra(g, w - 34, h / 2 - 70, 14, 140, PoolCamara.carga);
			g.drawCenteredTextWithShadow(tr, "Mantén clic derecho para cargar y suelta para tirar", cx, h - 64, 0xFFFFFFFF);
			g.drawCenteredTextWithShadow(tr, "Mouse: apuntar y inclinar  ·  Shift: apuntado fino  ·  Clic izquierdo: alejar la cámara", cx, h - 52, GRIS);
		} else if (PoolCamara.modo() == PoolCamara.LIBRE) {
			if (puede) {
				g.drawCenteredTextWithShadow(tr, "Clic izquierdo para volver al tiro", cx, h - 64, 0xFFFFFFFF);
			} else {
				g.drawCenteredTextWithShadow(tr, mio ? "Esperando que paren las bolas…" : "Esperando a " + PoolCliente.nombre(PoolCliente.turno), cx, h - 64, 0xFFFFFFFF);
			}
			g.drawCenteredTextWithShadow(tr, "Mouse: girar  ·  Rueda: acercar o alejar", cx, h - 52, GRIS);
		}
		g.drawCenteredTextWithShadow(tr, "E: resumen  ·  Esc: salir de la mesa", cx, h - 40, 0xFF9AA8A0);
	}

	private static void tarjeta(DrawContext g, TextRenderer tr, int x, int y, int i) {
		boolean turno = PoolCliente.turno == i;
		boolean yo = PoolCliente.yo == i;
		g.fill(x, y, x + 120, y + 44, turno ? 0xC01B4D2E : 0xA0101A14);
		g.drawBorder(x, y, 120, 44, turno ? ORO : 0xFF3A4A40);
		String n = PoolCliente.nombre(i) + (yo ? " (tú)" : "");
		g.drawText(tr, tr.trimToWidth(n, 112), x + 4, y + 4, 0xFFFFFFFF, true);
		g.drawText(tr, i == 0 ? "lisas" : "rayadas", x + 4, y + 15, GRIS, false);
		int[] bolas = i == 0 ? PoolCliente.lisas : PoolCliente.rayadas;
		int bx = x + 5;
		for (int b : bolas) {
			bola(g, bx + 4, y + 33, 4, b);
			bx += 11;
		}
		if (bolas.length == 0 && PoolCliente.negra) {
			bola(g, x + 9, y + 33, 4, 8);
			g.drawText(tr, "¡la negra!", x + 18, y + 30, ORO, false);
		}
	}

	/** Una bolita del HUD (círculo con el color de la bola, con franja si es rayada). */
	static void bola(DrawContext g, int cx, int cy, int r, int n) {
		int col = n == 8 ? 0xFF111111 : RULETA[Math.max(0, PoolMedidas.color(n)) % RULETA.length];
		boolean rayada = PoolMedidas.tipo(n) == 2;
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.round(Math.sqrt(r * r + 0.5 - dy * dy));
			int c = rayada && Math.abs(dy) > r / 2 ? 0xFFF2F2F2 : col;
			g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, c);
		}
	}

	private static void barra(DrawContext g, int x, int y, int w, int h, float f) {
		g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF0A1A10);
		g.fill(x, y, x + w, y + h, 0xFF24362B);
		int alto = (int) (h * Math.max(0.0F, Math.min(1.0F, f)));
		for (int i = 0; i < alto; i++) {
			float k = (float) i / h;
			int r = (int) (60 + 195 * Math.min(1.0F, k * 2.0F));
			int gr = (int) (220 - 160 * Math.max(0.0F, k * 2.0F - 1.0F));
			g.fill(x, y + h - 1 - i, x + w, y + h - i, 0xFF000000 | r << 16 | gr << 8 | 60);
		}
		g.drawBorder(x - 2, y - 2, w + 4, h + 4, 0xFFF2C94C);
	}
}
