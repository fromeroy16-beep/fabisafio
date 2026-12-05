package fabisafio.cliente.meteoritos;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import fabisafio.cliente.CieloReducido;
import fabisafio.cliente.Minima;
import fabisafio.cliente.Opciones;
import fabisafio.cliente.Sacudida;
import fabisafio.meteoritos.MeteoritoEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/**
 * La Lluvia de Meteoritos vista desde el cliente: el cielo rojo volcánico, cada meteorito (bola de lava con resplandor,
 * chispas y una estela de bocanadas de humo y fuego) y cada impacto (onda, bola de fuego, domo de polvo, brasas),
 * con su sonido y el golpe de cámara. Mismo dibujo que el prototipo; la calidad de cada jugador (Opciones.calidad)
 * decide cuántas bocanadas, chispas y pasos de nube se dibujan, no cómo se ve.
 */
public final class MeteoritosCliente {
	private static final SoundEvent VUELO = SoundEvent.of(Identifier.of("fabisafio", "meteoritos.vuelo"));
	private static final SoundEvent IMPACTO = SoundEvent.of(Identifier.of("fabisafio", "meteoritos.impacto"));
	private static final SoundEvent AMBIENTE = SoundEvent.of(Identifier.of("fabisafio", "meteoritos.ambiente"));
	/** El cielo tarda en cubrirse y en despejarse (segundos). */
	private static final float ENTRA = 5.0F;
	private static final float SALE = 4.0F;
	private static final float RADIO = 4.2F;
	private static final int MAX_BOCANADAS = 3600;
	/** Por calidad (baja, media, alta): cuánto de lo suyo se dibuja y cuánto se agranda lo que queda para que no se vea vacío. */
	private static final float[] CANTIDAD = {0.3F, 0.6F, 1.0F};
	private static final float[] AGRANDA = {1.45F, 1.2F, 1.0F};
	private static ShaderProgram shader;
	private static long desde = -1L;
	private static long acaba = -1L;
	private static final Map<Integer, SoundInstance> SILBIDOS = new HashMap<>();
	private static final Map<Integer, Vec3d> ORIGEN = new HashMap<>();
	private static final List<Bocanada> HUMOS = new ArrayList<>();
	private static final List<Impacto> IMPACTOS = new ArrayList<>();
	private static SoundInstance ambiente;
	private static float destello;
	private static float polvo;
	private static long destelloEn;
	private static float camY;

	private MeteoritosCliente() {
	}

	public static void shader(ShaderProgram s) {
		shader = s;
	}

	private static int calidad() {
		return Math.max(0, Math.min(2, Opciones.base()));
	}

	private static float cantidad() {
		return CANTIDAD[calidad()];
	}

	/** El cielo de los meteoritos: valor = segundos desde que empezó; negativo = se va. */
	public static void recibir(int valor) {
		long ahora = System.nanoTime();
		if (valor >= 0) {
			if (desde < 0L || acaba >= 0L) {
				desde = ahora - valor * 1_000_000_000L;
				acaba = -1L;
			}
		} else if (desde >= 0L && acaba < 0L) {
			acaba = ahora;
		}
	}

	/** Un meteorito acaba de chocar: tamaño × 100 y el punto "x y z". */
	public static void impacto(int tamano, String donde) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) {
			return;
		}
		String[] p = donde.trim().split(" ");
		if (p.length < 3) {
			return;
		}
		Vec3d c;
		try {
			c = new Vec3d(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]));
		} catch (NumberFormatException ex) {
			return;
		}
		double d = mc.player.getEyePos().distanceTo(c);
		IMPACTOS.add(new Impacto(c, tamano / 100.0F));
		polvo = Math.min(1.0F, polvo + 0.3F);
		float f = (float) Math.max(0.0, 1.0 - d / 220.0);
		if (f > 0.0F) {
			destello = Math.max(destello * fadeDestello(), (float) Math.pow(f, 1.4));
			destelloEn = System.nanoTime();
		}
		if (d < 180.0) {
			Sacudida.golpe((float) (5.0 * (1.0 - d / 180.0)));
		}
		mc.getSoundManager().play(new PositionedSoundInstance(IMPACTO.getId(), SoundCategory.MASTER, d < 40.0 ? 2.0F : 8.0F,
			0.95F + mc.world.random.nextFloat() * 0.2F, Random.create(), false, 0,
			d < 40.0 ? SoundInstance.AttenuationType.NONE : SoundInstance.AttenuationType.LINEAR, c.x, c.y, c.z, d < 40.0));
	}

	public static void limpiar() {
		desde = -1L;
		acaba = -1L;
		HUMOS.clear();
		IMPACTOS.clear();
		SILBIDOS.clear();
		ORIGEN.clear();
		if (ambiente != null) {
			MinecraftClient.getInstance().getSoundManager().stop(ambiente);
			ambiente = null;
		}
		destello = 0.0F;
		polvo = 0.0F;
	}

	private static float suave(float x) {
		x = MathHelper.clamp(x, 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	private static float segundos() {
		return (float) (System.nanoTime() - desde) / 1.0E9F;
	}

	public static boolean enCurso() {
		return desde >= 0L && acaba < 0L;
	}

	/** 0 sin meteoritos, 1 con el cielo ya cubierto (sube en 5 s y baja en 4 s). */
	public static float fuerza() {
		if (desde < 0L) {
			return 0.0F;
		}
		float f = suave(segundos() / ENTRA);
		if (acaba >= 0L) {
			float s = (float) (System.nanoTime() - acaba) / 1.0E9F;
			f *= 1.0F - suave(s / SALE);
			if (s > SALE) {
				desde = -1L;
				acaba = -1L;
				return 0.0F;
			}
		}
		return f;
	}

	private static float fadeDestello() {
		return (float) Math.exp(-((float) (System.nanoTime() - destelloEn) / 1.0E9F) / 0.35F);
	}

	// ============ niebla y tinte ============

	/** Color de la niebla: sube hacia el rojo oscuro y se llena de polvo con los impactos. */
	public static float[] niebla(float r0, float g0, float b0) {
		float k = fuerza() * 0.97F;
		if (k <= 0.0F) {
			return null;
		}
		float fase = suave(segundos() / 14.0F);
		float r = MathHelper.lerp(polvo, MathHelper.lerp(fase, 0.62F, 0.66F), 0.68F);
		float g = MathHelper.lerp(polvo, MathHelper.lerp(fase, 0.1F, 0.04F), 0.12F);
		float b = MathHelper.lerp(polvo, MathHelper.lerp(fase, 0.12F, 0.04F), 0.08F);
		return new float[] {MathHelper.lerp(k, r0, r), MathHelper.lerp(k, g0, g), MathHelper.lerp(k, b0, b)};
	}

	/** La niebla del terreno se acerca (hasta el 42 % de la distancia) y desaparece la zona cercana sin niebla. */
	public static float[] distanciaNiebla(float inicio, float fin) {
		float k = Math.min(1.0F, fuerza());
		if (k <= 0.01F) {
			return null;
		}
		float meta = Math.max(56.0F, fin * 0.42F);
		return new float[] {MathHelper.lerp(k, inicio, 0.0F), MathHelper.lerp(k * 0.85F, fin, Math.min(fin, meta))};
	}

	/** Un velo rojo oscuro sobre toda la pantalla mientras dura el cielo. */
	public static void tinte(DrawContext ctx) {
		float k = Math.min(1.0F, fuerza());
		if (k > 0.01F && MinecraftClient.getInstance().world != null) {
			ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), Math.round(k * (Minima.activo() ? 0.3F : 0.22F) * 255.0F) << 24 | 0x8C1010);
		}
	}

	// ============ cada tick ============

	public static void alTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) {
			if (desde >= 0L) {
				limpiar();
			}
			return;
		}
		polvo = Math.max(0.0F, polvo - 7.142857E-4F);
		if (fuerza() > 0.0F && ambiente == null) {
			ambiente = new SonidoMeteoritos(AMBIENTE, true, () -> desde < 0L ? -1.0F : 0.9F * fuerza(), null);
			mc.getSoundManager().play(ambiente);
		} else if (desde < 0L && ambiente != null) {
			mc.getSoundManager().stop(ambiente);
			ambiente = null;
		}
		float q = cantidad();
		float grande = AGRANDA[calidad()];
		for (Entity ent : mc.world.getEntities()) {
			if (!(ent instanceof MeteoritoEntity m)) {
				continue;
			}
			if (!SILBIDOS.containsKey(m.getId()) && mc.player != null && mc.player.squaredDistanceTo(m) < 176400.0) {
				SoundInstance s = new SonidoMeteoritos(VUELO, true, () -> m.isRemoved() ? -1.0F : 26.0F, () -> m.isRemoved() ? null : m.getPos());
				SILBIDOS.put(m.getId(), s);
				mc.getSoundManager().play(s);
			}
			if (Minima.activo()) {
				continue;
			}
			float rr = RADIO * Math.max(0.4F, m.tamano());
			float dura = MathHelper.clamp(26.0F * rr / Math.max(1.0F, (float) m.getVelocity().length() * 20.0F), 1.5F, 7.0F);
			Random re = mc.world.random;
			// la estela: bocanadas que nacen a lo largo del camino y se quedan en el aire
			for (int k = 0; k < 2; k++) {
				if (re.nextFloat() > q) {
					continue;
				}
				double f = re.nextDouble();
				Bocanada bo = new Bocanada(MathHelper.lerp(f, m.prevX, m.getX()) + (re.nextDouble() - 0.5) * rr * 0.5,
					MathHelper.lerp(f, m.prevY, m.getY()) + 0.5 * rr + (re.nextDouble() - 0.5) * rr * 0.5,
					MathHelper.lerp(f, m.prevZ, m.getZ()) + (re.nextDouble() - 0.5) * rr * 0.4, (re.nextFloat() - 0.5F) * 0.25F,
					(re.nextFloat() - 0.5F) * 0.25F, (re.nextFloat() - 0.5F) * 0.25F, rr * 1.8F * grande, rr * 6.2F * grande, 0.0F, 0.0F, 1.0F,
					re.nextFloat(), 1.0F, 1000.0F);
				bo.estela = true;
				bo.met = m.getId();
				HUMOS.add(bo);
			}
			// humo suelto alrededor de la bola
			rr = Math.max(0.4F, m.tamano());
			if (re.nextFloat() < 0.5F * q) {
				double f = re.nextDouble();
				HUMOS.add(new Bocanada(MathHelper.lerp(f, m.prevX, m.getX()) + (re.nextDouble() - 0.5) * 2.4 * rr,
					MathHelper.lerp(f, m.prevY, m.getY()) + 2.1F * rr + (re.nextDouble() - 0.5) * 2.4 * rr,
					MathHelper.lerp(f, m.prevZ, m.getZ()) + (re.nextDouble() - 0.5) * 2.4 * rr, (re.nextFloat() - 0.5F) * 1.5F,
					(re.nextFloat() - 0.5F) * 1.5F, (re.nextFloat() - 0.5F) * 1.5F, 0.2F * rr * grande, 0.26F * rr * grande, 1.0F, 0.0F, 4.0F,
					re.nextFloat(), 1.0F, 2.6F));
			}
		}
		int tope = Math.max(300, Math.round(MAX_BOCANADAS * q));
		while (HUMOS.size() > tope) {
			HUMOS.remove(0);
		}
		SILBIDOS.entrySet().removeIf(x -> mc.world.getEntityById(x.getKey()) == null && !mc.getSoundManager().isPlaying(x.getValue()));
		HUMOS.removeIf(h -> h.edad() > h.dura || h.fin != 0L && (float) (System.nanoTime() - h.fin) / 1.0E9F > 3.1F);
		IMPACTOS.removeIf(p -> p.edad() > (Minima.activo() ? 3.5F : 24.0F));
	}

	// ============ dibujo ============

	public static void alDibujar(WorldRenderContext e) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (shader == null || mc.world == null) {
			return;
		}
		float pt = e.tickCounter().getTickDelta(false);
		float fuerza = fuerza();
		boolean hay = false;
		for (Entity ent : mc.world.getEntities()) {
			if (ent instanceof MeteoritoEntity) {
				hay = true;
				break;
			}
		}
		float flash = destello * fadeDestello();
		if (fuerza <= 0.0F && !hay && HUMOS.isEmpty() && IMPACTOS.isEmpty() && flash < 0.003F) {
			return;
		}
		Camera cam = e.camera();
		Vec3d c = cam.getPos();
		Matrix4f vista = new Matrix4f().rotateX(cam.getPitch() * (float) (Math.PI / 180.0)).rotateY((cam.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
		float lejos = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
		float t = (float) (System.nanoTime() % 3600000000000L) / 1.0E9F;
		Matrix4f proyAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mc.getFramebuffer().beginWrite(true);
		RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
		mv.pushMatrix();
		mv.identity();
		mv.mul(vista);
		RenderSystem.applyModelViewMatrix();
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(515);
		try {
			if (Minima.activo()) {
				dibujarMinima(mc, cam, c, pt, t, fuerza, lejos, flash);
				return;
			}
			if (fuerza > 0.0F && mc.world.getDimension().hasSkyLight()) {
				camY = (float) c.y;
				boolean bajo = CieloReducido.empezar(mc);
				try {
					cielo(lejos, t, fuerza);
				} finally {
					if (bajo) {
						CieloReducido.terminar(mc, new Matrix4f(e.projectionMatrix()), CieloReducido.zCielo(mc));
					}
				}
				plano(MathHelper.lerp(polvo, 0.55F, 0.58F), MathHelper.lerp(polvo, 0.08F, 0.2F), MathHelper.lerp(polvo, 0.06F, 0.1F), 0.26F * fuerza, false);
			}
			for (Impacto n : IMPACTOS) {
				n.fondo(c, cam, t);
			}
			List<float[]> todas = new ArrayList<>(HUMOS.size() + IMPACTOS.size() * 260);
			for (Bocanada h : HUMOS) {
				h.aniadir(todas, c);
			}
			for (Impacto n : IMPACTOS) {
				n.bocanadas(todas, c);
			}
			if (!todas.isEmpty()) {
				// de lo más lejano a lo más cercano
				todas.sort((p1, p2) -> Float.compare(p2[0] * p2[0] + p2[1] * p2[1] + p2[2] * p2[2], p1[0] * p1[0] + p1[1] * p1[1] + p1[2] * p1[2]));
				usar(9.0F, t, 0.0F, false);
				RenderSystem.depthMask(false);
				RenderSystem.disableCull();
				BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
				Vector3f iz = new Vector3f();
				Vector3f ar = new Vector3f();
				for (float[] p : todas) {
					float uo = p.length > 8 ? 10.0F : 0.0F;
					iz.set(cam.getDiagonalPlane()).mul(p[3]);
					ar.set(cam.getVerticalPlane()).mul(p[3]);
					b.vertex(p[0] + iz.x - ar.x, p[1] + iz.y - ar.y, p[2] + iz.z - ar.z).color(p[4], p[5], p[6], p[7]).texture(uo, 0.0F);
					b.vertex(p[0] - iz.x - ar.x, p[1] - iz.y - ar.y, p[2] - iz.z - ar.z).color(p[4], p[5], p[6], p[7]).texture(uo + 1.0F, 0.0F);
					b.vertex(p[0] - iz.x + ar.x, p[1] - iz.y + ar.y, p[2] - iz.z + ar.z).color(p[4], p[5], p[6], p[7]).texture(uo + 1.0F, 1.0F);
					b.vertex(p[0] + iz.x + ar.x, p[1] + iz.y + ar.y, p[2] + iz.z + ar.z).color(p[4], p[5], p[6], p[7]).texture(uo, 1.0F);
				}
				BufferRenderer.drawWithGlobalProgram(b.end());
			}
			Set<Integer> vistos = new HashSet<>();
			for (Entity ent : mc.world.getEntities()) {
				if (ent instanceof MeteoritoEntity m) {
					vistos.add(m.getId());
					meteorito(m, c, pt, t, cam);
				}
			}
			ORIGEN.keySet().retainAll(vistos);
			// el meteorito ya no está: sus bocanadas se van apagando
			long ahoraNs = System.nanoTime();
			for (Bocanada hb : HUMOS) {
				if (hb.met >= 0 && hb.fin == 0L && !vistos.contains(hb.met)) {
					hb.fin = ahoraNs;
				}
			}
			if (flash > 0.003F) {
				plano(1.0F, 0.8F, 0.55F, Math.min(1.0F, flash), true);
			}
		} finally {
			RenderSystem.depthMask(true);
			RenderSystem.enableDepthTest();
			RenderSystem.enableCull();
			RenderSystem.disableBlend();
			RenderSystem.defaultBlendFunc();
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(proyAntes, ordenAntes);
		}
	}

	private static final float[] MIN_CIELO_ARRIBA = {0.2F, 0.03F, 0.03F};
	private static final float[] MIN_CIELO_ABAJO = {0.9F, 0.16F, 0.1F};

	/** Calidad mínima: cielo rojo de un solo degradado, meteoritos como bloques de magma con una estela corta, impactos con un anillo y restos. */
	private static void dibujarMinima(MinecraftClient mc, Camera cam, Vec3d c, float pt, float t, float fuerza, float lejos, float flash) {
		RenderSystem.depthMask(false);
		if (fuerza > 0.0F && mc.world.getDimension().hasSkyLight()) {
			Minima.colores(false);
			Minima.cielo(lejos * 0.3F, MIN_CIELO_ARRIBA, MIN_CIELO_ABAJO, 0.97F * fuerza);
		}
		for (Impacto n : IMPACTOS) {
			n.minima(c, cam, t);
		}
		Set<Integer> vistos = new HashSet<>();
		for (Entity ent : mc.world.getEntities()) {
			if (ent instanceof MeteoritoEntity m) {
				vistos.add(m.getId());
				meteoritoMinima(m, c, pt, t);
			}
		}
		ORIGEN.keySet().retainAll(vistos);
		if (flash > 0.003F) {
			Minima.plano(1.0F, 0.8F, 0.55F, Math.min(1.0F, flash) * 0.9F, 1);
		}
	}

	/** El meteorito como un cubo de magma que gira, con seis cubos más chicos detrás. */
	private static void meteoritoMinima(MeteoritoEntity m, Vec3d cam, float pt, float t) {
		float tam = Math.max(0.4F, m.tamano());
		float r = RADIO * tam;
		float px = (float) (MathHelper.lerp(pt, m.prevX, m.getX()) - cam.x);
		float py = (float) (MathHelper.lerp(pt, m.prevY, m.getY()) + 0.5 * r - cam.y);
		float pz = (float) (MathHelper.lerp(pt, m.prevZ, m.getZ()) - cam.z);
		Vec3d v = m.getVelocity();
		if (v.lengthSquared() < 1.0E-6) {
			v = new Vec3d(0.0, -1.0, 0.0);
		}
		Vector3f dir = new Vector3f((float) v.x, (float) v.y, (float) v.z).normalize();
		float mitad = r * 0.78F;
		float giro = t * 1.2F + m.getId();
		float v0 = Minima.cuadroMagma(t);
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		Minima.textura(Minima.MAGMA, false);
		Minima.cubo(px, py, pz, mitad, giro, giro * 0.7F, v0, v0 + 0.25F, 1.0F, 1.0F, 1.0F, 1.0F);
		for (int i = 0; i < 6; i++) {
			float d = mitad * 1.9F * (i + 1);
			float lado = mitad * (0.85F - i * 0.12F);
			float osc = MathHelper.sin(t * 4.0F + i) * mitad * 0.12F;
			float sombra = 1.0F - i * 0.09F;
			Minima.cubo(px - dir.x * d + osc, py - dir.y * d, pz - dir.z * d + osc, lado, t * 2.0F + i, t + i, v0, v0 + 0.25F, sombra, sombra * 0.8F,
				sombra * 0.7F, 1.0F);
		}
		RenderSystem.depthMask(false);
	}

	private static ShaderProgram usar(float modo, float t, float semilla, boolean sumar) {
		ShaderProgram sh = shader;
		sh.getUniformOrDefault("Modo").set(modo);
		sh.getUniformOrDefault("Tiempo").set(t % 3600.0F);
		sh.getUniformOrDefault("Semilla").set(semilla);
		sh.getUniformOrDefault("Fuerza").set(1.0F);
		sh.getUniformOrDefault("Avance").set(Math.max(0.0F, desde < 0L ? 0.0F : segundos()));
		sh.getUniformOrDefault("Polvo").set(polvo);
		sh.getUniformOrDefault("Calidad").set((float) calidad());
		RenderSystem.setShader(() -> sh);
		RenderSystem.enableBlend();
		if (sumar) {
			RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
		} else {
			RenderSystem.defaultBlendFunc();
		}
		return sh;
	}

	private static void cielo(float lejos, float t, float fuerza) {
		ShaderProgram sh = usar(0.0F, t, 0.0F, false);
		sh.getUniformOrDefault("CamPos").set(0.0F, camY, 0.0F);
		sh.getUniformOrDefault("Fuerza").set(fuerza);
		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		float s = lejos * 0.3F;
		float[][] caras = {
			{-s, s, -s, s, s, -s, s, s, s, -s, s, s},
			{-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
			{-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s},
			{s, -s, s, -s, -s, s, -s, s, s, s, s, s},
			{-s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s},
			{s, -s, -s, s, -s, s, s, s, s, s, s, -s}};
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		for (float[] q : caras) {
			for (int k = 0; k < 12; k += 3) {
				b.vertex(q[k], q[k + 1], q[k + 2]).color(1.0F, 1.0F, 1.0F, 1.0F).texture(0.0F, 0.0F);
			}
		}
		BufferRenderer.drawWithGlobalProgram(b.end());
	}

	private static float frac(float x) {
		return x - (float) Math.floor(x);
	}

	/** Un meteorito: la bola de lava, su resplandor y las chispas que se le caen hacia atrás. */
	private static void meteorito(MeteoritoEntity m, Vec3d cam, float pt, float t, Camera camara) {
		float tam = Math.max(0.4F, m.tamano());
		float r = RADIO * tam;
		Vec3d p = new Vec3d(MathHelper.lerp(pt, m.prevX, m.getX()), MathHelper.lerp(pt, m.prevY, m.getY()), MathHelper.lerp(pt, m.prevZ, m.getZ()))
			.add(0.0, 0.5 * r, 0.0).subtract(cam);
		Vec3d v = m.getVelocity();
		if (v.lengthSquared() < 1.0E-6) {
			v = new Vec3d(0.0, -1.0, 0.0);
		}
		Vector3f dir = new Vector3f((float) v.x, (float) v.y, (float) v.z).normalize();
		Vector3f h = new Vector3f((float) p.x, (float) p.y, (float) p.z);
		float semilla = m.getId() % 97 * 1.37F;
		RenderSystem.disableCull();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		// la bola: una esfera exacta por píxel sobre un cartel
		ShaderProgram shb = usar(12.0F, t, semilla, false);
		shb.getUniformOrDefault("HumoA").setAndFlip(h.x, h.y, h.z, r);
		Vector3f haciaCam = new Vector3f(h).normalize().mul(-r);
		cartel(new Vector3f(h).add(haciaCam), r * 1.35F, camara, 1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.depthMask(false);
		Vec3d o0 = ORIGEN.computeIfAbsent(m.getId(), k -> new Vec3d(m.getX(), m.getY(), m.getZ()));
		Vector3f haciaOrigen = new Vector3f((float) (o0.x - cam.x - h.x), (float) (o0.y + 0.5 * r - cam.y - h.y), (float) (o0.z - cam.z - h.z));
		Vector3f dirRastro = haciaOrigen.length() > r * 4.0F ? haciaOrigen.normalize(new Vector3f()).negate() : new Vector3f(dir);
		// el resplandor
		usar(2.0F, t, semilla, true);
		cartel(h, r * 7.0F, camara, 1.0F, 1.0F, 1.0F, 1.0F);
		// las chispas
		usar(15.0F, t, semilla, true);
		Vector3f ex = Math.abs(dirRastro.y) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
		Vector3f e1 = dirRastro.cross(ex, new Vector3f()).normalize();
		Vector3f e2 = dirRastro.cross(e1, new Vector3f()).normalize();
		int chispas = Math.max(4, Math.round(18 * cantidad()));
		for (int i = 0; i < chispas; i++) {
			float h1 = frac(i * 0.6180339F + semilla * 0.137F);
			float h2 = frac(i * 0.7548776F + 0.31F + semilla * 0.071F);
			float h3 = frac(i * 0.5698403F + 0.77F);
			float vel = 0.35F + 0.65F * h2;
			float ciclo = frac(t * 0.28F * vel + h1);
			float d = r * (1.2F + 9.0F * ciclo * (0.4F + 0.6F * h3));
			float ang = h1 * 6.2832F + h3 * 3.0F;
			float lado = r * (0.6F + 1.6F * ciclo) * (0.3F + 0.9F * h2);
			Vector3f pos = new Vector3f(h).add(new Vector3f(dirRastro).mul(d)).add(new Vector3f(e1).mul((float) Math.cos(ang) * lado))
				.add(new Vector3f(e2).mul((float) Math.sin(ang) * lado));
			float parpadeo = 0.55F + 0.45F * (float) Math.sin(t * (9.0F + 14.0F * h3) + i * 2.1F);
			float a = (1.0F - ciclo) * (1.0F - ciclo) * parpadeo;
			float tamChispa = r * (0.05F + 0.1F * h2) * (1.0F - 0.6F * ciclo);
			cartel(pos, tamChispa * 3.0F, camara, 1.0F, 0.55F + 0.35F * (1.0F - ciclo), 0.18F + 0.4F * (1.0F - ciclo) * (1.0F - ciclo), Math.min(1.0F, a * 1.4F));
		}
	}

	private static void cartel(Vector3f c, float r, Camera cam, float cr, float cg, float cb, float a) {
		Vector3f iz = new Vector3f(cam.getDiagonalPlane()).mul(r);
		Vector3f ar = new Vector3f(cam.getVerticalPlane()).mul(r);
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		b.vertex(c.x + iz.x - ar.x, c.y + iz.y - ar.y, c.z + iz.z - ar.z).color(cr, cg, cb, a).texture(0.0F, 0.0F);
		b.vertex(c.x - iz.x - ar.x, c.y - iz.y - ar.y, c.z - iz.z - ar.z).color(cr, cg, cb, a).texture(1.0F, 0.0F);
		b.vertex(c.x - iz.x + ar.x, c.y - iz.y + ar.y, c.z - iz.z + ar.z).color(cr, cg, cb, a).texture(1.0F, 1.0F);
		b.vertex(c.x + iz.x + ar.x, c.y + iz.y + ar.y, c.z + iz.z + ar.z).color(cr, cg, cb, a).texture(0.0F, 1.0F);
		BufferRenderer.drawWithGlobalProgram(b.end());
	}

	/** Un color plano sobre toda la pantalla. */
	private static void plano(float r, float g, float bl, float a, boolean sumar) {
		Matrix4f proy = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter orden = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorter.BY_Z);
		RenderSystem.disableDepthTest();
		usar(6.0F, 0.0F, 0.0F, sumar);
		BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		b.vertex(-1.0F, -1.0F, 0.0F).color(r, g, bl, a).texture(0.0F, 0.0F);
		b.vertex(1.0F, -1.0F, 0.0F).color(r, g, bl, a).texture(1.0F, 0.0F);
		b.vertex(1.0F, 1.0F, 0.0F).color(r, g, bl, a).texture(1.0F, 1.0F);
		b.vertex(-1.0F, 1.0F, 0.0F).color(r, g, bl, a).texture(0.0F, 1.0F);
		BufferRenderer.drawWithGlobalProgram(b.end());
		RenderSystem.enableDepthTest();
		mv.popMatrix();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(proy, orden);
	}

	/** Una bocanada de humo o fuego: nace, crece y se va; la estela son muchas de estas a lo largo del camino. */
	private static final class Bocanada {
		final double x0;
		final double y0;
		final double z0;
		final float vx;
		final float vy;
		final float vz;
		final float tam0;
		final float tam1;
		final float calor0;
		final float osc;
		final float tauCalor;
		final float semilla;
		final float opacidad;
		final float dura;
		int met = -1;
		long fin = 0L;
		boolean estela;
		final long nace = System.nanoTime();

		Bocanada(double x, double y, double z, float vx, float vy, float vz, float tam0, float tam1, float calor0, float osc, float tauCalor,
			float semilla, float opacidad, float dura) {
			this.dura = dura;
			this.x0 = x;
			this.y0 = y;
			this.z0 = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.tam0 = tam0;
			this.tam1 = tam1;
			this.calor0 = calor0;
			this.osc = osc;
			this.tauCalor = tauCalor;
			this.semilla = semilla;
			this.opacidad = opacidad;
		}

		float edad() {
			return (float) (System.nanoTime() - this.nace) / 1.0E9F;
		}

		void aniadir(List<float[]> lista, Vec3d cam) {
			float e = this.edad();
			float alfa = MathHelper.clamp(e / 0.15F, 0.0F, 1.0F) * (1.0F - suave((e - this.dura * 0.55F) / (this.dura * 0.45F))) * this.opacidad;
			if (alfa <= 0.004F) {
				return;
			}
			if (this.estela) {
				float g = MathHelper.clamp(e / 6.0F, 0.0F, 1.0F);
				float f = 0.55F * MathHelper.clamp(e / 10.0F, 0.0F, 1.0F);
				float ap = MathHelper.clamp(e / 0.06F, 0.0F, 1.0F);
				if (this.fin != 0L) {
					ap *= 1.0F - suave((float) (System.nanoTime() - this.fin) / 3.0E9F);
				}
				if (ap > 0.004F) {
					lista.add(new float[] {(float) (this.x0 + this.vx * e - cam.x), (float) (this.y0 + this.vy * e - cam.y),
						(float) (this.z0 + this.vz * e - cam.z), this.tam0 + (this.tam1 - this.tam0) * (float) Math.sqrt(g), f, this.semilla, 0.0F,
						ap * this.opacidad, 1.0F});
				}
			} else {
				float tam = this.tam0 + (this.tam1 - this.tam0) * (1.0F - (float) Math.exp(-e / 6.5));
				float calor = this.calor0 * (float) Math.exp(-e / this.tauCalor);
				float oscuro = Math.min(1.0F, this.osc + 0.45F * suave((e - 4.0F) / 18.0F));
				lista.add(new float[] {(float) (this.x0 + this.vx * e - cam.x), (float) (this.y0 + this.vy * e - cam.y),
					(float) (this.z0 + this.vz * e - cam.z), tam, calor, this.semilla, oscuro, alfa});
			}
		}
	}

	/** Lo que queda en el sitio de un choque: onda por el suelo, bola de luz, domo de polvo y brasas que suben. */
	private static final class Impacto {
		final Vec3d centro;
		final long nace = System.nanoTime();
		final float escala;
		final float semilla;
		final float[][] domo;
		final float[][] suelo;
		final float[][] brasas;

		Impacto(Vec3d centro, float escala) {
			this.centro = centro;
			this.escala = Math.max(0.5F, escala);
			java.util.Random r = new java.util.Random(Double.doubleToLongBits(centro.x * 31.0 + centro.z * 17.0) ^ System.nanoTime());
			this.semilla = r.nextFloat() * 50.0F;
			this.domo = new float[20][];
			for (int i = 0; i < this.domo.length; i++) {
				double u = 0.1 + 0.9 * r.nextDouble();
				double th = r.nextDouble() * Math.PI * 2.0;
				double sq = Math.sqrt(1.0 - u * u);
				float fr = (float) Math.cbrt(r.nextDouble());
				this.domo[i] = new float[] {(float) (sq * Math.cos(th)), (float) u, (float) (sq * Math.sin(th)), fr, 14.0F + r.nextFloat() * 10.0F, r.nextFloat()};
			}
			this.suelo = new float[26][];
			for (int i = 0; i < this.suelo.length; i++) {
				this.suelo[i] = new float[] {r.nextFloat() * 6.283F, 0.3F + 0.7F * (float) Math.sqrt(r.nextFloat()), r.nextFloat() * 3.0F,
					16.0F + r.nextFloat() * 12.0F, r.nextFloat()};
			}
			this.brasas = new float[70][];
			for (int i = 0; i < this.brasas.length; i++) {
				double th = r.nextDouble() * Math.PI * 2.0;
				double d = 4.0 + 66.0 * Math.sqrt(r.nextDouble());
				this.brasas[i] = new float[] {(float) (Math.cos(th) * d), 1.0F + r.nextFloat() * 30.0F, (float) (Math.sin(th) * d), 1.0F + r.nextFloat() * 3.0F,
					r.nextFloat() * 6.28F, 0.5F + r.nextFloat()};
			}
		}

		float edad() {
			return (float) (System.nanoTime() - this.nace) / 1.0E9F;
		}

		private float alfa(float e) {
			return MathHelper.clamp(e / 0.2F, 0.0F, 1.0F) * (1.0F - suave((e - 13.0F) / 11.0F));
		}

		/** La onda por el suelo y la bola de luz (lo de más abajo, antes de las bocanadas). */
		void fondo(Vec3d cam, Camera camara, float t) {
			float e = this.edad();
			float s = this.escala;
			float cx = (float) (this.centro.x - cam.x);
			float cy = (float) (this.centro.y - cam.y);
			float cz = (float) (this.centro.z - cam.z);
			RenderSystem.depthMask(false);
			RenderSystem.disableCull();
			float onda = 120.0F * s * (1.0F - (float) Math.exp(-e / 1.2));
			float ondaAlfa = (1.0F - suave(e / 3.4F)) * 0.8F;
			if (ondaAlfa > 0.01F) {
				usar(7.0F, t, this.semilla, false);
				anilloSuelo(cx, cy + 0.6F, cz, Math.max(0.0F, onda - 10.0F * s), onda, ondaAlfa);
			}
			float bolaLuz = (1.0F - suave((e - 0.3F) / 3.2F)) * MathHelper.clamp(e / 0.08F, 0.0F, 1.0F);
			if (bolaLuz > 0.01F) {
				usar(8.0F, t, this.semilla, true);
				float rb = (14.0F + 46.0F * (1.0F - (float) Math.exp(-e / 0.6))) * s;
				cartel(new Vector3f(cx, cy + rb * 0.3F, cz), rb, camara, 1.0F, 1.0F, 1.0F, bolaLuz);
			}
		}

		/** Calidad mínima: un anillo plano que se abre por el suelo, un fogonazo y diez cubos de magma que saltan. */
		void minima(Vec3d cam, Camera camara, float t) {
			float e = this.edad();
			if (e > 3.2F) {
				return;
			}
			float s = Math.max(0.8F, this.escala);
			float cx = (float) (this.centro.x - cam.x);
			float cy = (float) (this.centro.y - cam.y);
			float cz = (float) (this.centro.z - cam.z);
			float k = MathHelper.clamp(e / 1.8F, 0.0F, 1.0F);
			if (k < 1.0F) {
				float r1 = (6.0F + 45.0F * s) * (1.0F - (float) Math.exp(-e / 0.7));
				RenderSystem.depthMask(false);
				Minima.colores(true);
				Minima.anillo(cx, cy + 0.6F, cz, new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f(0.0F, 0.0F, 1.0F), Math.max(0.0F, r1 - 4.0F * s), r1, 40,
					1.0F, 0.5F, 0.14F, (1.0F - k) * 0.85F);
			}
			if (e < 0.45F) {
				float rb = (10.0F + 30.0F * (1.0F - e / 0.45F)) * s;
				Minima.colores(true);
				Minima.disco(cx, cy + rb * 0.3F, cz, rb, new Vector3f(camara.getDiagonalPlane()), new Vector3f(camara.getVerticalPlane()), 1.0F, 0.75F, 0.35F,
					0.9F * (1.0F - e / 0.45F), true);
			}
			if (e < 2.6F) {
				float v0 = Minima.cuadroMagma(t);
				RenderSystem.enableDepthTest();
				RenderSystem.depthMask(true);
				Minima.textura(Minima.MAGMA, false);
				float vida = 1.0F - suave((e - 2.0F) / 0.6F);
				for (int i = 0; i < 10; i++) {
					float h1 = frac(i * 0.618034F + this.semilla * 0.1F);
					float h2 = frac(i * 0.7548776F + 0.3F + this.semilla * 0.05F);
					float ang = i * 0.628F + this.semilla;
					float hv = (7.0F + 9.0F * h1) * s;
					float vy = (14.0F + 12.0F * h2) * s;
					float lado = (0.7F + 0.5F * h1) * s;
					float x = cx + MathHelper.cos(ang) * hv * e;
					float z = cz + MathHelper.sin(ang) * hv * e;
					float y = Math.max(cy + lado, cy + 1.0F + vy * e - 14.0F * e * e);
					Minima.cubo(x, y, z, lado, e * 5.0F + i, e * 4.0F, v0, v0 + 0.25F, 1.0F, 1.0F, 1.0F, vida);
				}
				RenderSystem.depthMask(false);
			}
		}

		/** El domo de polvo, la nube del suelo y las brasas, como bocanadas para el dibujo ordenado. */
		void bocanadas(List<float[]> lista, Vec3d cam) {
			float e = this.edad();
			float s = this.escala;
			float al = this.alfa(e);
			if (al <= 0.004F) {
				return;
			}
			float q = cantidad();
			float grande = AGRANDA[calidad()];
			float cx = (float) (this.centro.x - cam.x);
			float cy = (float) (this.centro.y - cam.y);
			float cz = (float) (this.centro.z - cam.z);
			float calor = (float) Math.exp(-e / 9.0);
			float osc = 0.04F + 0.32F * suave(e / 20.0F);
			float radio = 6.0F + 20.0F * s * (1.0F - (float) Math.exp(-e / 3.2F));
			int nd = Math.max(5, Math.round(this.domo.length * q));
			for (int i = 0; i < nd; i++) {
				float[] f = this.domo[i];
				float rr = radio * f[3];
				lista.add(new float[] {cx + f[0] * rr, cy + 2.0F + f[1] * rr * 0.55F + e * 0.2F, cz + f[2] * rr, f[4] * s * (0.55F + 0.02F * e) * grande,
					calor * (1.0F - 0.5F * f[3]), f[5], osc, al * 0.16F});
			}
			float rg = 6.0F + 28.0F * s * (1.0F - (float) Math.exp(-e / 2.4F));
			int ns = Math.max(6, Math.round(this.suelo.length * q));
			for (int i = 0; i < ns; i++) {
				float[] f = this.suelo[i];
				float rr = rg * f[1];
				lista.add(new float[] {cx + MathHelper.cos(f[0] + e * 0.03F) * rr, cy + 2.0F + f[2] * s * 0.6F, cz + MathHelper.sin(f[0] + e * 0.03F) * rr,
					f[3] * s * (0.5F + 0.02F * e) * grande, calor * 0.5F, f[4], osc + 0.05F, al * 0.17F});
			}
			float fb = al * (1.0F - suave((e - 12.0F) / 10.0F)) * MathHelper.clamp(e / 0.8F, 0.0F, 1.0F);
			if (fb > 0.01F) {
				int nb = Math.max(10, Math.round(this.brasas.length * q));
				for (int i = 0; i < nb; i++) {
					float[] f = this.brasas[i];
					float par = 0.55F + 0.45F * MathHelper.sin(e * 5.0F * f[5] + f[4]);
					float alt = f[1] + f[3] * e;
					lista.add(new float[] {cx + f[0] + MathHelper.sin(e * 0.7F + f[4]) * 2.0F, cy + alt, cz + f[2] + MathHelper.cos(e * 0.6F + f[4]) * 2.0F,
						0.3F * (0.6F + 0.6F * f[5]), 1.0F, f[4] * 0.1F, 0.0F, fb * par});
				}
			}
		}

		private static void anilloSuelo(float cx, float cy, float cz, float r0, float r1, float a) {
			BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
			int n = calidad() == 0 ? 32 : 64;
			for (int i = 0; i < n; i++) {
				float a0 = (float) (Math.PI * 2) * i / n;
				float a1 = (float) (Math.PI * 2) * (i + 1) / n;
				float u0 = (float) i / n;
				float u1 = (float) (i + 1) / n;
				b.vertex(cx + MathHelper.cos(a0) * r0, cy, cz + MathHelper.sin(a0) * r0).color(1.0F, 1.0F, 1.0F, a).texture(u0, 0.0F);
				b.vertex(cx + MathHelper.cos(a1) * r0, cy, cz + MathHelper.sin(a1) * r0).color(1.0F, 1.0F, 1.0F, a).texture(u1, 0.0F);
				b.vertex(cx + MathHelper.cos(a1) * r1, cy + 1.5F, cz + MathHelper.sin(a1) * r1).color(1.0F, 1.0F, 1.0F, a).texture(u1, 1.0F);
				b.vertex(cx + MathHelper.cos(a0) * r1, cy + 1.5F, cz + MathHelper.sin(a0) * r1).color(1.0F, 1.0F, 1.0F, a).texture(u0, 1.0F);
			}
			BufferRenderer.drawWithGlobalProgram(b.end());
		}
	}
}
