package fabisafio.cliente.pool;

import fabisafio.pool.PoolMedidas;
import fabisafio.pool.PoolRed;
import org.joml.Quaternionf;

/** Lo que el cliente sabe de una mesa: las bolas llegan 20 veces por segundo y aquí se suavizan, giran y se hunden. */
final class MesaCli {
	static final int N = PoolMedidas.N;
	static final long HUNDIR_MS = 420L;
	private static final float TRAMO_MS = 55.0F;

	final float[] ox = new float[N];
	final float[] oz = new float[N];
	final float[] nx = new float[N];
	final float[] nz = new float[N];
	/** Donde se dibuja cada bola ahora. */
	final float[] dx = new float[N];
	final float[] dz = new float[N];
	final Quaternionf[] giro = new Quaternionf[N];
	final long[] hunde = new long[N];
	final float[] hx = new float[N];
	final float[] hz = new float[N];
	final float[] tx = new float[N];
	final float[] tz = new float[N];
	int vivas = 0xFFFF;
	boolean mov;
	boolean datos;
	long tIni;
	long tRecv;
	long golpeT;
	float golpeAim;
	float golpeF;
	private long ultimo = -1L;

	MesaCli() {
		for (int i = 0; i < N; i++) {
			giro[i] = new Quaternionf();
		}
	}

	boolean viva(int i) {
		return (vivas & (1 << i)) != 0;
	}

	/** Pone las bolas de golpe (sin animación). */
	void poner(float[] x, float[] z, int v) {
		for (int i = 0; i < N; i++) {
			ox[i] = nx[i] = dx[i] = x[i];
			oz[i] = nz[i] = dz[i] = z[i];
			hunde[i] = 0L;
		}
		vivas = v;
		datos = true;
	}

	void recibir(PoolRed.BolasS2C p, long ahora) {
		tRecv = ahora;
		mov = p.mov();
		if (!datos) {
			poner(p.x(), p.z(), p.vivas());
		} else {
			for (int i = 0; i < N; i++) {
				boolean antes = viva(i);
				boolean ahoraViva = (p.vivas() & (1 << i)) != 0;
				if (antes && !ahoraViva) {
					hunde[i] = ahora;
					hx[i] = dx[i];
					hz[i] = dz[i];
					double mejor = 1.0e9;
					for (double[] t : PoolMedidas.TRONERAS) {
						double d = (t[0] - dx[i]) * (t[0] - dx[i]) + (t[1] - dz[i]) * (t[1] - dz[i]);
						if (d < mejor) {
							mejor = d;
							tx[i] = (float) t[0];
							tz[i] = (float) t[1];
						}
					}
				} else if (!antes && ahoraViva) {
					hunde[i] = 0L;
					dx[i] = p.x()[i];
					dz[i] = p.z()[i];
				}
				ox[i] = dx[i];
				oz[i] = dz[i];
				nx[i] = p.x()[i];
				nz[i] = p.z()[i];
				float sx = nx[i] - ox[i];
				float sz = nz[i] - oz[i];
				if (sx * sx + sz * sz > 0.25F) {
					ox[i] = nx[i];
					oz[i] = nz[i];
				}
			}
			vivas = p.vivas();
			tIni = ahora;
		}
		if (p.fuerza() > 0.0F) {
			golpeT = ahora;
			golpeAim = p.aim();
			golpeF = p.fuerza();
		}
	}

	/** Avanza la animación hasta {@code ahora} (una vez por cuadro). */
	void actualizar(long ahora) {
		if (ahora == ultimo) {
			return;
		}
		ultimo = ahora;
		float t = Math.max(0.0F, Math.min(1.0F, (ahora - tIni) / TRAMO_MS));
		for (int i = 0; i < N; i++) {
			if (!viva(i)) {
				continue;
			}
			float x = ox[i] + (nx[i] - ox[i]) * t;
			float z = oz[i] + (nz[i] - oz[i]) * t;
			float mx = x - dx[i];
			float mz = z - dz[i];
			float d = (float) Math.sqrt(mx * mx + mz * mz);
			if (d > 1.0e-5F && d < 0.4F) {
				float ang = d / (float) PoolMedidas.R;
				Quaternionf q = new Quaternionf().rotateAxis(ang, mz / d, 0.0F, -mx / d);
				q.mul(giro[i], giro[i]);
				giro[i].normalize();
			}
			dx[i] = x;
			dz[i] = z;
		}
	}

	/** Si el cliente quedó sin paquetes un rato, la verdad está en el bloque (lo que llega al cargar el chunk). */
	boolean fresca(long ahora) {
		return datos && ahora - tRecv < 90000L;
	}
}
