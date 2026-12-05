package fabisafio.cliente;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

/**
 * Calidad "Baja" de los efectos: los cielos grandes (supernova, meteoritos, cielo rojo del Peñis) se dibujan a la mitad de
 * resolución en una textura y se estiran sobre la pantalla (4 veces menos píxeles que calcular). Los cielos son suaves, así que
 * casi no se nota, y es lo que más alivia a una gráfica integrada. Con calidad media o alta no cambia nada.
 *
 * <p>Uso: {@code boolean bajo = empezar(mc);} dibujar el cielo como siempre; {@code if (bajo) terminar(mc, proyeccion, zVista);}.
 * Sirve para un cielo de una sola pasada (el resultado queda con la transparencia ya multiplicada).
 */
public final class CieloReducido {
	private static SimpleFramebuffer textura;

	private CieloReducido() {
	}

	public static boolean activo() {
		return Opciones.calidad == 0;
	}

	/** Desvía el dibujo a la textura pequeña (vacía y transparente). Devuelve false si esta calidad dibuja normal. */
	public static boolean empezar(MinecraftClient mc) {
		if (!activo()) {
			return false;
		}
		Framebuffer principal = mc.getFramebuffer();
		int w = Math.max(2, principal.textureWidth / 2);
		int h = Math.max(2, principal.textureHeight / 2);
		if (textura == null) {
			textura = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
			textura.setTexFilter(GL11.GL_LINEAR);
		} else if (textura.textureWidth != w || textura.textureHeight != h) {
			textura.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
		}
		textura.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
		textura.clear(MinecraftClient.IS_SYSTEM_MAC);
		textura.beginWrite(true);
		return true;
	}

	/**
	 * Vuelve a la pantalla y estira la textura. {@code zVista} = a qué distancia (en bloques, hacia delante) queda el cielo: más lejos
	 * que todo el terreno dibujado, así el terreno, el agua y las entidades lo tapan como siempre.
	 */
	public static void terminar(MinecraftClient mc, Matrix4f proyeccion, float zVista) {
		mc.getFramebuffer().beginWrite(true);
		if (textura == null) {
			return;
		}
		Vector4f p = new Vector4f(0.0F, 0.0F, -zVista, 1.0F).mul(proyeccion);
		float z = Math.max(-1.0F, Math.min(1.0F, p.z / p.w));
		Matrix4f proyAntes = new Matrix4f(RenderSystem.getProjectionMatrix());
		VertexSorter ordenAntes = RenderSystem.getVertexSorting();
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorter.BY_Z);
		mv.pushMatrix();
		mv.identity();
		RenderSystem.applyModelViewMatrix();
		try {
			RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
			RenderSystem.setShaderTexture(0, textura.getColorAttachment());
			RenderSystem.enableBlend();
			RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA,
				GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ZERO);
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(515);
			RenderSystem.depthMask(false);
			RenderSystem.disableCull();
			BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
			bb.vertex(-1.0F, -1.0F, z).texture(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
			bb.vertex(1.0F, -1.0F, z).texture(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
			bb.vertex(1.0F, 1.0F, z).texture(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
			bb.vertex(-1.0F, 1.0F, z).texture(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, 1.0F);
			BufferRenderer.drawWithGlobalProgram(bb.end());
		} finally {
			RenderSystem.defaultBlendFunc();
			mv.popMatrix();
			RenderSystem.applyModelViewMatrix();
			RenderSystem.setProjectionMatrix(proyAntes, ordenAntes);
		}
	}

	/** Distancia a la que poner el cielo estirado: algo más lejos que el último chunk visible. */
	public static float zCielo(MinecraftClient mc) {
		return mc.options.getClampedViewDistance() * 16.0F * 1.25F;
	}
}
