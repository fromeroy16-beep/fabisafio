package fabisafio.cliente.agujero;

import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.cliente.Opciones;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El cielo del agujero negro (nebulosas, galaxia, estrellas grandes y constelaciones) se calcula UNA vez, repartido en varios
 * fotogramas, en dos texturas (cada una un atlas de 3x2 caras de un cubo). Después cada fotograma solo las lee. Con calidad
 * baja las texturas son la mitad de grandes.
 */
public final class CieloBake {
	private static final Logger LOG = LoggerFactory.getLogger("fabisafio");
	private static final int RES_NEBULOSA = 768;
	private static final int RES_CONSTELACIONES = 1024;
	private static final int CARAS = 12;
	private static ShaderProgram shader;
	private static Framebuffer nebulosa;
	private static Framebuffer constelaciones;
	private static int hechas;
	private static boolean fallo;
	private static int resNeb = RES_NEBULOSA;
	private static int resCon = RES_CONSTELACIONES;

	private CieloBake() {
	}

	public static void shader(ShaderProgram s) {
		shader = s;
		fallo = false;
		liberar();
	}

	public static boolean listo() {
		return hechas >= CARAS && nebulosa != null && constelaciones != null;
	}

	public static boolean fallo() {
		return fallo;
	}

	public static Framebuffer nebulosa() {
		return nebulosa;
	}

	public static Framebuffer constelaciones() {
		return constelaciones;
	}

	private static float escala() {
		return Opciones.calidad == 0 ? 0.5F : 1.0F;
	}

	/** Hornea una cara más. Devuelve true cuando ya está todo listo. */
	public static boolean avanzar() {
		if (nebulosa != null && Math.round(RES_NEBULOSA * escala()) != resNeb) {
			liberar();
		}
		if (listo()) {
			return true;
		}
		if (shader == null || fallo) {
			return false;
		}
		try {
			if (nebulosa == null) {
				resNeb = Math.round(RES_NEBULOSA * escala());
				resCon = Math.round(RES_CONSTELACIONES * escala());
				nebulosa = crear(resNeb * 3, resNeb * 2);
				constelaciones = crear(resCon * 3, resCon * 2);
				hechas = 0;
			}
			boolean esNebulosa = hechas < 6;
			int cara = hechas % 6;
			int res = esNebulosa ? resNeb : resCon;
			dibujarCara(esNebulosa ? nebulosa : constelaciones, res, cara, esNebulosa ? 0.0F : 1.0F);
			hechas++;
		} catch (RuntimeException ex) {
			LOG.warn("No se pudo hornear el cielo del agujero negro", ex);
			fallo = true;
			liberar();
		}
		return listo();
	}

	public static void liberar() {
		if (nebulosa != null) {
			nebulosa.delete();
			nebulosa = null;
		}
		if (constelaciones != null) {
			constelaciones.delete();
			constelaciones = null;
		}
		hechas = 0;
	}

	private static Framebuffer crear(int ancho, int alto) {
		Framebuffer t = new SimpleFramebuffer(ancho, alto, false, MinecraftClient.IS_SYSTEM_MAC);
		t.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
		t.clear(MinecraftClient.IS_SYSTEM_MAC);
		t.setTexFilter(GL11.GL_LINEAR);
		return t;
	}

	private static void dibujarCara(Framebuffer destino, int res, int cara, float modo) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ShaderProgram sh = shader;
		sh.getUniformOrDefault("Cara").set((float) cara);
		sh.getUniformOrDefault("Modo").set(modo);
		destino.beginWrite(false);
		RenderSystem.viewport(cara % 3 * res, cara / 3 * res, res, res);
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		RenderSystem.setShader(() -> sh);
		try {
			BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
			b.vertex(-1.0F, -1.0F, 0.0F);
			b.vertex(1.0F, -1.0F, 0.0F);
			b.vertex(1.0F, 1.0F, 0.0F);
			b.vertex(-1.0F, 1.0F, 0.0F);
			BufferRenderer.drawWithGlobalProgram(b.end());
		} finally {
			mc.getFramebuffer().beginWrite(true);
			RenderSystem.enableCull();
			RenderSystem.depthMask(true);
			RenderSystem.enableDepthTest();
		}
	}
}
