package fabisafio.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DimensionEffects;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

/**
 * Cielo de noche rosado-morado con estrellas (el de la supernova, sin nubes), a elección de cada jugador.
 *
 * <p>Casi no cuesta nada: la nebulosa (lo único caro) se dibuja UNA vez, repartida en varios fotogramas, en una textura; después
 * cada fotograma solo lee esa textura y le suma las estrellas y la luna.
 */
public final class CieloMorado {
	private static final int ANCHO = 2048, ALTO = 1024, TIRAS = 8;
	/** Color del horizonte del cielo (para que la niebla del terreno se funda con él). */
	private static final float[] HORIZONTE = {0.36F, 0.10F, 0.24F};

	private static ShaderProgram shader;
	private static SimpleFramebuffer bake;
	private static ShaderProgram horneadoCon;
	private static int tira;

	private CieloMorado() {
	}

	public static void registrarShader(CoreShaderRegistrationCallback.RegistrationContext ctx) throws java.io.IOException {
		ctx.register(Identifier.of("fabisafio", "cielo_morado"), VertexFormats.POSITION_TEXTURE_COLOR, s -> shader = s);
	}

	private static boolean overworld(ClientWorld w) {
		return w != null && w.getDimensionEffects().getSkyType() == DimensionEffects.SkyType.NORMAL;
	}

	/** El jugador eligió el cielo morado y está en el Overworld: sin nubes de Minecraft. */
	public static boolean sinNubes() {
		return Opciones.cieloMorado && overworld(MinecraftClient.getInstance().world);
	}

	/** 0 de día ... 1 de noche cerrada (y 0 con lluvia o si no corresponde). */
	public static float noche(float pt) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientWorld w = mc.world;
		if (!Opciones.cieloMorado || !overworld(w) || CieloRojo.visible() || fabisafio.cliente.agujero.AgujeroCliente.nivel() > 0.0F) {
			return 0.0F;
		}
		float a = Math.max(0.0F, Math.min(1.0F, (0.02F - sol(w, pt)[1]) / 0.22F));
		a = a * a * (3.0F - 2.0F * a);
		return a * (1.0F - w.getRainGradient(pt));
	}

	/** Dirección del sol en el mundo (la luna es la contraria). */
	private static float[] sol(ClientWorld w, float pt) {
		double ang = w.getSkyAngle(pt) * (Math.PI * 2.0);
		return new float[] {(float) -Math.sin(ang), (float) Math.cos(ang), 0.0F};
	}

	/** La niebla del terreno se tiñe del color del horizonte para que no haya una franja oscura al fondo. */
	public static float[] niebla(float r, float g, float b, float pt) {
		float n = noche(pt);
		if (n <= 0.001F || MinecraftClient.getInstance().gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.NONE) {
			return null;
		}
		float k = n * 0.92F;
		return new float[] {MathHelper.lerp(k, r, HORIZONTE[0]), MathHelper.lerp(k, g, HORIZONTE[1]), MathHelper.lerp(k, b, HORIZONTE[2])};
	}

	public static void alDibujarMundo(WorldRenderContext e) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ShaderProgram sh = shader;
		if (sh == null || mc.world == null || !Opciones.cieloMorado || !overworld(mc.world)) {
			return;
		}
		float pt = e.tickCounter().getTickDelta(false);
		float alfa = noche(pt);
		if (alfa <= 0.002F) {
			return;
		}
		Camera camara = e.camera();
		if (camara.getSubmersionType() != CameraSubmersionType.NONE) {
			return;
		}
		if (!hornear(mc, sh)) {
			return;
		}
		float[] sol = sol(mc.world, pt);
		Matrix4f vista = new Matrix4f()
			.rotateX(camara.getPitch() * (float) (Math.PI / 180.0))
			.rotateY((camara.getYaw() + 180.0F) * (float) (Math.PI / 180.0));
		float lejos = mc.options.getClampedViewDistance() * 16.0F * 4.0F;
		Matrix4f proyeccionAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mc.getFramebuffer().beginWrite(true);
		RenderSystem.setProjectionMatrix(new Matrix4f(e.projectionMatrix()), VertexSorter.BY_DISTANCE);
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		try {
			RenderSystem.setShader(() -> sh);
			RenderSystem.setShaderTexture(0, bake.getColorAttachment());
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.depthMask(false);
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(515);
			RenderSystem.disableCull();
			fijar(sh, "Mode", 1.0F);
			fijar(sh, "Time", (float) (mc.world.getTime() % 72000L) / 20.0F + (pt / 20.0F));
			fijar(sh, "Alpha", alfa);
			sh.getUniformOrDefault("MoonDir").set(-sol[0], -sol[1], -sol[2]);
			fijar(sh, "MoonPhase", (float) mc.world.getMoonPhase());
			esfera(vista, lejos * 0.7F);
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

	private static void fijar(ShaderProgram sh, String nombre, float v) {
		sh.getUniformOrDefault(nombre).set(v);
	}

	/** Dibuja la nebulosa en la textura, una tira por fotograma. Devuelve true cuando ya está lista. */
	private static boolean hornear(MinecraftClient mc, ShaderProgram sh) {
		if (bake != null && horneadoCon == sh && tira >= TIRAS) {
			return true;
		}
		if (bake == null) {
			bake = new SimpleFramebuffer(ANCHO, ALTO, false, MinecraftClient.IS_SYSTEM_MAC);
			bake.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
			bake.clear(MinecraftClient.IS_SYSTEM_MAC);
			bake.setTexFilter(GL11.GL_LINEAR);
			horneadoCon = null;
		}
		if (horneadoCon != sh) {
			horneadoCon = sh;
			tira = 0;
		}
		Matrix4f proyeccionAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		bake.beginWrite(true);
		RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 1.0F, 0.0F, 1.0F, -1.0F, 1.0F), VertexSorter.BY_Z);
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		try {
			RenderSystem.setShader(() -> sh);
			RenderSystem.setShaderTexture(0, Identifier.of("minecraft", "textures/misc/white.png"));
			RenderSystem.disableBlend();
			RenderSystem.disableDepthTest();
			RenderSystem.disableCull();
			fijar(sh, "Mode", 0.0F);
			fijar(sh, "Time", 0.0F);
			fijar(sh, "Alpha", 1.0F);
			float y0 = (float) tira / TIRAS, y1 = (float) (tira + 1) / TIRAS;
			BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
			bb.vertex(0.0F, y0, 0.0F).texture(0.0F, y0).color(1.0F, 1.0F, 1.0F, 1.0F);
			bb.vertex(0.0F, y1, 0.0F).texture(0.0F, y1).color(1.0F, 1.0F, 1.0F, 1.0F);
			bb.vertex(1.0F, y1, 0.0F).texture(1.0F, y1).color(1.0F, 1.0F, 1.0F, 1.0F);
			bb.vertex(1.0F, y0, 0.0F).texture(1.0F, y0).color(1.0F, 1.0F, 1.0F, 1.0F);
			BufferRenderer.drawWithGlobalProgram(bb.end());
			tira++;
		} finally {
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(proyeccionAntes, ordenAntes);
			RenderSystem.enableDepthTest();
			mc.getFramebuffer().beginWrite(true);
		}
		return false;
	}

	/** Esfera por dentro, con UV = (longitud, colatitud) como la de la supernova. */
	private static void esfera(Matrix4f m, float r) {
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		int lat = 24, lon = 48;
		for (int i = 0; i < lat; i++) {
			float a0 = (float) Math.PI * i / lat;
			float a1 = (float) Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				float b0 = (float) (Math.PI * 2) * j / lon;
				float b1 = (float) (Math.PI * 2) * (j + 1) / lon;
				vert(bb, m, r, a0, b0);
				vert(bb, m, r, a1, b0);
				vert(bb, m, r, a1, b1);
				vert(bb, m, r, a0, b1);
			}
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	private static void vert(BufferBuilder bb, Matrix4f m, float r, float a, float b) {
		float nx = MathHelper.sin(a) * MathHelper.cos(b);
		float ny = MathHelper.cos(a);
		float nz = MathHelper.sin(a) * MathHelper.sin(b);
		bb.vertex(m, nx * r, ny * r, nz * r).texture(b / (float) (Math.PI * 2), a / (float) Math.PI).color(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
