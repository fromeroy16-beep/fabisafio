package fabisafio.montana;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.zip.GZIPInputStream;

/** La montaña del spawn ya calculada (la misma del boceto aprobado). Solo lectura; no usa nada del juego. */
public final class MontanaDatos {
	public final int n, y0, yMax, cima, sx, sy;
	/** Un byte por bloque, ordenado [x][z][y]; 0 = aire. */
	public final byte[] celdas;
	/** {x, y en medios bloques, z}, con y relativo al suelo de la montaña. */
	public final int[][] losas, cercos, faroles;

	private MontanaDatos(int n, int y0, int yMax, int cima, byte[] celdas, int[][] losas, int[][] cercos, int[][] faroles) {
		this.n = n;
		this.y0 = y0;
		this.yMax = yMax;
		this.cima = cima;
		this.sx = 2 * n + 1;
		this.sy = yMax - y0 + 1;
		this.celdas = celdas;
		this.losas = losas;
		this.cercos = cercos;
		this.faroles = faroles;
	}

	private static volatile MontanaDatos instancia;

	public static MontanaDatos get() {
		MontanaDatos d = instancia;
		if (d == null) {
			synchronized (MontanaDatos.class) {
				d = instancia;
				if (d == null) {
					try (InputStream in = MontanaDatos.class.getResourceAsStream("/montana.bin")) {
						if (in == null) {
							throw new IOException("falta montana.bin");
						}
						d = leer(new BufferedInputStream(in, 1 << 16));
					} catch (IOException e) {
						throw new UncheckedIOException(e);
					}
					instancia = d;
				}
			}
		}
		return d;
	}

	public static MontanaDatos leer(InputStream crudo) throws IOException {
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(crudo, 1 << 16))) {
			byte[] magia = new byte[4];
			in.readFully(magia);
			if (magia[0] != 'M' || magia[1] != 'O' || magia[2] != 'N' || magia[3] != 'T' || in.readUnsignedByte() != 1) {
				throw new IOException("montana.bin no es válido");
			}
			int n = in.readShort(), y0 = in.readShort(), yMax = in.readShort(), cima = in.readShort();
			int largo = in.readInt();
			int sx = 2 * n + 1, sy = yMax - y0 + 1;
			if (largo != sx * sx * sy) {
				throw new IOException("montana.bin con tamaño raro");
			}
			byte[] celdas = new byte[largo];
			in.readFully(celdas);
			int[][] losas = lista(in), cercos = lista(in), faroles = lista(in);
			return new MontanaDatos(n, y0, yMax, cima, celdas, losas, cercos, faroles);
		}
	}

	private static int[][] lista(DataInputStream in) throws IOException {
		int k = in.readInt();
		int[][] l = new int[k][];
		for (int i = 0; i < k; i++) {
			l[i] = new int[] {in.readShort(), in.readShort(), in.readShort()};
		}
		return l;
	}

	/** Bloque del boceto en (x, y, z) relativos al centro y al suelo; 0 si cae fuera. */
	public int celda(int x, int y, int z) {
		if (x < -n || x > n || z < -n || z > n || y < y0 || y > yMax) {
			return 0;
		}
		return celdas[((x + n) * sx + (z + n)) * sy + (y - y0)] & 0xFF;
	}

	/** y en medios bloques → el bloque de arriba (los .5 quedan sobre la losa). */
	public static int bloqueY(int y2) {
		return Math.floorDiv(y2 + 1, 2);
	}
}
