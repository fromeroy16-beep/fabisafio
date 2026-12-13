package fabisafio.cliente.bomba;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * La Bomba nuclear en el cliente: el bombardero (tipo Canberra) con su bahía de bombas, Little Boy cayendo, el destello lento, la
 * bola de fuego, el hongo de humo suave, el anillo de condensación, la onda, brasas y escombros, y la radiación (contador Geiger).
 * Los tiempos son los del boceto aprobado; la cámara de la cinemática ({@link fabisafio.cliente.cine.CineExterior}) usa estas
 * mismas poses. Todo se dibuja a partir de dos puntos que manda el servidor: el techo del búnker y el lugar del impacto.
 */
public final class NukeCliente {
	public static final float REL = 2.2F, IMP = 7.0F, FIN = 21.0F;
	private static final float VEL = 55.0F, ALT = 230.0F, NX = 0.0F, NZ = -150.0F, PERSISTE = 40.0F;
	private static final Identifier HUMO = Identifier.of("fabisafio", "textures/misc/humo_suave.png");

	private static boolean activo;
	private static long t0;
	private static Vec3d B = Vec3d.ZERO, I = Vec3d.ZERO;
	private static Vector3f s = new Vector3f(0, 0, 1), d = new Vector3f(1, 0, 0);
	private static double k = 1.0;
	private static final boolean[] sonado = new boolean[6];
	private static long geigerHasta = -1L;
	private static long sirenaProxima = 0L;

	private static final Malla AVION = avion(), BOMBA = bomba(), PUERTA = puerta();

	private NukeCliente() {
	}

	// ---------- estado ----------

	/** "bx,by,bz,ix,iy,iz": el techo del búnker y el impacto. */
	public static void empezar(double[] v) {
		B = new Vec3d(v[0], v[1], v[2]);
		I = new Vec3d(v[3], v[4], v[5]);
		double hx = B.x - I.x, hz = B.z - I.z, l = Math.max(1.0, Math.sqrt(hx * hx + hz * hz));
		s = new Vector3f((float) (hx / l), 0, (float) (hz / l));
		d = new Vector3f(s.z, 0, -s.x);
		k = l / 150.0;
		t0 = System.nanoTime();
		activo = true;
		java.util.Arrays.fill(sonado, false);
	}

	public static void limpiar() {
		activo = false;
		geigerHasta = -1L;
	}

	public static boolean activo() {
		return activo;
	}

	public static float tiempo() {
		return activo ? (System.nanoTime() - t0) / 1.0E9F : -1.0F;
	}

	private static float ease(float x) {
		x = Math.max(0.0F, Math.min(1.0F, x));
		return x * x * (3 - 2 * x);
	}

	// ---------- del boceto al mundo ----------

	/** Un punto del boceto (x a lo largo del vuelo, y altura, z hacia el búnker; el impacto en (0, 0, -150)) en el mundo. */
	static Vec3d W(double xs, double ys, double zs) {
		return I.add(d.x * xs * k + s.x * (zs - NZ) * k, ys * k, d.z * xs * k + s.z * (zs - NZ) * k);
	}

	/** Un desplazamiento en bloques con los ejes del vuelo (sin escala). */
	static Vec3d V(double ox, double oy, double oz) {
		return new Vec3d(d.x * ox + s.x * oz, oy, d.z * ox + s.z * oz);
	}

	/** Matriz del avión: posición en el mundo menos la cámara, ejes del vuelo y su alabeo. */
	private static Matrix4f modeloAvion(float kk, Vec3d cam) {
		float sv = kk - REL, sube = Math.max(0, sv - 0.6F);
		Vec3d p = W(NX - 70 + sv * VEL, ALT + sube * sube * 1.6, NZ);
		Matrix4f m = new Matrix4f().translate((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
		m.mul(new Matrix4f(d.x, d.y, d.z, 0, 0, 1, 0, 0, s.x, s.y, s.z, 0, 0, 0, 0, 1));
		m.rotateX(-Math.min(0.5F, Math.max(0, sv - 0.9F) * 0.22F)).rotateZ(Math.min(0.12F, sube * 0.03F));
		return m;
	}

	/** Un punto local del avión en el mundo, en el instante kk. */
	static Vec3d delAvion(float kk, float x, float y, float z) {
		Matrix4f m = modeloAvion(kk, Vec3d.ZERO);
		Vector3f v = m.transformPosition(new Vector3f(x, y, z));
		return new Vec3d(v.x, v.y, v.z);
	}

	static Vec3d posAvion(float kk) {
		return delAvion(kk, 0, 0, 0);
	}

	private static final float[] RACK = {0.25F, -0.32F, 0.0F};

	static Vec3d posBomba(float kk) {
		if (kk < REL) {
			return delAvion(kk, RACK[0], RACK[1], RACK[2]);
		}
		Vec3d r = delAvion(REL, RACK[0], RACK[1], RACK[2]);
		float sv = kk - REL, T = IMP - REL, u = Math.min(1.0F, sv / T), h = 1 - (1 - u) * (1 - u);
		return new Vec3d(r.x + (I.x - r.x) * h, r.y + (I.y + 3 - r.y) * u * u, r.z + (I.z - r.z) * h);
	}

	// ---------- la cámara de la cinemática (una sola toma) ----------

	private static final float TB = REL + 0.2F, TC = REL + 1.8F;

	private static Vec3d[] camBahia(float kk) {
		return new Vec3d[] {delAvion(kk, -2.85F, 0.12F, 0.4F), delAvion(kk, 1.4F, -2.6F, -0.2F)};
	}

	/** Posición y punto al que mira la cámara en el instante kk. */
	public static Vec3d[] camara(float kk) {
		if (kk < TB) {
			return camBahia(kk);
		}
		Vec3d bomba = posBomba(kk), pos, mira;
		if (kk < TC) {
			Vec3d rel = camBahia(TB)[0].subtract(posBomba(TB));
			float u = ease((kk - TB) / (TC - TB));
			pos = bomba.add(lerp(rel, V(-7, -4, 8), u));
			mira = lerp(bomba, posAvion(kk), (float) (Math.sin(Math.min(1, u * 1.3) * Math.PI) * 0.75));
			return new Vec3d[] {pos, mira};
		}
		float kc = Math.min(kk, IMP);
		Vec3d bc = posBomba(kc);
		float u = ease((kc - TC) / (IMP - TC));
		pos = bc.add(lerp(V(-7, -4, 8), V(16, 14, 30), u));
		pos = new Vec3d(pos.x, Math.max(pos.y, I.y + 58 * k), pos.z);
		mira = lerp(bc, I, u * 0.6F);
		if (kk > IMP) {
			float q = ease((kk - IMP) / 9.0F), e = (kk - IMP) * 0.5F;
			pos = lerp(pos, W(NX + 80, 72, NZ + 195), q);
			mira = lerp(mira, W(NX, 26 + ease(Math.min(1, e / 5)) * 34, NZ), ease(Math.min(1, e / 1.6F)));
		}
		return new Vec3d[] {pos, mira};
	}

	/** Temblor: fuerte con la explosión y se apaga rápido; casi nada en el avión. */
	public static float temblor(float kk) {
		float e = kk - IMP;
		return kk < TB ? 0.04F * 0.05F : e >= 0 ? Math.min(1, e / 0.12F) * 5.5F * (float) Math.exp(-e * 1.25F) * 1.2F : 0.03F;
	}

	/** El destello: sube en 1,2 s y se apaga en 4 s. */
	public static float blanco(float kk) {
		float e = kk - IMP;
		return e < 0 ? 0 : e < 1.2F ? ease(e / 1.2F) : Math.max(0, 1 - (e - 1.2F) / 4);
	}

	private static Vec3d lerp(Vec3d a, Vec3d b, float t) {
		return new Vec3d(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
	}

	// ---------- sonidos y radiación ----------

	private static void sonar(String id, float vol, float tono) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvent.of(Identifier.of("fabisafio", id)), tono, vol));
	}

	public static void geiger(int ticks) {
		geigerHasta = System.nanoTime() + ticks * 50_000_000L;
	}

	public static void tick(MinecraftClient mc) {
		if (mc.world == null) {
			return;
		}
		long ahora = System.nanoTime();
		if (geigerHasta > ahora && mc.world.random.nextFloat() < 0.4F) {
			sonar("bomba.geiger", 0.5F + mc.world.random.nextFloat() * 0.4F, 0.8F + mc.world.random.nextFloat() * 0.5F);
		}
		// sirena mientras corre el contador de la bomba
		if (!activo && fabisafio.cliente.MomentoCliente.activos().contains("bunker_bomba") && fabisafio.cliente.MomentoCliente.contadorActivo()
			&& ahora >= sirenaProxima) {
			sirenaProxima = ahora + 12_000_000_000L;
			sonar("bomba.sirena", 0.7F, 1.0F);
		}
		if (!activo) {
			return;
		}
		float t = tiempo();
		float[] cuando = {0.1F, REL, IMP, IMP + 2.5F};
		String[] cual = {"bomba.avion", "bomba.caida", "bomba.explosion", "bomba.onda"};
		for (int i = 0; i < cuando.length; i++) {
			if (!sonado[i] && t >= cuando[i]) {
				sonado[i] = true;
				sonar(cual[i], i == 2 ? 1.0F : 0.8F, 1.0F);
			}
		}
		if (t > FIN + PERSISTE) {
			activo = false;
		}
	}

	/** El cielo se pone naranjo con la explosión y vuelve de a poco. */
	public static float[] niebla(float r, float g, float b) {
		float t = tiempo();
		if (t < IMP) {
			return null;
		}
		float E = (t - IMP) * 0.5F, cn = Math.min(1, E / 1.4F) * (t > FIN ? Math.max(0, 1 - (t - FIN) / PERSISTE) : 1);
		if (cn <= 0.001F) {
			return null;
		}
		return new float[] {r + (0.85F - r) * cn, g + (0.54F - g) * cn, b + (0.29F - b) * cn};
	}

	// ---------- dibujo ----------

	public static void alDibujar(WorldRenderContext e) {
		if (!activo) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) {
			return;
		}
		float t = tiempo();
		Camera camera = e.camera();
		Vec3d cam = camera.getPos();
		Matrix4f view = new Matrix4f().rotateX(camera.getPitch() * (float) (Math.PI / 180.0)).rotateY((camera.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
		Matrix4f prevProj = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter prevSort = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		try {
			RenderSystem.disableCull();
			RenderSystem.enableDepthTest();
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			solidos(t, cam, view);
			humo(t, cam, view, camera.getRotation());
		} finally {
			RenderSystem.depthMask(true);
			RenderSystem.enableCull();
			RenderSystem.disableBlend();
			RenderSystem.defaultBlendFunc();
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(prevProj, prevSort);
		}
	}

	private static void dibujarBuffer(BufferBuilder b) {
		BuiltBuffer h = b.endNullable();
		if (h != null) {
			BufferRenderer.drawWithGlobalProgram(h);
		}
	}

	private static void solidos(float t, Vec3d cam, Matrix4f view) {
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		RenderSystem.depthMask(true);
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
		if (t < IMP + 1) {
			Matrix4f av = modeloAvion(t, cam);
			AVION.dibujar(b, view, av, 1.0F);
			float abre = ease((t - 0.4F) / 1.3F) * 1.55F;
			for (int sg : new int[] {-1, 1}) {
				Matrix4f m = new Matrix4f(av).translate(0.25F, -0.95F, 0.86F * sg).rotateX(-sg * abre).translate(0, 0, -0.43F * sg);
				PUERTA.dibujar(b, view, m, 1.0F);
			}
		}
		if (t < IMP) {
			Matrix4f m;
			if (t < REL) {
				m = new Matrix4f(modeloAvion(t, cam)).translate(RACK[0], RACK[1], RACK[2]);
			} else {
				Vec3d p = posBomba(t);
				float sv = t - REL;
				m = new Matrix4f().translate((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z))
					.mul(new Matrix4f(d.x, d.y, d.z, 0, 0, 1, 0, 0, s.x, s.y, s.z, 0, 0, 0, 0, 1))
					.rotateX((float) Math.sin(sv * 3) * 0.03F).rotateZ(-ease(sv / 2) * 1.3F);
			}
			BOMBA.dibujar(b, view, m, 1.0F);
		}
		dibujarBuffer(b);
		// luces de la bahía (rojo; verde al soltar)
		if (t < REL + 0.6F) {
			BufferBuilder l = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
			Malla luz = new Malla();
			boolean verde = t > REL - 0.6F && (System.nanoTime() / 160_000_000L) % 2 == 0;
			for (float x : new float[] {-2.35F, 2.85F}) {
				luz.caja(x, 0.45F, 0.78F, 0.14F, 0.14F, 0.14F, verde ? 0x30FF40 : 0xFF3020);
			}
			luz.dibujar(l, view, modeloAvion(t, cam), 1.0F);
			dibujarBuffer(l);
		}
		float E = (t - IMP) * 0.5F;
		if (E < 0) {
			return;
		}
		RenderSystem.depthMask(false);
		BufferBuilder f = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
		// bola de fuego que sube y se enfría
		if (E < 3.2F) {
			int[] col = {0xFFF6D8, 0xFFC060, 0xFF7A2A};
			for (int i = 0; i < 3; i++) {
				float r = (float) ((4 + Math.min(E, 1.2F) * 11) * (1 - i * 0.12F + i * 0.3F) * (1 + i * 0.15F) * k);
				float a = (i == 0 ? 1.0F : 0.55F) * Math.max(0, 1 - E / 3.2F);
				esfera(f, view, cam, I.add(0, (6 + E * 9) * k, 0), r, r, col[i], a);
			}
		}
		// anillo de condensación
		if (E >= 0.3F && E < 2.4F) {
			float w = (E - 0.3F) / 2.1F;
			esfera(f, view, cam, I.add(0, (40 + w * 18) * k, 0), (float) ((16 + w * 42) * k), (float) ((5 + w * 7) * k), 0xFFFFFF,
				0.35F * (float) Math.sin(w * Math.PI));
		}
		// onda expansiva: banda de polvo que se abre
		float r = (float) (Math.max(0, E - 0.2F) * 28 * k);
		if (r > 0 && E < 8) {
			float alto = (float) ((10 + r * 0.05) * k), a = Math.max(0.15F, 1 - E / 7);
			onda(f, view, cam, r, alto, a);
		}
		dibujarBuffer(f);
	}

	private static void esfera(BufferBuilder b, Matrix4f view, Vec3d cam, Vec3d c, float rh, float rv, int rgb, float a) {
		if (a <= 0.003F) {
			return;
		}
		float cr = (rgb >> 16 & 255) / 255.0F, cg = (rgb >> 8 & 255) / 255.0F, cb = (rgb & 255) / 255.0F;
		float x0 = (float) (c.x - cam.x), y0 = (float) (c.y - cam.y), z0 = (float) (c.z - cam.z);
		int seg = 24, an = 12;
		for (int i = 0; i < an; i++) {
			double f0 = Math.PI * i / an - Math.PI / 2, f1 = Math.PI * (i + 1) / an - Math.PI / 2;
			for (int j = 0; j < seg; j++) {
				double t0 = Math.PI * 2 * j / seg, t1 = Math.PI * 2 * (j + 1) / seg;
				float[][] q = {pt(f0, t0), pt(f1, t0), pt(f1, t1), pt(f0, t1)};
				int[] o = {0, 1, 2, 0, 2, 3};
				for (int n : o) {
					float sombra = 0.75F + 0.25F * q[n][1];
					b.vertex(view, x0 + q[n][0] * rh, y0 + q[n][1] * rv, z0 + q[n][2] * rh).color(cr * sombra, cg * sombra, cb * sombra, a);
				}
			}
		}
	}

	private static float[] pt(double f, double t) {
		return new float[] {(float) (Math.cos(f) * Math.cos(t)), (float) Math.sin(f), (float) (Math.cos(f) * Math.sin(t))};
	}

	private static void onda(BufferBuilder b, Matrix4f view, Vec3d cam, float r, float alto, float a) {
		float x0 = (float) (I.x - cam.x), y0 = (float) (I.y - cam.y), z0 = (float) (I.z - cam.z);
		int seg = 72;
		for (int j = 0; j < seg; j++) {
			double t0 = Math.PI * 2 * j / seg, t1 = Math.PI * 2 * (j + 1) / seg;
			float ax = (float) Math.cos(t0) * r, az = (float) Math.sin(t0) * r, bx = (float) Math.cos(t1) * r, bz = (float) Math.sin(t1) * r;
			float r1 = 0.85F, g1 = 0.78F, b1 = 0.65F;
			b.vertex(view, x0 + ax, y0, z0 + az).color(r1, g1, b1, a * 0.8F);
			b.vertex(view, x0 + bx, y0, z0 + bz).color(r1, g1, b1, a * 0.8F);
			b.vertex(view, x0 + bx, y0 + alto, z0 + bz).color(r1, g1, b1, 0.0F);
			b.vertex(view, x0 + ax, y0, z0 + az).color(r1, g1, b1, a * 0.8F);
			b.vertex(view, x0 + bx, y0 + alto, z0 + bz).color(r1, g1, b1, 0.0F);
			b.vertex(view, x0 + ax, y0 + alto, z0 + az).color(r1, g1, b1, 0.0F);
		}
	}

	private static float hash(int x, int y, int z) {
		int h = x * 374761393 + y * 668265263 + z * 982451653;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) >>> 0 & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
	}

	private static final int[][] CAL = {{255, 248, 225}, {255, 196, 96}, {226, 112, 44}, {140, 96, 78}, {118, 112, 108}};

	private static float[] calor(float x) {
		x = Math.max(0, Math.min(1, x));
		int i = Math.min(3, (int) (x * 4));
		float f = x * 4 - i;
		float[] c = new float[3];
		for (int j = 0; j < 3; j++) {
			c[j] = (CAL[i][j] + (CAL[i + 1][j] - CAL[i][j]) * f) / 255.0F;
		}
		return c;
	}

	/** Nubes por donde baja la cámara, el humo del hongo, las brasas y los escombros: todo con la textura de humo suave. */
	private static void humo(float t, Vec3d cam, Matrix4f view, Quaternionf rot) {
		boolean minima = fabisafio.cliente.Minima.activo();
		Vector3f der = new Vector3f(1, 0, 0).rotate(rot), arr = new Vector3f(0, 1, 0).rotate(rot);
		RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
		RenderSystem.setShaderTexture(0, HUMO);
		RenderSystem.depthMask(false);
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		boolean algo = false;
		if (t < IMP + 2) {
			for (int i = 0; i < (minima ? 14 : 46); i++) {
				Vec3d p = W(NX - 140 + hash(i, 1, 5) * 170, 150 + hash(i, 2, 5) * 45, NZ - 50 + hash(i, 3, 5) * 100);
				sprite(b, view, cam, p, (float) ((30 + hash(i, 4, 5) * 40) * k * 0.5), der, arr, 1, 1, 1, 0.85F);
				algo = true;
			}
		}
		float E = (t - IMP) * 0.5F;
		if (E >= 0) {
			float g = ease(Math.min(1, E / 5.5F)), alto = 10 + g * 72, copa = 6 + g * 38;
			float fuera = t > FIN ? Math.max(0, 1 - (t - FIN) / PERSISTE) : 1;
			int n = minima ? 110 : 300;
			for (int i = 0; i < n; i++) {
				int tipo = i < n * 70 / 300 ? 0 : i < n * 240 / 300 ? 1 : 2;
				float a = hash(i, 1, 3) * 6.283F, r = hash(i, 2, 3), h = hash(i, 6, 3), sz = 0.7F + hash(i, 3, 3) * 0.6F, f = hash(i, 7, 3);
				double x, y, z, s2;
				if (tipo == 0) {
					double rr = 2.5 + r * 4 * (0.6 + g * 0.4);
					x = Math.cos(a) * rr;
					z = Math.sin(a) * rr;
					y = h * alto;
					s2 = (9 + sz * 7) * (0.4 + g * 0.6);
				} else if (tipo == 1) {
					double rr = copa * (0.15 + r * 0.85);
					x = Math.cos(a + E * 0.15) * rr;
					z = Math.sin(a + E * 0.15) * rr;
					y = alto + (h - 0.5) * copa * 0.6 * (1 - r * 0.6) + Math.sin(a * 3 + t) * 0.8;
					s2 = (12 + sz * 12) * (0.4 + g * 0.6);
				} else {
					double rr = 10 + r * (10 + g * 46);
					x = Math.cos(a) * rr;
					z = Math.sin(a) * rr;
					y = 2 + h * 10 * g;
					s2 = (10 + sz * 10) * g;
				}
				float[] c = calor(E * 0.22F + (tipo == 1 ? 0 : 0.15F) + (tipo == 2 ? 0.35F : 0) + f * 0.08F);
				Vec3d p = I.add(x * k, y * k, z * k);
				sprite(b, view, cam, p, (float) (s2 * k * 0.5), der, arr, c[0], c[1], c[2], Math.min(1, E * 2) * 0.95F * fuera);
				algo = true;
			}
			// escombros que salen volando (manchas oscuras)
			if (E < 4) {
				for (int i = 0; i < (minima ? 20 : 70); i++) {
					float ang = hash(i, 5, 21) * 6.283F, v = 18 + hash(i, 6, 21) * 30, vy = 20 + hash(i, 7, 21) * 30;
					Vec3d p = I.add(Math.cos(ang) * v * E * k, Math.max(0.6, vy * E - 9.8 * E * E) * k, Math.sin(ang) * v * E * k);
					sprite(b, view, cam, p, (float) (0.7 * k + 0.3), der, arr, 0.22F, 0.18F, 0.14F, 0.95F);
				}
			}
		}
		if (algo) {
			dibujarBuffer(b);
		} else {
			BuiltBuffer h = b.endNullable();
			if (h != null) {
				h.close();
			}
		}
		// brasas: puntos brillantes que suben
		if (E >= 0 && E < 8 && !minima) {
			RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SrcFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DstFactor.ONE);
			BufferBuilder br = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
			for (int i = 0; i < 260; i++) {
				float f = (E * 0.3F + hash(i, 1, 31)) % 1, a = hash(i, 2, 31) * 6.283F + E * 0.5F, rr = 3 + hash(i, 3, 31) * 16 * (0.4F + f);
				Vec3d p = I.add(Math.cos(a) * rr * k, f * (30 + hash(i, 4, 31) * 60) * k, Math.sin(a) * rr * k);
				sprite(br, view, cam, p, (float) (0.5 * k + 0.2), der, arr, 1.0F, 0.7F, 0.3F, 0.9F * (1 - f));
			}
			dibujarBuffer(br);
			RenderSystem.defaultBlendFunc();
		}
	}

	private static void sprite(BufferBuilder b, Matrix4f view, Vec3d cam, Vec3d p, float tam, Vector3f der, Vector3f arr, float r, float g, float bl, float a) {
		if (a <= 0.003F) {
			return;
		}
		float x = (float) (p.x - cam.x), y = (float) (p.y - cam.y), z = (float) (p.z - cam.z);
		float rx = der.x * tam, ry = der.y * tam, rz = der.z * tam, ux = arr.x * tam, uy = arr.y * tam, uz = arr.z * tam;
		b.vertex(view, x - rx - ux, y - ry - uy, z - rz - uz).texture(0, 1).color(r, g, bl, a);
		b.vertex(view, x + rx - ux, y + ry - uy, z + rz - uz).texture(1, 1).color(r, g, bl, a);
		b.vertex(view, x + rx + ux, y + ry + uy, z + rz + uz).texture(1, 0).color(r, g, bl, a);
		b.vertex(view, x - rx + ux, y - ry + uy, z - rz + uz).texture(0, 0).color(r, g, bl, a);
	}

	// ---------- modelos ----------

	private static final int GRIS = 0xA3AAB1, GRIS2 = 0x737A82, OSCURO = 0x1C1E22, VIDRIO = 0x2A3C4E, PARED = 0x40444A, COSTILLA = 0x6A6F76;

	/** Bombardero tipo Canberra (de 20 bloques), con la bahía de bombas por dentro. */
	private static Malla avion() {
		Malla m = new Malla();
		float[][] fus = {{0, 0}, {0.38F, 0.3F}, {0.7F, 2.3F}, {0.95F, 5.3F}, {1.05F, 9.3F}, {1.08F, 14.3F}, {1.05F, 17.3F}, {0.95F, 18.4F},
			{0.7F, 19.3F}, {0.35F, 19.9F}, {0, 20.3F}};
		m.torno(fus, -10, 0, 0, 32, GRIS);
		m.cupula(6.2F, 0.55F, 0, 1.5F, 0.62F, 0.72F, VIDRIO);
		m.placa(new float[][] {{2.8F, 0}, {1.2F, 10.4F}, {0.9F, 10.8F}, {-0.9F, 10.8F}, {-2.2F, 1}, {-2.2F, -1}, {-0.9F, -10.8F}, {0.9F, -10.8F},
			{1.2F, -10.4F}}, -0.15F, 0.28F, GRIS);
		float[][] nac = {{0, 0}, {0.5F, 0.2F}, {0.78F, 1.5F}, {0.82F, 4}, {0.75F, 5.6F}, {0.6F, 6.3F}, {0, 6.35F}};
		for (float z : new float[] {-4.6F, 4.6F}) {
			m.torno(nac, -2.6F, -0.2F, z, 24, GRIS2);
			m.caja(3.7F, -0.2F, z, 0.08F, 1.1F, 1.1F, OSCURO);
		}
		m.placaVertical(new float[][] {{-9.6F, 0.6F}, {-6.2F, 0.6F}, {-8.4F, 5.0F}, {-10.0F, 5.2F}}, 0, 0.22F, GRIS);
		m.placa(new float[][] {{-7.0F, 0}, {-8.0F, 4.2F}, {-9.2F, 4.2F}, {-10.0F, 0}, {-9.2F, -4.2F}, {-8.0F, -4.2F}}, 0.9F, 0.16F, GRIS);
		// bahía por dentro: techo, costados, frente y fondo, con costillas
		m.caja(0.25F, 0.55F, 0, 6.6F, 0.04F, 1.72F, PARED);
		m.caja(0.25F, -0.2F, 0.86F, 6.6F, 1.5F, 0.04F, PARED);
		m.caja(0.25F, -0.2F, -0.86F, 6.6F, 1.5F, 0.04F, PARED);
		m.caja(3.55F, -0.2F, 0, 0.04F, 1.5F, 1.72F, PARED);
		m.caja(-3.05F, -0.2F, 0, 0.04F, 1.5F, 1.72F, PARED);
		for (int i = -3; i <= 3; i++) {
			m.caja(i + 0.25F, -0.2F, 0.83F, 0.08F, 1.5F, 0.05F, COSTILLA);
			m.caja(i + 0.25F, -0.2F, -0.83F, 0.08F, 1.5F, 0.05F, COSTILLA);
			m.caja(i + 0.25F, 0.52F, 0, 0.08F, 0.05F, 1.7F, COSTILLA);
		}
		m.caja(0.25F, 0.5F, 0, 3.2F, 0.06F, 0.1F, COSTILLA);
		return m;
	}

	private static Malla puerta() {
		Malla m = new Malla();
		m.caja(0, 0, 0, 6.6F, 0.06F, 0.86F, GRIS2);
		return m;
	}

	/** Little Boy: cuerpo largo y romo con dos bandas y la cola de caja con aletas en cruz (3,4 bloques). */
	private static Malla bomba() {
		Malla m = new Malla();
		int ol = 0x4C5444, os = 0x353A32;
		m.torno(new float[][] {{0.2F, 0}, {0.3F, 0.25F}, {0.36F, 0.55F}, {0.38F, 0.9F}, {0.38F, 2.7F}, {0.37F, 2.95F}, {0.33F, 3.15F}, {0.24F, 3.3F},
			{0.1F, 3.38F}, {0, 3.4F}}, -1.5F, 0, 0, 28, ol);
		m.torno(new float[][] {{0.386F, 0}, {0.386F, 0.05F}}, -0.12F, 0, 0, 28, os);
		m.torno(new float[][] {{0.386F, 0}, {0.386F, 0.05F}}, 0.88F, 0, 0, 28, os);
		for (int i = 0; i < 4; i++) {
			double a = i * Math.PI / 2;
			float y = (float) Math.sin(a) * 0.41F, z = (float) Math.cos(a) * 0.41F;
			m.caja(-1.55F, y, z, 0.75F, i % 2 == 0 ? 0.82F : 0.03F, i % 2 == 0 ? 0.03F : 0.82F, ol);
		}
		m.caja(-1.55F, 0, 0, 0.75F, 0.03F, 0.82F, os);
		m.caja(-1.55F, 0, 0, 0.75F, 0.82F, 0.03F, os);
		return m;
	}
}
