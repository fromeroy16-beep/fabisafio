package fabisafio.pool;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** La física de las 16 bolas en el plano de la mesa: choques, bandas, roce y troneras. Solo la corre el servidor. */
final class PoolFisica {
	private static final int N = PoolMedidas.N;
	private static final double R = PoolMedidas.R;
	private static final double HL = PoolMedidas.HL;
	private static final double HW = PoolMedidas.HW;
	private static final int PASOS = 8;
	private static final double DT = 0.05 / PASOS;
	private static final double ROCE_EXP = 0.9;
	private static final double ROCE_LINEAL = 0.22;
	private static final double PARADA = 0.03;
	private static final double REBOTE_BANDA = 0.88;
	private static final double REBOTE_BOLA = 0.96;
	static final double V_MIN = 0.8;
	static final double V_MAX = 9.0;

	final double[] x = new double[N];
	final double[] z = new double[N];
	final double[] vx = new double[N];
	final double[] vz = new double[N];
	final boolean[] viva = new boolean[N];
	boolean mov;
	/** La primera bola que tocó la blanca en este tiro (-1 si no tocó ninguna). */
	int primerContacto = -1;
	final List<Integer> embocadas = new ArrayList<>();
	/** Sonidos del tiro: {tipo (0 bola, 1 banda, 2 tronera), x, z, fuerza 0 a 1}. */
	final List<double[]> eventos = new ArrayList<>();

	/** Arma el triángulo y deja la blanca en su punto de salida. */
	void colocar() {
		ThreadLocalRandom r = ThreadLocalRandom.current();
		for (int i = 0; i < N; i++) {
			viva[i] = true;
			vx[i] = 0.0;
			vz[i] = 0.0;
		}
		x[0] = -HL / 2.0;
		z[0] = 0.0;
		int[] numeros = new int[14];
		int k = 0;
		for (int i = 1; i < N; i++) {
			if (i != 8) {
				numeros[k++] = i;
			}
		}
		// el 8 va al centro y las dos esquinas de atrás son una lisa y una rayada
		do {
			for (int i = numeros.length - 1; i > 0; i--) {
				int j = r.nextInt(i + 1);
				int t = numeros[i];
				numeros[i] = numeros[j];
				numeros[j] = t;
			}
		} while (PoolMedidas.tipo(numeros[9]) == PoolMedidas.tipo(numeros[13]));
		double dx = R * Math.sqrt(3.0) + 0.002;
		double dz = 2.0 * R + 0.002;
		int pos = 0;
		int n = 0;
		for (int fila = 0; fila < 5; fila++) {
			for (int j = 0; j <= fila; j++) {
				int bola = pos == 4 ? 8 : numeros[n++];
				x[bola] = HL / 2.0 + fila * dx;
				z[bola] = (j - fila / 2.0) * dz;
				pos++;
			}
		}
		mov = false;
		primerContacto = -1;
		embocadas.clear();
		eventos.clear();
	}

	/** La blanca vuelve a su punto de salida (corriéndose si hay alguna bola encima). */
	void reponerBlanca() {
		viva[0] = true;
		vx[0] = 0.0;
		vz[0] = 0.0;
		x[0] = -HL / 2.0;
		z[0] = 0.0;
		for (int intento = 0; intento < 40; intento++) {
			boolean libre = true;
			for (int i = 1; i < N; i++) {
				if (viva[i] && Math.hypot(x[i] - x[0], z[i] - z[0]) < 2.0 * R + 0.005) {
					libre = false;
					break;
				}
			}
			if (libre) {
				return;
			}
			x[0] -= 2.0 * R + 0.01;
			if (x[0] < -HL + R) {
				x[0] = -HL / 2.0;
				z[0] += 2.0 * R + 0.01;
			}
		}
	}

	void cargar(float[] bx, float[] bz, int vivas) {
		for (int i = 0; i < N; i++) {
			x[i] = bx[i];
			z[i] = bz[i];
			vx[i] = 0.0;
			vz[i] = 0.0;
			viva[i] = (vivas & (1 << i)) != 0;
		}
		mov = false;
	}

	/** Le pega a la blanca hacia el ángulo {@code aim} (en la mesa) con fuerza de 0 a 1. */
	void lanzar(double aim, double fuerza) {
		double f = Math.max(0.0, Math.min(1.0, fuerza));
		double v = V_MIN + (V_MAX - V_MIN) * f;
		vx[0] = Math.cos(aim) * v;
		vz[0] = Math.sin(aim) * v;
		mov = true;
		primerContacto = -1;
		embocadas.clear();
		eventos.clear();
	}

	/** Un tick del juego (0,05 s), en varios pasos chicos para que ninguna bola atraviese a otra. */
	void tick() {
		for (int p = 0; p < PASOS; p++) {
			paso();
		}
		boolean alguna = false;
		for (int i = 0; i < N; i++) {
			if (viva[i] && (vx[i] != 0.0 || vz[i] != 0.0)) {
				alguna = true;
				break;
			}
		}
		mov = alguna;
	}

	private void paso() {
		for (int i = 0; i < N; i++) {
			if (!viva[i]) {
				continue;
			}
			x[i] += vx[i] * DT;
			z[i] += vz[i] * DT;
			if (tronera(i)) {
				continue;
			}
			double sp = Math.hypot(vx[i], vz[i]);
			if (sp > 0.0) {
				double ns = Math.max(0.0, sp * Math.exp(-ROCE_EXP * DT) - ROCE_LINEAL * DT);
				if (ns < PARADA) {
					vx[i] = 0.0;
					vz[i] = 0.0;
				} else {
					double f = ns / sp;
					vx[i] *= f;
					vz[i] *= f;
				}
			}
			if (x[i] < -HL + R) {
				x[i] = -HL + R;
				banda(i, Math.abs(vx[i]));
				vx[i] = Math.abs(vx[i]) * REBOTE_BANDA;
			} else if (x[i] > HL - R) {
				x[i] = HL - R;
				banda(i, Math.abs(vx[i]));
				vx[i] = -Math.abs(vx[i]) * REBOTE_BANDA;
			}
			if (z[i] < -HW + R) {
				z[i] = -HW + R;
				banda(i, Math.abs(vz[i]));
				vz[i] = Math.abs(vz[i]) * REBOTE_BANDA;
			} else if (z[i] > HW - R) {
				z[i] = HW - R;
				banda(i, Math.abs(vz[i]));
				vz[i] = -Math.abs(vz[i]) * REBOTE_BANDA;
			}
		}
		for (int i = 0; i < N; i++) {
			if (!viva[i]) {
				continue;
			}
			for (int j = i + 1; j < N; j++) {
				if (viva[j]) {
					choque(i, j);
				}
			}
		}
	}

	private boolean tronera(int i) {
		for (double[] t : PoolMedidas.TRONERAS) {
			if (Math.hypot(x[i] - t[0], z[i] - t[1]) < t[2]) {
				viva[i] = false;
				vx[i] = 0.0;
				vz[i] = 0.0;
				x[i] = t[0];
				z[i] = t[1];
				embocadas.add(i);
				eventos.add(new double[] {2.0, t[0], t[1], 1.0});
				return true;
			}
		}
		return false;
	}

	private void banda(int i, double v) {
		if (v > 0.3) {
			eventos.add(new double[] {1.0, x[i], z[i], Math.min(1.0, v / 5.0)});
		}
	}

	private void choque(int i, int j) {
		double dx = x[j] - x[i];
		double dz = z[j] - z[i];
		double d = Math.hypot(dx, dz);
		if (d >= 2.0 * R || d < 1.0E-6) {
			return;
		}
		dx /= d;
		dz /= d;
		double o = (2.0 * R - d) / 2.0;
		x[i] -= dx * o;
		z[i] -= dz * o;
		x[j] += dx * o;
		z[j] += dz * o;
		double rv = (vx[j] - vx[i]) * dx + (vz[j] - vz[i]) * dz;
		if (rv >= 0.0) {
			return;
		}
		double im = -rv * (1.0 + REBOTE_BOLA) / 2.0;
		vx[i] -= im * dx;
		vz[i] -= im * dz;
		vx[j] += im * dx;
		vz[j] += im * dz;
		if ((i == 0 || j == 0) && primerContacto < 0) {
			primerContacto = i == 0 ? j : i;
		}
		if (-rv > 0.25) {
			eventos.add(new double[] {0.0, (x[i] + x[j]) / 2.0, (z[i] + z[j]) / 2.0, Math.min(1.0, -rv / 5.0)});
		}
	}
}
