package fabisafio.cliente.pool;

import fabisafio.pool.PoolBloque;
import fabisafio.pool.PoolMedidas;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** La cámara del pool: detrás de la blanca para tirar, o girando alrededor de la mesa para mirar. */
public final class PoolCamara {
	public static final int NADA = 0;
	public static final int TIRO = 1;
	public static final int LIBRE = 2;
	private static final double ALTO_BOLA = PoolMedidas.Y_PANO + PoolMedidas.R;

	static float aim;
	static float tilt = 0.25F;
	static float carga;
	static boolean fino;
	private static int modo;
	private static boolean hayAim;
	private static float orbYaw;
	private static float orbPitch = 48.0F;
	private static float orbDist = 3.1F;
	// la transición entre una vista y otra
	private static final double[] desde = new double[5];
	private static final double[] ult = new double[5];
	private static boolean tieneUlt;
	private static boolean fundir;
	private static long fundirT;

	private PoolCamara() {
	}

	public static boolean activo() {
		return modo != NADA;
	}

	static int modo() {
		return modo;
	}

	static void entrar(BlockPos p) {
		if (modo != NADA) {
			return;
		}
		MinecraftClient c = MinecraftClient.getInstance();
		if (c.player != null) {
			orbYaw = c.player.getYaw();
		}
		tieneUlt = false;
		carga = 0.0F;
		modo = PoolCliente.puedeTirar() ? TIRO : LIBRE;
		fundir = false;
		empezarFundido();
		if (modo == TIRO) {
			apuntarSiHaceFalta();
		}
	}

	static void salir() {
		modo = NADA;
		carga = 0.0F;
		tieneUlt = false;
		fundir = false;
	}

	static void modoTiro() {
		if (modo == TIRO || modo == NADA) {
			return;
		}
		modo = TIRO;
		carga = 0.0F;
		apuntarSiHaceFalta();
		empezarFundido();
	}

	static void modoLibre() {
		if (modo == LIBRE || modo == NADA) {
			return;
		}
		if (tieneUlt) {
			orbYaw = (float) ult[3];
		}
		modo = LIBRE;
		carga = 0.0F;
		empezarFundido();
	}

	private static void empezarFundido() {
		fundir = tieneUlt;
		if (tieneUlt) {
			System.arraycopy(ult, 0, desde, 0, 5);
		}
		fundirT = System.nanoTime();
	}

	/** La primera vez apunta hacia las bolas del fondo; después se queda donde estaba. */
	private static void apuntarSiHaceFalta() {
		MesaCli m = PoolCliente.pos == null ? null : PoolCliente.MESAS.get(PoolCliente.pos);
		if (m == null) {
			return;
		}
		if (!hayAim) {
			float sx = 0.0F;
			float sz = 0.0F;
			int n = 0;
			for (int i = 1; i < MesaCli.N; i++) {
				if (m.viva(i)) {
					sx += m.nx[i];
					sz += m.nz[i];
					n++;
				}
			}
			if (n > 0) {
				aim = (float) Math.atan2(sz / n - m.nz[0], sx / n - m.nx[0]);
				hayAim = true;
			}
		}
	}

	public static void mouse(double dyaw, double dpitch) {
		girar(dyaw, dpitch);
	}

	public static void rueda(double v) {
		zoom(v);
	}

	/** Esc: salir de la mesa (otro Esc abre el menú). */
	public static void salirPorEsc() {
		salir();
	}

	static void girar(double dyaw, double dpitch) {
		if (modo == TIRO) {
			double k = fino ? 0.07 : 0.3;
			aim += (float) Math.toRadians(dyaw * k);
			aim = (float) MathHelper.wrapDegrees(Math.toDegrees(aim)) * (float) (Math.PI / 180.0);
			tilt = MathHelper.clamp(tilt + (float) dpitch * 0.0042F, 0.0F, 1.0F);
		} else if (modo == LIBRE) {
			orbYaw += (float) dyaw;
			orbPitch = MathHelper.clamp(orbPitch + (float) dpitch, 12.0F, 86.0F);
		}
	}

	static void zoom(double v) {
		if (modo == LIBRE) {
			orbDist = MathHelper.clamp(orbDist - (float) v * 0.35F, 1.4F, 7.0F);
		} else if (modo == TIRO) {
			tilt = MathHelper.clamp(tilt - (float) v * 0.06F, 0.0F, 1.0F);
		}
	}

	static void cargar(float d) {
		carga = Math.min(1.0F, carga + d);
	}

	/**
	 * La pose de la cámara de este cuadro (x, y, z, yaw, pitch en grados), o null si no se puede calcular.
	 * Recibe la pose normal de Minecraft para arrancar la transición desde ahí la primera vez.
	 */
	public static double[] poseDe(double vx, double vy, double vz, double vyaw, double vpitch) {
		return pose(vx, vy, vz, vyaw, vpitch);
	}

	static double[] pose(double vx, double vy, double vz, double vyaw, double vpitch) {
		MinecraftClient c = MinecraftClient.getInstance();
		ClientWorld w = c.world;
		BlockPos p = PoolCliente.pos;
		if (w == null || p == null || modo == NADA) {
			return null;
		}
		BlockState s = w.getBlockState(p);
		if (!(s.getBlock() instanceof PoolBloque)) {
			return null;
		}
		if (!tieneUlt) {
			ult[0] = vx;
			ult[1] = vy;
			ult[2] = vz;
			ult[3] = vyaw;
			ult[4] = vpitch;
			System.arraycopy(ult, 0, desde, 0, 5);
			tieneUlt = true;
			fundir = true;
			fundirT = System.nanoTime();
		}
		double[] meta = modo == TIRO ? metaTiro(p, s) : metaLibre(p, s);
		if (meta == null) {
			return null;
		}
		double[] r = meta;
		if (fundir) {
			double t = (System.nanoTime() - fundirT) / 1.0e9 / 0.5;
			if (t >= 1.0) {
				fundir = false;
			} else {
				double e = t * t * (3.0 - 2.0 * t);
				r = new double[5];
				for (int i = 0; i < 3; i++) {
					r[i] = desde[i] + (meta[i] - desde[i]) * e;
				}
				r[3] = desde[3] + MathHelper.wrapDegrees(meta[3] - desde[3]) * e;
				r[4] = desde[4] + (meta[4] - desde[4]) * e;
			}
		}
		System.arraycopy(r, 0, ult, 0, 5);
		return r;
	}

	private static double[] metaTiro(BlockPos p, BlockState s) {
		MesaCli m = PoolCliente.MESAS.get(p);
		float bx = m == null || !m.datos ? 0.0F : m.dx[0];
		float bz = m == null || !m.datos ? 0.0F : m.dz[0];
		double ca = Math.cos(aim);
		double sa = Math.sin(aim);
		double alto = PoolMedidas.Y_PANO + 0.26 + tilt * 0.62;
		double atras = 0.95;
		Vec3d cam = PoolBloque.mundo(p, s, bx - ca * atras, alto, bz - sa * atras);
		Vec3d mira = PoolBloque.mundo(p, s, bx + ca * 0.9, ALTO_BOLA, bz + sa * 0.9);
		return aMirar(cam, mira);
	}

	private static double[] metaLibre(BlockPos p, BlockState s) {
		Vec3d centro = PoolBloque.mundo(p, s, 0.0, PoolMedidas.Y_PANO, 0.0);
		double yaw = Math.toRadians(orbYaw);
		double pitch = Math.toRadians(orbPitch);
		double h = Math.cos(pitch) * orbDist;
		double x = centro.x + Math.sin(yaw) * h;
		double z = centro.z - Math.cos(yaw) * h;
		double y = centro.y + Math.sin(pitch) * orbDist;
		return new double[] {x, y, z, orbYaw, orbPitch};
	}

	private static double[] aMirar(Vec3d cam, Vec3d mira) {
		double dx = mira.x - cam.x;
		double dy = mira.y - cam.y;
		double dz = mira.z - cam.z;
		double yaw = Math.toDegrees(Math.atan2(-dx, dz));
		double pitch = Math.toDegrees(Math.atan2(-dy, Math.sqrt(dx * dx + dz * dz)));
		return new double[] {cam.x, cam.y, cam.z, yaw, pitch};
	}
}
