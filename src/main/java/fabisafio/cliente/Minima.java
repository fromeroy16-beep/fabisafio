package fabisafio.cliente;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/**
 * Calidad "Mínima" de los efectos grandes: solo formas simples (cubos, esferas de pocas caras, discos y anillos) con los shaders de
 * Minecraft de siempre y texturas del propio juego. Sin shaders propios, sin texturas ni framebuffers extra: casi no cuesta fps ni RAM.
 * Los tres eventos (meteoritos, supernova, agujero negro) usan estos ayudantes cuando {@link Opciones#minima()}.
 */
public final class Minima {
	/** Textura del bloque de magma de Minecraft (4 cuadros de 16×16 apilados). */
	public static final Identifier MAGMA = Identifier.of("minecraft", "textures/block/magma.png");
	/** Textura del bloque de luz de hongo, naranja y brillante: la superficie de la estrella. */
	public static final Identifier ESTRELLA = Identifier.of("minecraft", "textures/block/shroomlight.png");
	private static final float[][] CARAS = {
		{-1, 1, -1, 1, 1, -1, 1, 1, 1, -1, 1, 1},
		{-1, -1, -1, -1, -1, 1, 1, -1, 1, 1, -1, -1},
		{-1, -1, -1, 1, -1, -1, 1, 1, -1, -1, 1, -1},
		{1, -1, 1, -1, -1, 1, -1, 1, 1, 1, 1, 1},
		{-1, -1, 1, -1, -1, -1, -1, 1, -1, -1, 1, 1},
		{1, -1, -1, 1, -1, 1, 1, 1, 1, 1, 1, -1}};

	private Minima() {
	}

	public static boolean activo() {
		return Opciones.calidad == Opciones.MINIMA;
	}

	private static void mezcla(boolean sumar) {
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.enableBlend();
		if (sumar) {
			RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
		} else {
			RenderSystem.defaultBlendFunc();
		}
		RenderSystem.disableCull();
	}

	/** Prepara el dibujo de formas de un solo color (con transparencia). {@code sumar} = brilla sobre lo de detrás. */
	public static void colores(boolean sumar) {
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		mezcla(sumar);
	}

	/** Prepara el dibujo de formas con una textura del juego. */
	public static void textura(Identifier t, boolean sumar) {
		RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
		RenderSystem.setShaderTexture(0, t);
		mezcla(sumar);
	}

	/** Cuadro de la animación del magma (0..3), sube con el tiempo. */
	public static float cuadroMagma(float t) {
		return ((int) (t * 3.0F) & 3) * 0.25F;
	}

	/** Un cubo con textura (alto de textura de {@code v0} a {@code v1}), girado. Usar después de {@link #textura}. */
	public static void cubo(float cx, float cy, float cz, float mitad, float giroY, float giroX, float v0, float v1, float r, float g, float b, float a) {
		Matrix4f m = new Matrix4f().translation(cx, cy, cz).rotateY(giroY).rotateX(giroX).scale(mitad);
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		for (float[] c : CARAS) {
			bb.vertex(m, c[0], c[1], c[2]).texture(0.0F, v0).color(r, g, b, a);
			bb.vertex(m, c[3], c[4], c[5]).texture(1.0F, v0).color(r, g, b, a);
			bb.vertex(m, c[6], c[7], c[8]).texture(1.0F, v1).color(r, g, b, a);
			bb.vertex(m, c[9], c[10], c[11]).texture(0.0F, v1).color(r, g, b, a);
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	/** Una esfera con textura (se repite 4 veces alrededor). Usar después de {@link #textura}. */
	public static void esferaTextura(float cx, float cy, float cz, float radio, int lat, float desplazaU, float r, float g, float b, float a) {
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		int lon = lat * 2;
		for (int i = 0; i < lat; i++) {
			float a0 = (float) Math.PI * i / lat;
			float a1 = (float) Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				float b0 = (float) (Math.PI * 2) * j / lon;
				float b1 = (float) (Math.PI * 2) * (j + 1) / lon;
				float u0 = 4.0F * j / lon + desplazaU;
				float u1 = 4.0F * (j + 1) / lon + desplazaU;
				float v0 = 2.0F * i / lat;
				float v1 = 2.0F * (i + 1) / lat;
				punto(bb, cx, cy, cz, radio, a0, b0).texture(u0, v0).color(r, g, b, a);
				punto(bb, cx, cy, cz, radio, a0, b1).texture(u1, v0).color(r, g, b, a);
				punto(bb, cx, cy, cz, radio, a1, b1).texture(u1, v1).color(r, g, b, a);
				punto(bb, cx, cy, cz, radio, a1, b0).texture(u0, v1).color(r, g, b, a);
			}
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	/** Una esfera lisa y transparente. Usar después de {@link #colores}. */
	public static void esferaColor(float cx, float cy, float cz, float radio, int lat, float r, float g, float b, float a) {
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		int lon = lat * 2;
		for (int i = 0; i < lat; i++) {
			float a0 = (float) Math.PI * i / lat;
			float a1 = (float) Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				float b0 = (float) (Math.PI * 2) * j / lon;
				float b1 = (float) (Math.PI * 2) * (j + 1) / lon;
				punto(bb, cx, cy, cz, radio, a0, b0).color(r, g, b, a);
				punto(bb, cx, cy, cz, radio, a0, b1).color(r, g, b, a);
				punto(bb, cx, cy, cz, radio, a1, b1).color(r, g, b, a);
				punto(bb, cx, cy, cz, radio, a1, b0).color(r, g, b, a);
			}
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	private static VertexConsumer punto(BufferBuilder bb, float cx, float cy, float cz, float r, float a, float b) {
		return bb.vertex(cx + r * MathHelper.sin(a) * MathHelper.cos(b), cy + r * MathHelper.cos(a), cz + r * MathHelper.sin(a) * MathHelper.sin(b));
	}

	/**
	 * Un disco que mira a la cámara ({@code der} y {@code arr} son sus dos ejes). {@code suave}: el centro tiene toda la opacidad y el
	 * borde ninguna (un resplandor); si no, es un disco liso. Usar después de {@link #colores}.
	 */
	public static void disco(float cx, float cy, float cz, float radio, Vector3f der, Vector3f arr, float r, float g, float b, float a, boolean suave) {
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
		bb.vertex(cx, cy, cz).color(r, g, b, a);
		int n = 20;
		for (int i = 0; i <= n; i++) {
			float th = (float) (Math.PI * 2) * i / n;
			float c = MathHelper.cos(th) * radio;
			float s = MathHelper.sin(th) * radio;
			bb.vertex(cx + der.x * c + arr.x * s, cy + der.y * c + arr.y * s, cz + der.z * c + arr.z * s).color(r, g, b, suave ? 0.0F : a);
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	/** Un anillo plano entre dos radios; {@code e1} y {@code e2} son los ejes de su plano. Usar después de {@link #colores}. */
	public static void anillo(float cx, float cy, float cz, Vector3f e1, Vector3f e2, float r0, float r1, int pasos, float r, float g, float b, float a) {
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		for (int i = 0; i < pasos; i++) {
			float t0 = (float) (Math.PI * 2) * i / pasos;
			float t1 = (float) (Math.PI * 2) * (i + 1) / pasos;
			float c0 = MathHelper.cos(t0);
			float s0 = MathHelper.sin(t0);
			float c1 = MathHelper.cos(t1);
			float s1 = MathHelper.sin(t1);
			bb.vertex(cx + (e1.x * c0 + e2.x * s0) * r0, cy + (e1.y * c0 + e2.y * s0) * r0, cz + (e1.z * c0 + e2.z * s0) * r0).color(r, g, b, a);
			bb.vertex(cx + (e1.x * c0 + e2.x * s0) * r1, cy + (e1.y * c0 + e2.y * s0) * r1, cz + (e1.z * c0 + e2.z * s0) * r1).color(r, g, b, a);
			bb.vertex(cx + (e1.x * c1 + e2.x * s1) * r1, cy + (e1.y * c1 + e2.y * s1) * r1, cz + (e1.z * c1 + e2.z * s1) * r1).color(r, g, b, a);
			bb.vertex(cx + (e1.x * c1 + e2.x * s1) * r0, cy + (e1.y * c1 + e2.y * s1) * r0, cz + (e1.z * c1 + e2.z * s1) * r0).color(r, g, b, a);
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	/** Un cielo de un cubo grande con degradado: arriba un color, abajo otro. Usar después de {@link #colores}. */
	public static void cielo(float s, float[] arriba, float[] abajo, float a) {
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		for (float[] c : CARAS) {
			for (int k = 0; k < 12; k += 3) {
				float[] col = c[k + 1] > 0.0F ? arriba : abajo;
				bb.vertex(c[k] * s, c[k + 1] * s, c[k + 2] * s).color(col[0], col[1], col[2], a);
			}
		}
		BufferRenderer.drawWithGlobalProgram(bb.end());
	}

	/** Un color sobre toda la pantalla. modo: 0 = normal, 1 = suma luz, 2 = multiplica (oscurece). */
	public static void plano(float r, float g, float b, float a, int modo) {
		Matrix4f proyAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorter.BY_Z);
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.enableBlend();
		if (modo == 1) {
			RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
		} else if (modo == 2) {
			RenderSystem.blendFunc(GlStateManager.SrcFactor.DST_COLOR, GlStateManager.DstFactor.ZERO);
		} else {
			RenderSystem.defaultBlendFunc();
		}
		RenderSystem.disableDepthTest();
		RenderSystem.disableCull();
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		bb.vertex(-1.0F, -1.0F, 0.0F).color(r, g, b, a);
		bb.vertex(1.0F, -1.0F, 0.0F).color(r, g, b, a);
		bb.vertex(1.0F, 1.0F, 0.0F).color(r, g, b, a);
		bb.vertex(-1.0F, 1.0F, 0.0F).color(r, g, b, a);
		BufferRenderer.drawWithGlobalProgram(bb.end());
		RenderSystem.enableDepthTest();
		RenderSystem.defaultBlendFunc();
		mv.popMatrix();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.setProjectionMatrix(proyAntes, ordenAntes);
	}
}
