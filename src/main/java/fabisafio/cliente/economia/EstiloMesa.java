package fabisafio.cliente.economia;

import fabisafio.cliente.Opciones;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** El aspecto del panel de las mesas: textura, letra y diseño que elige cada jugador. */
public final class EstiloMesa {
	public static final String[] TEXTURAS = {"Liso", "Fieltro", "Tapete", "Ruleta", "Cuero", "Madera", "Piedra"};
	public static final String[] LETRAS = {"Pixel", "Rajdhani", "Cinzel", "Inter"};
	public static final String[] DISENOS = {"Cajas", "Dorado", "Bloques", "Neón", "Arcoíris", "Ficha"};
	/** Mezclas listas: nombre, textura, letra, diseño. */
	public static final Object[][] COMBOS = {
		{"Casino", 4, 2, 1}, {"Mazmorra", 6, 0, 2}, {"Taberna", 5, 1, 0}, {"Fieltro", 1, 2, 1},
		{"Neón", 0, 1, 3}, {"Arcoíris", 2, 1, 4}, {"Ficha", 3, 2, 5}, {"Rueda", 3, 1, 3}};

	// fondo, barra, tarjeta, zona, zona(hover), botón, botón(hover), botón apagado, monto, borde, claro
	private static final int[][] PALETA = {
		{0x1B4D2E, 0x10301D, 0x174026, 0x1F5233, 0x245C3A, 0x1F3F2C, 0x2F6B45, 0x1A3324, 0x0B2316, 0xD2A93A, 0xF2C94C},
		{0x1B4D2E, 0x10301D, 0x174026, 0x1F5233, 0x245C3A, 0x1F3F2C, 0x2F6B45, 0x1A3324, 0x0B2316, 0xD2A93A, 0xF2C94C},
		{0x0E3E24, 0x082A18, 0x0A2E1A, 0x145233, 0x1F7048, 0x145233, 0x1F7048, 0x0D3A22, 0x06200F, 0xE8E2CF, 0xFFE27A},
		{0x0F0E12, 0x07060A, 0x15131B, 0x241F2C, 0x3A3248, 0x241F2C, 0x3A3248, 0x17141C, 0x0A090D, 0xCFC6E0, 0xFFD24A},
		{0x2A1216, 0x1A0A0D, 0x3A1D22, 0x4A2428, 0x6A3438, 0x4A2428, 0x6A3438, 0x2E171A, 0x1A0A0D, 0xD2A93A, 0xF2C94C},
		{0x3A2414, 0x24150A, 0x4A2F1A, 0x5A3A20, 0x7A5230, 0x5A3A20, 0x7A5230, 0x3A2414, 0x24150A, 0xF0B050, 0xFFD27A},
		{0x2A2C30, 0x16171B, 0x3A3D42, 0x44474D, 0x5A5E66, 0x44474D, 0x5A5E66, 0x2E3034, 0x16171B, 0x7FD49A, 0xB8F0C8}};
	private static final String[] ARCHIVO = {null, "fieltro", "tapete", "rueda", "cuero", "madera", "piedra"};
	private static final int[] ARCO = {0xD63A3A, 0xE8802A, 0xE6C02A, 0x2A8A4A, 0x2AC0D6, 0x2A5FB0, 0x8A3AD6, 0xE63AA8};
	private static final Identifier F_RAJDHANI = Identifier.of("fabisafio", "mesa_rajdhani");
	private static final Identifier F_CINZEL = Identifier.of("fabisafio", "mesa_cinzel");
	private static final Identifier F_INTER = Identifier.of("fabisafio", "ui_medium");

	private EstiloMesa() {
	}

	private static int p(int i) {
		return 0xFF000000 | PALETA[Math.max(0, Math.min(PALETA.length - 1, Opciones.mesaTextura))][i];
	}

	public static int fondo() {
		return p(0);
	}

	public static int barra() {
		return p(1);
	}

	public static int tarjeta() {
		return p(2);
	}

	public static int zona() {
		return p(3);
	}

	public static int zonaHover() {
		return p(4);
	}

	public static int boton() {
		return p(5);
	}

	public static int botonHover() {
		return p(6);
	}

	public static int botonApagado() {
		return p(7);
	}

	public static int monto() {
		return p(8);
	}

	public static int borde() {
		return p(9);
	}

	public static int claro() {
		return p(10);
	}

	public static int diseno() {
		return Opciones.mesaDiseno;
	}

	/** null = la letra de Minecraft. */
	public static Identifier fuente() {
		return switch (Opciones.mesaLetra) {
			case 1 -> F_RAJDHANI;
			case 2 -> F_CINZEL;
			case 3 -> F_INTER;
			default -> null;
		};
	}

	public static void aplicar(int textura, int letra, int diseno) {
		Opciones.mesaTextura = textura;
		Opciones.mesaLetra = letra;
		Opciones.mesaDiseno = diseno;
		Opciones.guardar();
	}

	/** Pinta la textura sobre todo el panel (w x h). */
	public static void fondoTextura(DrawContext g, int w, int h) {
		int t = Math.max(0, Math.min(ARCHIVO.length - 1, Opciones.mesaTextura));
		g.fill(0, 0, w, h, fondo());
		if (ARCHIVO[t] == null) {
			return;
		}
		Identifier id = Identifier.of("fabisafio", "textures/gui/mesa/" + ARCHIVO[t] + ".png");
		if (t == 2 || t == 3) {
			g.drawTexture(id, 0, 0, w, h, 0.0F, 0.0F, 256, 180, 256, 180);
			return;
		}
		for (int y = 0; y < h; y += 64) {
			for (int x = 0; x < w; x += 64) {
				int dw = Math.min(64, w - x);
				int dh = Math.min(64, h - y);
				g.drawTexture(id, x, y, dw, dh, 0.0F, 0.0F, dw / 2, dh / 2, 32, 32);
			}
		}
	}

	private static int mezcla(int a, int b, float k) {
		int r = (int) ((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k);
		int gg = (int) ((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k);
		int bb = (int) ((a & 255) * (1 - k) + (b & 255) * k);
		return 0xFF000000 | r << 16 | gg << 8 | bb;
	}

	/** El marco de todo el panel según el diseño. */
	public static void marco(DrawContext g, int w, int h) {
		int d = diseno();
		int b = borde();
		switch (d) {
			case 4, 5 -> {
				int[] pal = ARCO;
				int grosor = 4;
				int per = 2 * (w + h);
				for (int i = 0; i < per; i++) {
					int col;
					if (d == 4) {
						col = 0xFF000000 | pal[(int) ((long) i * 8 / per) % 8];
					} else {
						int fase = i % 34;
						col = 0xFF000000 | (fase < 6 ? 0xD63A3A : fase < 8 ? 0xFFFFFF : fase < 14 ? 0x2A5FB0 : fase < 16 ? 0xFFFFFF : fase < 24 ? 0x2A8A4A : fase < 26 ? 0xFFFFFF : 0xE6C02A);
					}
					int x;
					int y;
					int dx = 0;
					int dy = 0;
					if (i < w) {
						x = i;
						y = 0;
						dy = 1;
					} else if (i < w + h) {
						x = w - 1;
						y = i - w;
						dx = -1;
					} else if (i < 2 * w + h) {
						x = w - 1 - (i - w - h);
						y = h - 1;
						dy = -1;
					} else {
						x = 0;
						y = h - 1 - (i - 2 * w - h);
						dx = 1;
					}
					if (dx != 0) {
						g.fill(Math.min(x, x + dx * grosor), y, Math.max(x + 1, x + dx * grosor + 1), y + 1, col);
					} else {
						g.fill(x, Math.min(y, y + dy * grosor), x + 1, Math.max(y + 1, y + dy * grosor + 1), col);
					}
				}
				g.fill(grosor, grosor, w - grosor, grosor + 1, 0x66000000);
			}
			case 3 -> {
				for (int i = 1; i <= 3; i++) {
					g.fill(-i, -i, w + i, 0, (0x28 - i * 7) << 24 | b & 0xFFFFFF);
					g.fill(-i, h, w + i, h + i, (0x28 - i * 7) << 24 | b & 0xFFFFFF);
				}
				borde(g, 0, 0, w, h, 2, b);
			}
			default -> {
				borde(g, 0, 0, w, h, 2, b);
				if (d == 1) {
					borde(g, 5, 5, w - 10, h - 10, 1, b);
				} else if (d == 2) {
					g.fill(2, 2, w - 2, 3, 0x33FFFFFF);
					g.fill(2, 2, 3, h - 2, 0x33FFFFFF);
					g.fill(2, h - 3, w - 2, h - 2, 0x66000000);
					g.fill(w - 3, 2, w - 2, h - 2, 0x66000000);
				}
			}
		}
	}

	private static void borde(DrawContext g, int x, int y, int w, int h, int gr, int col) {
		g.fill(x, y, x + w, y + gr, col);
		g.fill(x, y + h - gr, x + w, y + h, col);
		g.fill(x, y + gr, x + gr, y + h - gr, col);
		g.fill(x + w - gr, y + gr, x + w, y + h - gr, col);
	}

	/** Una caja con borde según el diseño (la del juego de siempre es el diseño 0). */
	public static void caja(DrawContext g, int x, int y, int w, int h, int fondo, int borde) {
		int d = diseno();
		int bd = borde;
		if (d == 4) {
			bd = mezcla(borde, 0xFFFFFFFF, 0.5F);
		}
		if (d == 3) {
			g.fill(x - 1, y, x + w + 1, y + h, 0x30000000 | bd & 0xFFFFFF);
			g.fill(x, y - 1, x + w, y + h + 1, 0x30000000 | bd & 0xFFFFFF);
		}
		MesaDibujo.caja(g, x, y, w, h, bd);
		MesaDibujo.caja(g, x + 1, y + 1, w - 2, h - 2, fondo);
		if (d == 2 && w > 4 && h > 4) {
			g.fill(x + 2, y + 1, x + w - 2, y + 2, 0x40FFFFFF);
			g.fill(x + 1, y + 2, x + 2, y + h - 2, 0x40FFFFFF);
			g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, 0x66000000);
			g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, 0x66000000);
		} else if (d == 5 && w > 6 && h > 6) {
			for (int i = 2; i < w - 2; i += 4) {
				g.fill(x + i, y, x + Math.min(i + 2, w - 2), y + 1, 0xFFFFFFFF);
				g.fill(x + i, y + h - 1, x + Math.min(i + 2, w - 2), y + h, 0xFFFFFFFF);
			}
			for (int j = 2; j < h - 2; j += 4) {
				g.fill(x, y + j, x + 1, y + Math.min(j + 2, h - 2), 0xFFFFFFFF);
				g.fill(x + w - 1, y + j, x + w, y + Math.min(j + 2, h - 2), 0xFFFFFFFF);
			}
		}
	}
}
