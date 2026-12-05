package fabisafio.cliente.economia;

import fabisafio.Color;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Los dibujos de las mesas hechos con rectángulos: cartas, palos, dados, moneda y la rueda de colores. */
final class MesaDibujo {
	private static final String[] CORAZON = {".#.#.", "#####", "#####", ".###.", "..#.."};
	private static final String[] PICA = {"..#..", ".###.", "#####", "#####", "..#.."};
	private static final String[] DIAMANTE = {"..#..", ".###.", "#####", ".###.", "..#.."};
	private static final String[] TREBOL = {".###.", ".###.", "#####", "#.#.#", "..#.."};
	/** Posición de los puntos de cada dado (0..8 sobre una grilla de 3x3). */
	private static final int[][] PUNTOS = {
		{4}, {0, 8}, {0, 4, 8}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};

	private MesaDibujo() {
	}

	// ---- texto ----

	/** El texto con la letra que eligió el jugador. */
	static net.minecraft.text.Text texto(String s) {
		net.minecraft.util.Identifier f = EstiloMesa.fuente();
		return f == null ? net.minecraft.text.Text.literal(s)
			: net.minecraft.text.Text.literal(s).setStyle(net.minecraft.text.Style.EMPTY.withFont(f));
	}

	static int ancho(TextRenderer tr, String s) {
		return tr.getWidth(texto(s));
	}

	static void texto(DrawContext g, TextRenderer tr, String s, float x, float cy, int color, float sc) {
		g.getMatrices().push();
		g.getMatrices().translate(x, cy - 4.0F * sc, 0.0F);
		g.getMatrices().scale(sc, sc, 1.0F);
		g.drawText(tr, texto(s), 0, 0, color, true);
		g.getMatrices().pop();
	}

	static void textoC(DrawContext g, TextRenderer tr, String s, float cx, float cy, int color, float sc) {
		texto(g, tr, s, cx - ancho(tr, s) * sc / 2.0F, cy, color, sc);
	}

	static void textoD(DrawContext g, TextRenderer tr, String s, float xd, float cy, int color, float sc) {
		texto(g, tr, s, xd - ancho(tr, s) * sc, cy, color, sc);
	}

	// ---- formas ----

	/** Rectángulo con las esquinas cortadas (1 px). */
	static void caja(DrawContext g, int x, int y, int w, int h, int color) {
		g.fill(x + 1, y, x + w - 1, y + h, color);
		g.fill(x, y + 1, x + w, y + h - 1, color);
	}

	static void cajaBorde(DrawContext g, int x, int y, int w, int h, int fondo, int borde) {
		EstiloMesa.caja(g, x, y, w, h, fondo, borde);
	}

	private static void mapa(DrawContext g, String[] filas, int x, int y, int esc, int color) {
		for (int j = 0; j < filas.length; j++) {
			String f = filas[j];
			int i = 0;
			while (i < f.length()) {
				if (f.charAt(i) == '#') {
					int k = i;
					while (k < f.length() && f.charAt(k) == '#') {
						k++;
					}
					g.fill(x + i * esc, y + j * esc, x + k * esc, y + (j + 1) * esc, color);
					i = k;
				} else {
					i++;
				}
			}
		}
	}

	static void palo(DrawContext g, char palo, int x, int y, int esc, int color) {
		String[] m = switch (palo) {
			case 'H' -> CORAZON;
			case 'D' -> DIAMANTE;
			case 'C' -> TREBOL;
			default -> PICA;
		};
		mapa(g, m, x, y, esc, color);
	}

	// ---- cartas ----

	static final int CARTA_W = 24;
	static final int CARTA_H = 34;

	static void carta(DrawContext g, TextRenderer tr, String c, int x, int y) {
		if (c.equals("??")) {
			cajaBorde(g, x, y, CARTA_W, CARTA_H, 0xFF2850A8, 0xFFF4F1E8);
			caja(g, x + 3, y + 3, CARTA_W - 6, CARTA_H - 6, 0xFF1D3A7A);
			textoC(g, tr, "F", x + CARTA_W / 2.0F, y + CARTA_H / 2.0F + 0.5F, 0xFFF2B83A, 1.3F);
			return;
		}
		char p = c.charAt(c.length() - 1);
		String rango = c.substring(0, c.length() - 1);
		int col = p == 'H' || p == 'D' ? 0xFFC8202A : 0xFF16161A;
		cajaBorde(g, x, y, CARTA_W, CARTA_H, 0xFFF4F1E8, 0xFF16161A);
		texto(g, tr, rango, x + 3.0F, y + 6.0F, col, rango.length() > 1 ? 0.7F : 0.85F);
		palo(g, p, x + 3, y + 11, 1, col);
		palo(g, p, x + 7, y + 19, 2, col);
	}

	// ---- dados ----

	static final int DADO = 36;

	static void dado(DrawContext g, int x, int y, int v) {
		g.fill(x + 3, y, x + DADO - 3, y + DADO, 0xFF2A1B10);
		g.fill(x, y + 3, x + DADO, y + DADO - 3, 0xFF2A1B10);
		g.fill(x + 1, y + 1, x + DADO - 1, y + DADO - 1, 0xFF2A1B10);
		g.fill(x + 3, y + 1, x + DADO - 3, y + DADO - 1, 0xFFF6F2E8);
		g.fill(x + 1, y + 3, x + DADO - 1, y + DADO - 3, 0xFFF6F2E8);
		g.fill(x + 2, y + 2, x + DADO - 2, y + DADO - 2, 0xFFF6F2E8);
		if (v < 1 || v > 6) {
			return;
		}
		for (int p : PUNTOS[v - 1]) {
			int cx = x + 9 + p % 3 * 9;
			int cy = y + 9 + p / 3 * 9;
			int col = v == 1 ? 0xFFC8202A : 0xFF16161A;
			g.fill(cx - 1, cy - 2, cx + 2, cy + 3, col);
			g.fill(cx - 2, cy - 1, cx + 3, cy + 2, col);
		}
	}

	// ---- moneda ----

	private static void elipse(DrawContext g, int cx, int cy, int rx, int ry, int color) {
		for (int dy = -ry; dy < ry; dy++) {
			double yy = (dy + 0.5) / ry;
			int h = (int) Math.round(rx * Math.sqrt(Math.max(0.0, 1.0 - yy * yy)));
			if (h > 0) {
				g.fill(cx - h, cy + dy, cx + h, cy + dy + 1, color);
			}
		}
	}

	/** Una cara de la moneda vista con la altura {@code sy} (1 = de frente, 0 = de canto). */
	static void moneda(DrawContext g, TextRenderer tr, int cx, int cy, int r, double sy, boolean cara) {
		int ry = Math.max(1, (int) Math.round(r * sy));
		elipse(g, cx, cy + 3, r, ry, 0xFF6E4A0C);
		elipse(g, cx, cy, r, ry, 0xFFB58318);
		elipse(g, cx, cy, r - 2, Math.max(1, ry - 2), 0xFFF2B83A);
		if (ry < 7) {
			return;
		}
		elipse(g, cx, cy, r - 5, Math.max(1, ry - 5), 0xFFE7A52A);
		if (cara) {
			float sc = r / 7.5F;
			g.getMatrices().push();
			g.getMatrices().translate(cx - tr.getWidth("F") * sc / 2.0F, cy - 4.0F * sc * (float) sy, 0.0F);
			g.getMatrices().scale(sc, sc * (float) sy, 1.0F);
			g.drawText(tr, "F", 0, 0, 0xFF6E4A0C, false);
			g.getMatrices().pop();
		} else {
			int a = Math.max(1, (int) Math.round(r * 0.5));
			int b = Math.max(1, (int) Math.round(ry * 0.5));
			int t = Math.max(1, (int) Math.round(r * 0.14));
			int tv = Math.max(1, (int) Math.round(r * 0.14 * sy));
			g.fill(cx - t, cy - b, cx + t, cy + b, 0xFF6E4A0C);
			g.fill(cx - a, cy - tv, cx + a, cy + tv, 0xFF6E4A0C);
		}
	}

	/** La moneda parada de canto. */
	static void monedaCanto(DrawContext g, int cx, int cy, int r) {
		g.fill(cx - 3, cy - r, cx + 4, cy + r + 3, 0xFF6E4A0C);
		g.fill(cx - 2, cy - r, cx + 3, cy + r + 2, 0xFFD39A1E);
		g.fill(cx - 1, cy - r, cx, cy + r + 2, 0xFFF2B83A);
	}

	// ---- rueda de colores ----

	static final int RUEDA_X = 92;
	static final int RUEDA_Y = 84;
	static final int RUEDA_R = 48;
	static final int RUEDA_HUECO = 16;

	/** Qué color hay bajo ese punto de la pantalla (-1 si ninguno). */
	static int colorEn(double lx, double ly) {
		double dx = lx - RUEDA_X;
		double dy = ly - RUEDA_Y;
		double d = Math.hypot(dx, dy);
		if (d < RUEDA_HUECO || d > RUEDA_R) {
			return -1;
		}
		double ang = Math.atan2(dx, -dy);
		if (ang < 0.0) {
			ang += Math.PI * 2.0;
		}
		return (int) (ang / (Math.PI / 4.0)) % 8;
	}

	static void rueda(DrawContext g, TextRenderer tr, int hover, boolean apagada, String[] mult) {
		for (int dy = -RUEDA_R - 2; dy <= RUEDA_R + 1; dy++) {
			int corrida = -1;
			int inicio = 0;
			for (int dx = -RUEDA_R - 2; dx <= RUEDA_R + 2; dx++) {
				int clase = clase(dx + 0.5, dy + 0.5);
				if (clase != corrida) {
					if (corrida != -1) {
						tramo(g, inicio, dx, dy, corrida, hover, apagada);
					}
					corrida = clase;
					inicio = dx;
				}
			}
			if (corrida != -1) {
				tramo(g, inicio, RUEDA_R + 3, dy, corrida, hover, apagada);
			}
		}
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4.0;
			for (int r = RUEDA_HUECO; r <= RUEDA_R; r++) {
				int x = RUEDA_X + (int) Math.round(Math.sin(a) * r);
				int y = RUEDA_Y - (int) Math.round(Math.cos(a) * r);
				g.fill(x, y, x + 1, y + 1, EstiloMesa.barra());
			}
		}
		for (int i = 0; i < 8; i++) {
			double a = (i + 0.5) * Math.PI / 4.0;
			float x = RUEDA_X + (float) (Math.sin(a) * 32.0);
			float y = RUEDA_Y - (float) (Math.cos(a) * 32.0);
			int rgb = Color.byIndex(i).rgb;
			int lum = (299 * (rgb >> 16 & 255) + 587 * (rgb >> 8 & 255) + 114 * (rgb & 255)) / 1000;
			textoC(g, tr, mult[i], x, y, lum > 150 ? 0xFF10130F : 0xFFFFFFFF, 0.85F);
		}
	}

	/** 0..7 = un color, 100 = borde dorado, -1 = nada. */
	private static int clase(double dx, double dy) {
		double d = Math.hypot(dx, dy);
		if (d < RUEDA_HUECO - 2.0 || d > RUEDA_R + 2.0) {
			return -1;
		}
		if (d < RUEDA_HUECO || d > RUEDA_R) {
			return 100;
		}
		double ang = Math.atan2(dx, -dy);
		if (ang < 0.0) {
			ang += Math.PI * 2.0;
		}
		return (int) (ang / (Math.PI / 4.0)) % 8;
	}

	private static void tramo(DrawContext g, int x0, int x1, int dy, int clase, int hover, boolean apagada) {
		int col;
		if (clase == 100) {
			col = EstiloMesa.borde();
		} else {
			int rgb = Color.byIndex(clase).rgb;
			col = 0xFF000000 | rgb;
			if (apagada) {
				col = mezcla(col, EstiloMesa.fondo(), 0.65F);
			} else if (clase == hover) {
				col = mezcla(col, 0xFFFFFFFF, 0.35F);
			}
		}
		g.fill(RUEDA_X + x0, RUEDA_Y + dy, RUEDA_X + x1, RUEDA_Y + dy + 1, col);
	}

	static int mezcla(int a, int b, float k) {
		int r = (int) (((a >> 16) & 255) * (1.0F - k) + ((b >> 16) & 255) * k);
		int gg = (int) (((a >> 8) & 255) * (1.0F - k) + ((b >> 8) & 255) * k);
		int bl = (int) ((a & 255) * (1.0F - k) + (b & 255) * k);
		return 0xFF000000 | r << 16 | gg << 8 | bl;
	}

	// ---- ruleta de casino ----

	static final int CASINO_X = 92;
	static final int CASINO_Y = 84;
	static final int CASINO_R = 48;

	/** El color de una casilla de la ruleta de casino (R rojo, N negro, V verde). */
	static int colorCasilla(char c) {
		return c == 'R' ? 0xFFC62828 : (c == 'N' ? 0xFF161618 : 0xFF1B9A48);
	}

	/**
	 * La rueda de la ruleta de casino. {@code giro} es cuánto ha girado la rueda (radianes, hacia la derecha);
	 * la bola se dibuja en el ángulo absoluto {@code bolaAng} (desde arriba, hacia la derecha) y a una
	 * distancia que va de la pista (0) a la casilla (1). {@code resalta} marca una casilla (-1 ninguna).
	 */
	static void ruedaCasino(DrawContext g, int cx, int cy, int r, String rueda, double giro, boolean bola, double bolaAng, double hundida, int resalta) {
		int n = rueda.length();
		double dos = Math.PI * 2.0;
		double sector = dos / n;
		int[] fila = new int[2 * r + 1];
		for (int dy = -r; dy <= r; dy++) {
			for (int dx = -r; dx <= r; dx++) {
				double d = Math.sqrt(dx * dx + dy * dy);
				int col = 0;
				if (d <= r) {
					double a = Math.atan2(dx, -dy);
					double rel = ((a - giro) % dos + dos) % dos;
					if (d >= r - 0.9) {
						col = 0xFFD2A93A;
					} else if (d >= r - 3.0) {
						col = 0xFF5A381E;
					} else if (d >= r * 0.80) {
						col = 0xFF0F3A22;
					} else if (d >= r * 0.55) {
						int k = (int) (rel / sector) % n;
						double f = rel / sector - Math.floor(rel / sector);
						col = f < 0.05 || f > 0.95 ? 0xFF8A6A22 : colorCasilla(rueda.charAt(k));
						if (k == resalta) {
							col = mezcla(col, 0xFFFFFFFF, 0.35F);
						}
					} else if (d >= r * 0.31) {
						col = 0xFF1C1C1E;
						double q = ((a - giro) % (Math.PI / 2.0) + Math.PI / 2.0) % (Math.PI / 2.0);
						if (d < r * 0.5 && (q < 0.07 || q > Math.PI / 2.0 - 0.07)) {
							col = 0xFFB8912E;
						}
					} else if (d >= r * 0.26) {
						col = 0xFF8A6A22;
					} else {
						col = 0xFFD2A93A;
					}
				}
				fila[dx + r] = col;
			}
			int ini = 0;
			while (ini < fila.length) {
				int fin = ini;
				while (fin + 1 < fila.length && fila[fin + 1] == fila[ini]) {
					fin++;
				}
				if (fila[ini] != 0) {
					g.fill(cx - r + ini, cy + dy, cx - r + fin + 1, cy + dy + 1, fila[ini]);
				}
				ini = fin + 1;
			}
		}
		if (bola) {
			double rp = r * (0.89 + (0.675 - 0.89) * hundida);
			int bx = (int) Math.round(cx + rp * Math.sin(bolaAng));
			int by = (int) Math.round(cy - rp * Math.cos(bolaAng));
			elipse(g, bx + 1, by + 1, 3, 3, 0x66000000);
			elipse(g, bx, by, 3, 3, 0xFFF4F4F4);
		}
		// el marcador de arriba (de dónde se lee el resultado)
		g.fill(cx - 1, cy - r - 3, cx + 1, cy - r + 1, 0xFFF2C94C);
	}
}
