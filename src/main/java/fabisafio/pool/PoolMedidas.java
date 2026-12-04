package fabisafio.pool;

/** Las medidas de la mesa de pool, en bloques. El origen es el centro de la mesa; x va a lo largo y z a lo ancho. */
public final class PoolMedidas {
	public static final int N = 16;
	/** El paño de juego (lo de adentro de las bandas). */
	public static final double LARGO = 3.2;
	public static final double ANCHO = 1.6;
	public static final double HL = LARGO / 2.0;
	public static final double HW = ANCHO / 2.0;
	public static final double R = 0.07;
	/** Alturas dentro del bloque: el paño, el borde de madera y lo que sobresale la banda. */
	public static final double Y_PANO = 0.75;
	public static final double Y_RIEL = 0.90;
	public static final double ALTO_BANDA = 0.085;
	/** Las seis troneras: x, z y radio de captura. */
	public static final double[][] TRONERAS = {
		{-HL, -HW, 0.17}, {HL, -HW, 0.17}, {-HL, HW, 0.17}, {HL, HW, 0.17}, {0.0, -HW - 0.04, 0.16}, {0.0, HW + 0.04, 0.16}
	};

	private PoolMedidas() {
	}

	/** 0 blanca, 1 lisa, 2 rayada, 3 negra (la bola número i). */
	public static int tipo(int i) {
		return i == 0 ? 0 : i < 8 ? 1 : i == 8 ? 3 : 2;
	}

	/** Color de la ruleta de la bola (0 a 6), o -1 para la blanca y la negra. */
	public static int color(int i) {
		return i == 0 || i == 8 ? -1 : i < 8 ? i - 1 : i - 9;
	}
}
