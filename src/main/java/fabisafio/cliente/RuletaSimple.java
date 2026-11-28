package fabisafio.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.Color;
import fabisafio.red.RuletaS2C;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Ruleta liviana: 8 sectores planos que giran y frenan en el color. Sin texturas. */
public final class RuletaSimple {
	private static final SoundEvent SONIDO = SoundEvent.of(Identifier.of("fabisafio", "ruleta"));
	private static final float DURA = 13.9F;
	private static final float GIRO_FIN = 9.5F;
	private static long nacio = -1L;
	private static Color resultado;
	private static boolean mini;
	private static float angulo0;
	private static float recorrido;
	private static SoundInstance sonido;

	private RuletaSimple() {
	}

	public static void empezar(RuletaS2C p) {
		parar();
		resultado = Color.byIndex(p.result());
		mini = p.mini();
		angulo0 = p.startAngle();
		// el centro de la casilla i está en i*45; la aguja arriba (0°)
		float parada = -resultado.ordinal() * 45.0F + p.offset() * 0.6F;
		float vueltas = 360.0F * 7.0F;
		recorrido = vueltas + mod(parada - angulo0, 360.0F);
		nacio = System.nanoTime();
		// con el Momento Peñis la ruleta suena dentro de la pista de la secuencia (sin cortes)
		if (p.secuencia() == 0) {
			sonido = PositionedSoundInstance.master(SONIDO, 1.0F, 1.0F);
			MinecraftClient.getInstance().getSoundManager().play(sonido);
		}
	}

	public static void parar() {
		nacio = -1L;
		if (sonido != null) {
			MinecraftClient.getInstance().getSoundManager().stop(sonido);
			sonido = null;
		}
	}

	private static float mod(float a, float m) {
		return ((a % m) + m) % m;
	}

	private static float tiempo() {
		return (System.nanoTime() - nacio) / 1.0E9F;
	}

	public static void dibujar(DrawContext ctx) {
		if (nacio < 0L) {
			return;
		}
		float t = tiempo();
		if (t > DURA) {
			nacio = -1L;
			return;
		}
		int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
		float r = mini ? sh * 0.09F : Math.min(sh * 0.27F, sw * 0.22F);
		float cx = mini ? sh * 0.06F + r : sw / 2.0F;
		float cy = mini ? sh * 0.06F + r + 6 : sh * 0.5F;
		float entra = Math.min(1.0F, t / 0.5F);
		float sale = Math.min(1.0F, Math.max(0.0F, (DURA - t) / 0.6F));
		float alfa = entra * sale;
		float u = Math.min(1.0F, t / GIRO_FIN);
		float frena = 1.0F - (float) Math.pow(1.0F - u, 3.0);
		float ang = angulo0 + recorrido * frena;
		boolean revelado = t > GIRO_FIN;
		float pulso = revelado ? 0.5F + 0.5F * (float) Math.sin((t - GIRO_FIN) * 6.0F) : 0.0F;

		ctx.draw();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
		Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
		BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
		// borde
		sector(bb, m, cx, cy, r + 4, 0, 360, 0x15151A, alfa, 64);
		for (int i = 0; i < 8; i++) {
			Color c = Color.byIndex(i);
			int col = c.rgb;
			if (revelado && c != resultado) {
				col = oscurecer(col, 0.35F);
			} else if (revelado) {
				col = aclarar(col, 0.25F * pulso);
			}
			float a0 = ang + i * 45.0F - 22.5F;
			sector(bb, m, cx, cy, r, a0, a0 + 45.0F, col, alfa, 12);
		}
		// centro y aguja
		sector(bb, m, cx, cy, r * 0.16F, 0, 360, 0x15151A, alfa, 32);
		int aguja = revelado ? resultado.rgb : 0xFFFFFF;
		tri(bb, m, cx - r * 0.09F, cy - r - 6, cx + r * 0.09F, cy - r - 6, cx, cy - r + r * 0.16F, aguja, alfa);
		BufferRenderer.drawWithGlobalProgram(bb.end());
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
	}

	private static void sector(BufferBuilder bb, Matrix4f m, float cx, float cy, float r, float a0, float a1, int rgb, float alfa, int pasos) {
		for (int k = 0; k < pasos; k++) {
			double t0 = Math.toRadians(a0 + (a1 - a0) * k / pasos - 90.0);
			double t1 = Math.toRadians(a0 + (a1 - a0) * (k + 1) / pasos - 90.0);
			tri(bb, m, cx, cy, cx + (float) Math.cos(t1) * r, cy + (float) Math.sin(t1) * r, cx + (float) Math.cos(t0) * r, cy + (float) Math.sin(t0) * r, rgb, alfa);
		}
	}

	private static void tri(BufferBuilder bb, Matrix4f m, float x0, float y0, float x1, float y1, float x2, float y2, int rgb, float alfa) {
		int a = Math.round(alfa * 255.0F);
		int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
		bb.vertex(m, x0, y0, 0.0F).color(r, g, b, a);
		bb.vertex(m, x1, y1, 0.0F).color(r, g, b, a);
		bb.vertex(m, x2, y2, 0.0F).color(r, g, b, a);
	}

	private static int oscurecer(int c, float k) {
		return (int) ((c >> 16 & 0xFF) * k) << 16 | (int) ((c >> 8 & 0xFF) * k) << 8 | (int) ((c & 0xFF) * k);
	}

	private static int aclarar(int c, float k) {
		int r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
		return r + (int) ((255 - r) * k) << 16 | g + (int) ((255 - g) * k) << 8 | b + (int) ((255 - b) * k);
	}
}
