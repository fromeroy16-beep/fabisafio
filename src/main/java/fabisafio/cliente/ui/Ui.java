package fabisafio.cliente.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Dibujo del panel: rectángulos redondeados, textos con Inter, interruptores, chips. */
public final class Ui {
	public static final Identifier CABECERA = Identifier.of("fabisafio", "ui_cabecera");
	public static final Identifier H2 = Identifier.of("fabisafio", "ui_h2");
	public static final Identifier MEDIO = Identifier.of("fabisafio", "ui_medium");
	public static final Identifier SEMI = Identifier.of("fabisafio", "ui_semibold");
	public static final Identifier CHICA = Identifier.of("fabisafio", "ui_small");

	public static final int FONDO = 0xFF0F0E10;
	public static final int CARTA = 0xFF1A181B;
	public static final int CARTA2 = 0xFF232024;
	public static final int LINEA = 0xFF343033;
	public static final int TXT = 0xFFEEEAE2;
	public static final int GRIS = 0xFF938E86;
	public static final int TENUE = 0xFF5E5A55;
	public static final int ORO = 0xFFF2B83A;
	public static final int BLANCO = 0xFFFFFFFF;

	private Ui() {
	}

	public static TextRenderer tr() {
		return MinecraftClient.getInstance().textRenderer;
	}

	public static Text t(String s, Identifier f) {
		return Text.literal(s).setStyle(Style.EMPTY.withFont(f));
	}

	public static int ancho(String s, Identifier f) {
		return tr().getWidth(t(s, f));
	}

	private static int desfase(Identifier f) {
		if (f == CABECERA) {
			return 6;
		}
		if (f == H2) {
			return 5;
		}
		return f == CHICA ? 3 : 4;
	}

	/** Texto con y = centro vertical de la línea. */
	public static void tx(DrawContext c, String s, int x, int cy, int col, Identifier f) {
		c.drawText(tr(), t(s, f), x, cy - desfase(f), col, false);
	}

	public static void txc(DrawContext c, String s, int cx, int cy, int col, Identifier f) {
		tx(c, s, cx - ancho(s, f) / 2, cy, col, f);
	}

	public static void txd(DrawContext c, String s, int xDerecha, int cy, int col, Identifier f) {
		tx(c, s, xDerecha - ancho(s, f), cy, col, f);
	}

	public static void rr(DrawContext c, int x, int y, int w, int h, int r, int col) {
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt((double) r * r - dy * dy));
			c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
			c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, col);
		}
		c.fill(x, y + r, x + w, y + h - r, col);
	}

	public static void rrb(DrawContext c, int x, int y, int w, int h, int r, int fill, int borde) {
		rr(c, x, y, w, h, r, borde);
		rr(c, x + 1, y + 1, w - 2, h - 2, Math.max(1, r - 1), fill);
	}

	public static boolean sobre(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static int argb(int rgb) {
		return 0xFF000000 | rgb;
	}

	public static int mezcla(int a, int b, float k) {
		k = Math.max(0.0F, Math.min(1.0F, k));
		int ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF;
		int br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
		return 0xFF000000 | Math.round(ar + (br - ar) * k) << 16 | Math.round(ag + (bg - ag) * k) << 8 | Math.round(ab + (bb - ab) * k);
	}

	/** Color legible encima de un relleno del color (negro sobre amarillo/cian, blanco sobre el resto). */
	public static int sobreColor(int rgb) {
		int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
		double lum = 0.2126 * r + 0.7152 * g + 0.0722 * b;
		return lum > 150 ? 0xFF1C1408 : BLANCO;
	}

	public static void etiqueta(DrawContext c, String s, int x, int y) {
		tx(c, s, x, y, ORO, CHICA);
	}

	public static void carta(DrawContext c, int x, int y, int w, int h) {
		rrb(c, x, y, w, h, 10, CARTA, LINEA);
	}

	public static void interruptor(DrawContext c, int x, int y, boolean on, int color) {
		rr(c, x, y, 24, 13, 6, on ? argb(color) : 0xFF3A3638);
		rr(c, on ? x + 12 : x + 2, y + 2, 9, 9, 4, BLANCO);
	}

	/** Botón tipo chip. Devuelve true si el ratón está encima. */
	public static boolean chip(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, boolean on, int color) {
		boolean hov = sobre(mx, my, x, y, w, h);
		int fill = on ? mezcla(0xFF1A181B, color, 0.28F) : (hov ? 0xFF2C282D : CARTA2);
		rrb(c, x, y, w, h, 5, fill, on ? argb(color) : LINEA);
		txc(c, s, x + w / 2, y + h / 2, on ? BLANCO : GRIS, on ? SEMI : MEDIO);
		return hov;
	}

	/** Botón relleno del color. */
	public static void boton(DrawContext c, int mx, int my, int x, int y, int w, int h, String s, int color, boolean activo) {
		boolean hov = activo && sobre(mx, my, x, y, w, h);
		int fill = activo ? (hov ? mezcla(color, 0xFFFFFF, 0.12F) : argb(color)) : 0xFF3A3638;
		rr(c, x, y, w, h, 7, fill);
		txc(c, s, x + w / 2, y + h / 2, activo ? sobreColor(color) : GRIS, H2);
	}

	public static void candado(DrawContext c, int x, int y, int col) {
		c.fill(x - 4, y, x + 4, y + 6, col);
		c.fill(x - 3, y - 4, x - 1, y, col);
		c.fill(x + 1, y - 4, x + 3, y, col);
		c.fill(x - 3, y - 5, x + 3, y - 4, col);
	}

	/** Escala la GUI para que entre un panel de ancho x alto (como el prototipo). */
	private static double original = -1.0;

	public static void ajustarEscala(Screen s, int ancho, int alto) {
		Window w = MinecraftClient.getInstance().getWindow();
		double actual = w.getScaleFactor();
		double ideal = Math.min((double) w.getFramebufferWidth() / ancho, (double) w.getFramebufferHeight() / alto);
		double objetivo = Math.max(1.0, Math.min(6.0, Math.floor(ideal * 4.0) / 4.0));
		if (Math.abs(objetivo - actual) > 1.0E-6) {
			if (original < 0.0) {
				original = actual;
			}
			w.setScaleFactor(objetivo);
			s.width = w.getScaledWidth();
			s.height = w.getScaledHeight();
		}
	}

	public static void restaurarEscala() {
		if (original > 0.0) {
			MinecraftClient.getInstance().getWindow().setScaleFactor(original);
		}
		original = -1.0;
	}
}
