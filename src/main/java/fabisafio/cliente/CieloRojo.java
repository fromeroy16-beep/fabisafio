package fabisafio.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DimensionEffects;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Cielo rojo del Momento Peñis: la tormenta roja del prototipo (shader cielo_penis, igual que cielo_reviil) que tapa el
 * cielo en 11,76 s con su retumbo, la niebla que se vuelve roja oscura y, al acabar, se despeja en 10 s.
 * Sin la grieta ni la cabeza de Reviil.
 */
public final class CieloRojo {
	private static final SoundEvent RETUMBO = SoundEvent.of(Identifier.of("fabisafio", "momento_penis.calma"));
	private static final float EXTIENDE = 11.75722F;
	private static final float CUBRE_TODO = 3.3F;
	private static final float RETIRA = 10.0F;
	private static ShaderProgram shader;
	private static long desde = -1L;
	private static long acaba = -1L;
	private static float cubreAlAcabar;
	private static float bordeGiro;
	private static float tormentaSemilla;
	private static float angulo;
	private static float semilla;
	private static SoundInstance retumbo;
	private static SoundInstance despeja;
	private static VertexBuffer cuboVbo;
	private static float cuboLado = -1.0F;

	private CieloRojo() {
	}

	public static void shader(ShaderProgram s) {
		shader = s;
	}

	static void recibir(int valor) {
		long ahora = System.nanoTime();
		if (valor >= 0) {
			if (desde < 0L || acaba >= 0L) {
				angulo = (float) (Math.random() * Math.PI * 2.0);
				semilla = (float) (Math.random() * 100.0);
				bordeGiro = (float) (Math.random() * Math.PI * 2.0);
				tormentaSemilla = (float) (Math.random() * 50.0);
			}
			pararSonidos();
			desde = ahora - valor * 1_000_000_000L;
			acaba = -1L;
			if (valor < EXTIENDE) {
				retumbo = seguir(RETUMBO, CieloRojo::volumenRetumbo);
			}
		} else if (desde >= 0L && acaba < 0L) {
			cubreAlAcabar = cubre(segundos(ahora));
			acaba = ahora;
			parar(retumbo);
			retumbo = null;
		}
	}

	/** El cielo está rojo (o poniéndose rojo). */
	public static boolean puesto() {
		return desde >= 0L && acaba < 0L;
	}

	static void limpiar() {
		desde = -1L;
		acaba = -1L;
		pararSonidos();
	}

	static void tick() {
		if (desde < 0L) {
			return;
		}
		float f = acabando(System.nanoTime());
		if (f >= 0.0F) {
			if (despeja == null && cubreAlAcabar > 0.0F) {
				despeja = seguir(RETUMBO, CieloRojo::volumenDespeja);
			}
			if (f > (cubreAlAcabar > 0.0F ? RETIRA : 0.0F)) {
				desde = -1L;
				acaba = -1L;
				pararSonidos();
			}
		}
	}

	public static boolean visible() {
		return desde >= 0L;
	}

	// ============ curvas (copiadas del prototipo) ============

	private static float suave(float x) {
		x = Math.max(0.0F, Math.min(1.0F, x));
		return x * x * (3.0F - 2.0F * x);
	}

	private static float avance(float x) {
		x = Math.max(0.0F, Math.min(1.0F, x));
		return (float) (x - 0.083 * (1.0 - Math.exp(-x / 0.083))) / 0.917F;
	}

	private static float cubre(float t) {
		return CUBRE_TODO * avance(t / EXTIENDE);
	}

	private static float segundos(long ahora) {
		return desde < 0L ? 0.0F : (ahora - desde) / 1.0E9F;
	}

	private static float acabando(long ahora) {
		return acaba >= 0L ? (ahora - acaba) / 1.0E9F : -1.0F;
	}

	private static float cubreAcabando(float f) {
		return cubreAlAcabar * (1.0F - avance(f / RETIRA));
	}

	/**
	 * Volumen de la música al terminar: se apaga junto con el cielo que se despeja, como en el prototipo (la música del
	 * cielo va con el borde de la tormenta). 1 al empezar a despejarse y 0 a los ~2,7 s, cuando entra el retumbo.
	 */
	static float apagaMusica(float f) {
		return suave((CUBRE_TODO * (1.0F - avance(f / RETIRA)) - 2.6F) / 0.7F);
	}

	private static float cubreAhora() {
		long ahora = System.nanoTime();
		float f = acabando(ahora);
		return f >= 0.0F ? cubreAcabando(f) : cubre(segundos(ahora));
	}

	private static Float grave(float c) {
		return (0.4F + 0.6F * suave(c / 0.8F)) * (1.0F - suave((c - 2.6F) / 0.7F));
	}

	private static Float volumenRetumbo() {
		if (desde < 0L || acaba >= 0L) {
			return null;
		}
		float t = segundos(System.nanoTime());
		return t > EXTIENDE + 1.0F ? null : grave(cubre(t));
	}

	private static Float volumenDespeja() {
		long ahora = System.nanoTime();
		float f = acabando(ahora);
		return desde >= 0L && f >= 0.0F ? grave(cubreAcabando(f)) : null;
	}

	/** Color de la niebla: rojo casi negro cuando la tormenta ya tapó el cielo. */
	public static float[] niebla(float r, float g, float b) {
		if (!visible()) {
			return null;
		}
		float k = suave((cubreAhora() - 1.35F) / 0.9F);
		return k <= 0.0F ? null : new float[] {r + (0.06F - r) * k, g * (1.0F - k), b + (0.006F - b) * k};
	}

	// ============ sonidos ============

	private static SoundInstance seguir(SoundEvent e, Supplier<Float> volumen) {
		SoundInstance s = new SonidoMovil(e, false, volumen);
		MinecraftClient.getInstance().getSoundManager().play(s);
		return s;
	}

	private static void parar(SoundInstance s) {
		if (s != null) {
			MinecraftClient.getInstance().getSoundManager().stop(s);
		}
	}

	private static void pararSonidos() {
		parar(retumbo);
		parar(despeja);
		retumbo = null;
		despeja = null;
	}

	// ============ dibujo ============

	public static void alDibujarMundo(WorldRenderContext e) {
		ShaderProgram sh = shader;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (desde < 0L || sh == null || mc.world == null || mc.world.getDimensionEffects().getSkyType() != DimensionEffects.SkyType.NORMAL) {
			return;
		}
		Camera camara = e.camera();
		CameraSubmersionType dentro = camara.getSubmersionType();
		if (dentro == CameraSubmersionType.LAVA || dentro == CameraSubmersionType.POWDER_SNOW) {
			return;
		}
		long ahora = System.nanoTime();
		float cubre = cubreAhora();
		if (cubre <= 0.0F) {
			return;
		}
		Matrix4f vista = new Matrix4f()
			.rotateX(camara.getPitch() * (float) (Math.PI / 180.0))
			.rotateY((camara.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
		float lejos = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
		Matrix4f proyeccionAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		mc.getFramebuffer().beginWrite(true);
		RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mv.pushMatrix();
		mv.identity();
		mv.mul(vista);
		RenderSystem.applyModelViewMatrix();
		try {
			fijar(sh, "Tiempo", (ahora - desde) / 1.0E9F % 3600.0F);
			fijar(sh, "Cubre", cubre);
			fijar(sh, "Forma", bordeGiro, tormentaSemilla, 0.0F, 0.0F);
			fijar(sh, "GrietaForma", angulo, semilla, 0.0F, 0.0F);
			fijar(sh, "Grieta", 0.0F, 0.0F, 0.0F, 0.0F);
			RenderSystem.setShader(() -> sh);
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.depthMask(false);
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(515);
			RenderSystem.disableCull();
			boolean bajo = CieloReducido.empezar(mc);
			try {
				cubo(lejos * 0.3F, sh);
			} finally {
				if (bajo) {
					CieloReducido.terminar(mc, new Matrix4f(e.projectionMatrix()), CieloReducido.zCielo(mc));
				}
			}
		} finally {
			RenderSystem.enableCull();
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(515);
			RenderSystem.depthMask(true);
			RenderSystem.disableBlend();
			RenderSystem.defaultBlendFunc();
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(proyeccionAntes, ordenAntes);
		}
	}

	private static void cubo(float s, ShaderProgram sh) {
		if (cuboVbo == null || Math.abs(cuboLado - s) > 0.001F) {
			float[][] caras = {
				{-s, s, -s, s, s, -s, s, s, s, -s, s, s},
				{-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
				{-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s},
				{s, -s, s, -s, -s, s, -s, s, s, s, s, s},
				{-s, -s, s, -s, -s, -s, -s, s, -s, -s, s, s},
				{s, -s, -s, s, -s, s, s, s, s, s, s, -s}};
			BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
			for (float[] c : caras) {
				for (int k = 0; k < 12; k += 3) {
					b.vertex(c[k], c[k + 1], c[k + 2]);
				}
			}
			if (cuboVbo == null) {
				cuboVbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
			}
			cuboVbo.bind();
			cuboVbo.upload(b.end());
			cuboLado = s;
		} else {
			cuboVbo.bind();
		}
		cuboVbo.draw(new Matrix4f(RenderSystem.getModelViewMatrix()), new Matrix4f(RenderSystem.getProjectionMatrix()), sh);
		VertexBuffer.unbind();
	}

	private static void fijar(ShaderProgram sh, String nombre, float... v) {
		GlUniform u = sh.getUniform(nombre);
		if (u != null) {
			if (v.length == 4) {
				u.setAndFlip(v[0], v[1], v[2], v[3]);
			} else {
				u.set(v[0]);
			}
		}
	}
}
