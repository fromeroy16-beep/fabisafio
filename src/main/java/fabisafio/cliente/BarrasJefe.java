package fabisafio.cliente;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Barras de vida de los cuatro jefes (Brute gladiador, Gólem de magma, Rey Wither y Peñis), dibujadas con texturas propias:
 * un panel (retrato, marco, placa y barra vacía) y un relleno que se recorta según la vida. Las demás barras siguen siendo las normales.
 */
public final class BarrasJefe {
	public static final int BRUTE = 0;
	public static final int GOLEM = 1;
	public static final int REY = 2;
	public static final int PENIS = 3;

	/** Tamaño lógico del dibujo (la textura mide el triple). */
	private static final int ANCHO = 240;
	private static final int[] ALTO = {48, 48, 52, 54};
	private static final float ESCALA = 0.9F;
	private static final int BX = 46;
	private static final int BW = 188;
	private static final String[] ARCHIVO = {"brute", "golem", "rey", "penis"};
	private static final Map<UUID, float[]> ESTELA = new HashMap<>();

	private BarrasJefe() {
	}

	private static Identifier tex(String n) {
		return Identifier.of("fabisafio", "textures/gui/jefes/" + n + ".png");
	}

	/** Qué jefe es esta barra, o -1 si es una barra normal. */
	public static int tipo(ClientBossBar b) {
		String n = b.getName().getString();
		if (n.startsWith("Brute gladiador")) {
			return BRUTE;
		}
		if (n.startsWith("Gólem de magma")) {
			return GOLEM;
		}
		if (n.startsWith("Rey Wither")) {
			return REY;
		}
		if (n.startsWith("Peñis gigante")) {
			return PENIS;
		}
		return -1;
	}

	/** Gladiadores que faltan si el Brute tiene el escudo morado (el servidor lo manda en el nombre tras U+2063 y «E»), o -1. */
	public static int escudoBrute(ClientBossBar b) {
		String n = b.getName().getString();
		int i = n.indexOf("\u2063E");
		if (i < 0) {
			return -1;
		}
		try {
			return Integer.parseInt(n.substring(i + 2).trim());
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/** Dibuja la barra con su borde superior en y y devuelve cuánto ocupa (en píxeles de pantalla). */
	public static int dibujar(DrawContext ctx, ClientBossBar bar, int centro, int y, TextRenderer fuente) {
		int t = tipo(bar);
		boolean alt = (t == REY && (bar.getColor() == BossBar.Color.BLUE || bar.getName().getString().contains("Guardia")))
			|| (t == PENIS && bar.getColor() == BossBar.Color.YELLOW);
		String base = ARCHIVO[t] + (alt ? (t == REY ? "_az" : "_f2") : "");
		int alto = ALTO[t];
		float v = Math.max(0.0F, Math.min(1.0F, bar.getPercent()));

		float[] est = ESTELA.computeIfAbsent(bar.getUuid(), k -> new float[]{v, System.currentTimeMillis()});
		long ahora = System.currentTimeMillis();
		float dt = Math.max(0.0F, (ahora - (long) est[1]) / 16.7F);
		est[1] = ahora;
		if (est[0] > v) {
			est[0] = v + (est[0] - v) * (float) Math.pow(0.96, dt);
		} else {
			est[0] = v;
		}
		if (ESTELA.size() > 16) {
			ESTELA.clear();
		}

		float izq = centro - ANCHO * ESCALA / 2.0F;
		var m = ctx.getMatrices();

		// Textura: 1 unidad lógica = 3 texels
		m.push();
		m.translate(izq, y, 0.0F);
		m.scale(ESCALA / 3.0F, ESCALA / 3.0F, 1.0F);
		ctx.drawTexture(tex(base + "_panel"), 0, 0, 0, 0, ANCHO * 3, alto * 3, ANCHO * 3, alto * 3);
		int x0 = (BX - 6) * 3;
		int total = (BW + 12) * 3;
		int escudo = (t == BRUTE || t == GOLEM) ? escudoBrute(bar) : -1;
		if (t == BRUTE) {
			x0 = 138;
			total = 564;
		}
		int by = (t == REY ? 28 : (t == BRUTE ? 24 : 26)) * 3;
		int ancho = Math.round(total * v);
		int anchoEstela = Math.round(total * est[0]);
		if (anchoEstela > ancho) {
			ctx.fill(x0 + ancho, by, x0 + anchoEstela, by + 36, 0xB8F4E4DC);
		}
		if (ancho > 0) {
			ctx.drawTexture(tex(escudo >= 0 && t == BRUTE ? "brute_escudo_fill" : base + "_fill"), x0, 0, x0, 0, ancho, alto * 3, ANCHO * 3, alto * 3);
			if (escudo >= 0 && t == GOLEM) {
				// el gólem invulnerable (fase): la barra se tiñe de azul y pulsa
				int al = (int) (70 + 40 * Math.sin(System.currentTimeMillis() / 1000.0 * 5.0));
				ctx.fill(x0, by, x0 + ancho, by + 36, (al << 24) | 0x78B4FF);
			}
		}
		if (t == GOLEM) {
			for (double marca : new double[]{2.0 / 3.0, 1.0 / 3.0}) {
				int x = x0 + (int) Math.round(total * marca) - 1;
				boolean vivo = v > marca + 0.0001;
				ctx.fill(x, by - 3, x + 3, by + 39, vivo ? 0xFFF2D27C : 0xFF3A2A2A);
				ctx.fill(x, by - 3, x + 3, by, vivo ? 0xFFFFF3C4 : 0xFF5A4545);
			}
		}
		if (t == BRUTE) {
			brutePlus(ctx, x0, total, ancho, v, escudo, by);
		}
		m.pop();

		// Textos y extras en coordenadas lógicas
		m.push();
		m.translate(izq, y, 0.0F);
		m.scale(ESCALA, ESCALA, 1.0F);
		switch (t) {
			case BRUTE -> {
				texto(ctx, fuente, "BRUTE GLADIADOR", BX + 7, 15, 0xFFFBE7B0);
				if (escudo > 0) {
					texto(ctx, fuente, "×" + escudo, 197, 15, 0xFFE3CEFF);
				}
			}
			case GOLEM -> {
				texto(ctx, fuente, "GÓLEM DE MAGMA", BX + 2, 17, 0xFFFFD9A0);
				if (escudo > 0) {
					texto(ctx, fuente, "×" + escudo, BX + BW - 22, 17, 0xFFBFDFFF);
				}
			}
			case REY -> texto(ctx, fuente, alt ? "REY WITHER · GUARDIA REAL" : "REY WITHER", BX + 2, 20, alt ? 0xFFAEE8FF : 0xFFE8D4FF);
			default -> dibujarPenis(ctx, fuente, v, alt);
		}
		m.pop();
		return Math.round(alto * ESCALA) + 6;
	}

	/** Extras del Brute, en píxeles de textura: destello y contorno del escudo, muescas de fase (se apagan al pasarlas) e icono. */
	private static void brutePlus(DrawContext ctx, int x0, int total, int ancho, float v, int escudo, int by) {
		long ms = System.currentTimeMillis();
		if (escudo >= 0) {
			if (ancho > 0) {
				int sx = x0 + (int) ((ms / 1000.0 * 140.0) % (total + 120)) - 60;
				for (int i = -30; i < 30; i += 3) {
					int xa = sx + i;
					int xb = xa + 3;
					int a = (int) ((1.0 - Math.abs(i) / 30.0) * 96);
					xa = Math.max(xa, x0);
					xb = Math.min(xb, x0 + ancho);
					if (xb > xa && a > 0) {
						ctx.fill(xa, by, xb, by + 36, (a << 24) | 0xFFFFFF);
					}
				}
			}
			int al = (int) (140 + 90 * Math.sin(ms / 1000.0 * 5.0));
			int col = (al << 24) | 0xB078FF;
			ctx.fill(131, 63, 709, 66, col);
			ctx.fill(131, 114, 709, 117, col);
			ctx.fill(131, 63, 134, 117, col);
			ctx.fill(706, 63, 709, 117, col);
			ctx.drawTexture(tex("brute_escudo_icono"), 546, 14, 0, 0, 33, 39, 33, 39);
		}
		for (double marca : new double[]{2.0 / 3.0, 1.0 / 3.0}) {
			int x = x0 + (int) Math.round(total * marca) - 1;
			boolean vivo = v > marca + 0.0001;
			ctx.fill(x, by - 3, x + 3, by + 39, vivo ? 0xFFF2D27C : 0xFF3A2A2A);
			ctx.fill(x, by - 3, x + 3, by, vivo ? 0xFFFFF3C4 : 0xFF5A4545);
			if (!vivo) {
				ctx.fill(x - 6, 117, x + 9, 129, 0xB8120806);
			}
		}
	}

	private static void texto(DrawContext ctx, TextRenderer f, String s, int x, int baseline, int color) {
		ctx.drawText(f, Text.literal(s).formatted(Formatting.BOLD), x, baseline - 8, color, true);
	}

	private static void dibujarPenis(DrawContext ctx, TextRenderer f, float v, boolean f2) {
		texto(ctx, f, "PEÑIS", BX + 2, 17, f2 ? 0xFFFFE45A : 0xFFFF9A6A);
		var m = ctx.getMatrices();
		m.push();
		m.translate(BX + BW - 6, 11, 0.0F);
		float ang = f2 ? (System.currentTimeMillis() % 100000L) / 16.7F * 0.12F : 0.3F;
		m.multiply(RotationAxis.POSITIVE_Z.rotation(ang));
		m.scale(14.0F / 128.0F, 14.0F / 128.0F, 1.0F);
		ctx.drawTexture(tex(f2 ? "rueda_amarilla" : "rueda"), -64, -64, 0, 0, 128, 128, 128, 128);
		m.pop();
		float acu = PenisHud.acumulacion();
		if (acu >= 0.0F) {
			int ax = BX + BW / 2 - 50;
			int ay = 26 + 12 + 8;
			ctx.fill(ax - 1, ay - 1, ax + 101, ay + 4, 0xFF000000);
			ctx.fill(ax, ay, ax + 100, ay + 3, 0xFF3A3A3A);
			ctx.fill(ax, ay, ax + Math.round(100 * Math.min(1.0F, acu)), ay + 3, 0xFFFFFFFF);
			for (int k = 1; k < 10; k++) {
				ctx.fill(ax + k * 10, ay, ax + k * 10 + 1, ay + 3, 0x73000000);
			}
		}
	}
}
