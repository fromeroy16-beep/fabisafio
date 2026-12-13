package fabisafio.cliente.cine;

import fabisafio.cliente.bomba.NukeCliente;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

/**
 * Las cinemáticas desde afuera de los momentos con búnker: la cámara sale del jugador unos 10 s (21 s la bomba), con franjas negras
 * de cine y fundidos, y muestra el efecto real del mundo. 0 = bomba nuclear (una sola toma, la del bombardero), 1 = supernova,
 * 2 = agujeros negros. Mientras dura, el servidor deja inmunes a todos.
 */
public final class CineExterior {
	private static int tipo = -1;
	private static long t0;
	private static Vec3d T = Vec3d.ZERO, S = Vec3d.ZERO, H1 = Vec3d.ZERO, H2 = Vec3d.ZERO;
	private static float radio = 4.0F;
	private static final float SALIDA = 0.8F;

	private CineExterior() {
	}

	public static void empezar(int t, String texto) {
		double[] v;
		try {
			String[] p = texto.split(",");
			v = new double[p.length];
			for (int i = 0; i < p.length; i++) {
				v[i] = Double.parseDouble(p[i]);
			}
		} catch (RuntimeException e) {
			return;
		}
		if (v.length < 6) {
			return;
		}
		T = new Vec3d(v[0], v[1], v[2]);
		if (t == 0) {
			NukeCliente.empezar(v);
		} else if (t == 1) {
			S = new Vec3d(v[3], v[4], v[5]);
		} else if (t == 2 && v.length >= 10) {
			H1 = new Vec3d(v[3], v[4], v[5]);
			H2 = new Vec3d(v[6], v[7], v[8]);
			radio = (float) Math.max(1.0, v[9]);
		} else {
			return;
		}
		tipo = t;
		t0 = System.nanoTime();
	}

	public static void limpiar() {
		tipo = -1;
		NukeCliente.limpiar();
	}

	private static float duracion() {
		return tipo == 0 ? NukeCliente.FIN : 10.0F;
	}

	private static float tiempo() {
		return (System.nanoTime() - t0) / 1.0E9F;
	}

	public static boolean activa() {
		if (tipo < 0) {
			return false;
		}
		if (tiempo() > duracion() + SALIDA) {
			tipo = -1;
			return false;
		}
		return true;
	}

	/** La cámara se mueve sola solo mientras dura la toma (no en el negro final). */
	private static boolean conCamara() {
		return activa() && tiempo() <= duracion();
	}

	private static float ease(float x) {
		x = Math.max(0.0F, Math.min(1.0F, x));
		return x * x * (3 - 2 * x);
	}

	private static Vec3d lerp(Vec3d a, Vec3d b, float t) {
		return a.add(b.subtract(a).multiply(t));
	}

	/** x, y, z, yaw, pitch de la cámara; null si no hay cinemática. */
	public static double[] pose() {
		if (!conCamara()) {
			return null;
		}
		float k = Math.min(tiempo(), duracion());
		Vec3d pos, mira;
		float sacude = 0.0F;
		if (tipo == 0) {
			Vec3d[] c = NukeCliente.camara(k);
			pos = c[0];
			mira = c[1];
			sacude = NukeCliente.temblor(k);
		} else if (tipo == 1) {
			Vec3d[] c = supernova(k);
			pos = c[0];
			mira = c[1];
			sacude = k > 5.6F && k < 8.2F ? 0.3F * Math.max(0, 1 - (k - 5.6F) / 2.6F) : 0.0F;
		} else {
			Vec3d[] c = agujeros(k);
			pos = c[0];
			mira = c[1];
		}
		Vec3d dir = mira.subtract(pos);
		if (sacude > 0.0F) {
			// solo hacia los lados de la pantalla
			Vec3d lado = new Vec3d(-dir.z, 0, dir.x).normalize();
			double t = System.nanoTime() / 1.0E9;
			pos = pos.add(lado.multiply(Math.sin(t * 46) * sacude * 0.7 + (Math.random() - 0.5) * sacude * 0.5));
		}
		double l = Math.max(1e-6, dir.length());
		double yaw = Math.toDegrees(Math.atan2(-dir.x, dir.z));
		double pitch = Math.toDegrees(-Math.asin(dir.y / l));
		return new double[] {pos.x, pos.y, pos.z, yaw, pitch};
	}

	private static Vec3d[] tramo(float k, float a, float b, Vec3d p0, Vec3d p1, Vec3d m0, Vec3d m1) {
		float u = ease((k - a) / (b - a));
		return new Vec3d[] {lerp(p0, p1, u), lerp(m0, m1, u)};
	}

	/** La estrella, la cuenta atrás, la explosión y la onda llegando al búnker. */
	private static Vec3d[] supernova(float k) {
		Vec3d h = new Vec3d(S.x - T.x, 0, S.z - T.z).normalize(), d = new Vec3d(h.z, 0, -h.x), up = new Vec3d(0, 1, 0);
		Vec3d dirTS = S.subtract(T).normalize();
		if (k < 3.0F) {
			return tramo(k, 0, 3, T.add(h.multiply(-20)).add(d.multiply(10)).add(up.multiply(8)), T.add(h.multiply(-14)).add(d.multiply(6)).add(up.multiply(10)),
				T.add(up.multiply(2)), S);
		}
		if (k < 5.6F) {
			return tramo(k, 3, 5.6F, S.subtract(dirTS.multiply(120)).add(up.multiply(10)).add(d.multiply(15)),
				S.subtract(dirTS.multiply(108)).add(up.multiply(12)).add(d.multiply(15)), S, S);
		}
		if (k < 8.2F) {
			Vec3d m = lerp(T, S, 0.6F);
			return tramo(k, 5.6F, 8.2F, T.add(h.multiply(-60)).add(d.multiply(30)).add(up.multiply(25)),
				T.add(h.multiply(-75)).add(d.multiply(40)).add(up.multiply(35)), m.add(up.multiply(10)), m.add(up.multiply(20)));
		}
		return tramo(k, 8.2F, 10, T.add(up.multiply(4)).add(d.multiply(4)), T.add(up.multiply(4.5)).add(d.multiply(5)).add(h.multiply(-2)), S,
			S.add(up.multiply(10)));
	}

	/** Órbita alrededor del agujero, travelling hacia el segundo y el búnker con los agujeros en el cielo. */
	private static Vec3d[] agujeros(float k) {
		Vec3d up = new Vec3d(0, 1, 0);
		if (k < 3.4F) {
			float u = ease(k / 3.4F);
			double a = 0.6 + u * 1.6, r = radio * 5 + 12;
			return new Vec3d[] {H1.add(Math.cos(a) * r, 4 - u * 3, Math.sin(a) * r), H1};
		}
		if (k < 7.0F) {
			Vec3d dir = H2.subtract(H1);
			Vec3d n = dir.lengthSquared() < 1 ? new Vec3d(1, 0, 0) : dir.normalize(), lado = new Vec3d(-n.z, 0, n.x);
			return tramo(k, 3.4F, 7, H1.add(dir.multiply(0.35)).add(up.multiply(6)).add(lado.multiply(8)),
				H2.subtract(n.multiply(radio * 7 + 10)).add(up.multiply(4)), H2, H2);
		}
		Vec3d lejos = new Vec3d(T.x - H1.x, 0, T.z - H1.z);
		lejos = lejos.lengthSquared() < 1 ? new Vec3d(0, 0, 1) : lejos.normalize();
		Vec3d m = lerp(H1, H2, 0.5F);
		return tramo(k, 7, 10, T.add(lejos.multiply(30)).add(up.multiply(14)), T.add(lejos.multiply(24)).add(up.multiply(16)), H1, m);
	}

	/** Franjas de cine, fundidos y destellos, encima de todo. */
	public static void dibujar(DrawContext ctx) {
		if (!activa()) {
			return;
		}
		int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
		float k = tiempo(), dur = duracion();
		int f = Math.round(h * 0.11F);
		ctx.fill(0, 0, w, f, 0xFF000000);
		ctx.fill(0, h - f, w, h, 0xFF000000);
		float blanco = 0.0F;
		if (tipo == 0) {
			blanco = NukeCliente.blanco(Math.min(k, dur));
			float sac = NukeCliente.temblor(Math.min(k, dur));
			if (sac > 0.2F) {
				int a = Math.round(Math.min(1, sac * 0.12F) * 140);
				// borde naranjo de calor
				ctx.fillGradient(0, f, w, f + h / 5, a << 24 | 0xFF6A1A, 0x00FF6A1A);
				ctx.fillGradient(0, h - f - h / 5, w, h - f, 0x00FF6A1A, a << 24 | 0xFF6A1A);
			}
		} else if (tipo == 1) {
			blanco = k >= 5.6F && k < 6.4F ? 1 - (k - 5.6F) / 0.8F : k > 9.2F && k <= dur ? (k - 9.2F) / 0.8F : 0;
		}
		float negro = k < 0.5F ? 1 - k / 0.5F : k > dur - 0.6F ? Math.min(1, (k - dur + 0.6F) / 0.6F) : 0;
		if (k > dur) {
			negro = 1 - (k - dur) / SALIDA;
		}
		if (blanco > negro && k <= dur) {
			ctx.fill(0, 0, w, h, Math.round(Math.min(1, blanco) * 255) << 24 | 0xFFFFFF);
		} else if (negro > 0.0F) {
			ctx.fill(0, 0, w, h, Math.round(Math.min(1, negro) * 255) << 24);
		}
	}

	/** Al salir del mundo. */
	public static void alSalir() {
		limpiar();
	}

	/** El HUD (barra, corazones, mira) se esconde mientras dura. */
	public static boolean sinHud() {
		return activa();
	}

	static MinecraftClient mc() {
		return MinecraftClient.getInstance();
	}
}
