package fabisafio.cliente.economia;

import fabisafio.economia.mesa.MesaBloque;
import fabisafio.economia.mesa.RuletaBE;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/**
 * La rueda de la mesa de ruleta: la taza, la rueda que gira, la bola y los últimos resultados.
 * Todo sale del giro guardado en la mesa (cuándo empezó y dónde cae), así que lo ven igual todos los que están cerca.
 * Las coordenadas son las de la mesa: x hacia donde mira, z hacia la derecha, y arriba, con el origen en el centro.
 */
public class RuletaRender implements BlockEntityRenderer<RuletaBE> {
	private static final Identifier BLANCO = Identifier.of("fabisafio", "textures/mesa_ruleta/blanco.png");
	/** La altura del fieltro de la mesa (13 de 16). */
	private static final float Y0 = 13.0F / 16.0F;
	private static final float Y_RUEDA = Y0 + 0.022F;
	private static final float R_RUEDA = 0.79F;
	private static final float R_PISTA = 0.93F;
	private static final float R_BORDE = 0.99F;
	private static final float Y_BORDE = Y0 + 0.05F;
	private static final float R_BOLA_PISTA = 0.87F;
	private static final float R_BOLA_CASILLA = 0.625F;
	private static final float RADIO_BOLA = 0.028F;
	private static final int[] ROJO = {198, 40, 40};
	private static final int[] NEGRO = {24, 24, 28};
	private static final int[] VERDE = {27, 154, 72};
	private static final int[] ORO = {214, 172, 62};
	private static final int[] MADERA = {112, 70, 38};
	private static final int[] MADERA_OSC = {70, 42, 24};
	private static final int[] PISTA = {14, 62, 36};
	private static final int[] BLANCO_BOLA = {246, 244, 236};
	/** Dónde están los espacios de los últimos resultados pintados en la mesa (se repite en el generador de texturas). */
	private static final float HIST_X = 1.76F;
	private static final float HIST_Z0 = -0.91F;
	private static final float HIST_PASO = 0.14F;
	private static final float HIST_LADO = 0.105F;
	private static final int HIST_N = 14;

	public RuletaRender(BlockEntityRendererFactory.Context ctx) {
	}

	@Override
	public boolean rendersOutsideBoundingBox(RuletaBE be) {
		return true;
	}

	@Override
	public int getRenderDistance() {
		return 64;
	}

	private static float suave(float x) {
		float v = Math.max(0.0F, Math.min(1.0F, x));
		return v * v * (3.0F - 2.0F * v);
	}

	@Override
	public void render(RuletaBE be, float parcial, MatrixStack ps, VertexConsumerProvider buf, int luz, int overlay) {
		World w = be.getWorld();
		BlockState st = be.getCachedState();
		if (w == null || !(st.getBlock() instanceof MesaBloque)) {
			return;
		}
		String rueda = be.rueda.isEmpty() ? "VRNRNRNRNRVNRNRNRNRN" : be.rueda;
		int n = rueda.length();
		float cas = (float) (Math.PI * 2.0 / n);
		int idx = be.casilla;
		float t = (float) (w.getTime() - be.inicio) + parcial;
		// el reloj del cliente puede ir un poco atrasado respecto al del servidor: el giro nuevo empieza desde el principio, no ya terminado
		if (t < 0.0F && t > -60.0F) {
			t = 0.0F;
		}
		float p = Math.max(0.0F, Math.min(1.0F, t / RuletaBE.DURACION));
		boolean hayGiro = idx >= 0 && idx < n;
		boolean girando = hayGiro && t >= 0.0F && t < RuletaBE.DURACION;
		float q = 1.0F - p;
		float giro = girando ? (float) (4.0 * Math.PI * (1.0 - q * q)) : 0.0F;
		float angBola = hayGiro ? (idx + 0.5F) * cas + (girando ? (float) (12.0 * Math.PI * q * q) : 0.0F) : 0.0F;
		float hund = girando ? suave((p - 0.72F) / 0.28F) : 1.0F;
		float lanza = girando ? suave(p / 0.05F) : 1.0F;
		float rBola = R_BOLA_CASILLA + (R_BOLA_PISTA - R_BOLA_CASILLA) * lanza * (1.0F - hund);
		float yBola = Y_RUEDA + RADIO_BOLA + 0.008F + (girando ? 0.015F * (1.0F - hund) * lanza : 0.0F);

		sonidos(be, w, st, girando, t, angBola - giro, cas, n);

		Direction u = MesaBloque.largo(st);
		Direction a = MesaBloque.ancho(st);
		ps.push();
		ps.translate(0.5 + (u.getOffsetX() + a.getOffsetX()) * 1.5, 0.0, 0.5 + (u.getOffsetZ() + a.getOffsetZ()) * 1.5);
		ps.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.toDegrees(Math.atan2(-u.getOffsetZ(), u.getOffsetX()))));
		MatrixStack.Entry pe = ps.peek();
		VertexConsumer vc = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(BLANCO));
		taza(vc, pe, luz);
		rueda(vc, pe, luz, rueda, giro, cas);
		if (hayGiro) {
			cubo(vc, pe, rBola * (float) Math.cos(angBola), yBola, rBola * (float) Math.sin(angBola), RADIO_BOLA, luz, BLANCO_BOLA);
		}
		historial(vc, pe, luz, be.historial);
		ps.pop();
	}

	/** Los clics de la bola al pasar por las casillas y el campanazo del principio y del final. */
	private static void sonidos(RuletaBE be, World w, BlockState st, boolean girando, float t, float rel, float cas, int n) {
		BlockPos bp = be.getPos();
		Direction u = MesaBloque.largo(st);
		Direction a = MesaBloque.ancho(st);
		double cx = bp.getX() + 0.5 + u.getOffsetX() * 1.5 + a.getOffsetX() * 1.5;
		double cz = bp.getZ() + 0.5 + u.getOffsetZ() * 1.5 + a.getOffsetZ() * 1.5;
		double cy = bp.getY() + Y0;
		if (girando) {
			if (!be.sono && t < 20.0F) {
				be.sono = true;
				w.playSound(cx, cy, cz, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 1.0F, 1.5F, false);
			}
			float p = t / RuletaBE.DURACION;
			if (p > 0.5F) {
				int k = Math.floorMod((int) Math.floor(rel / cas), n);
				if (k != be.ultimoClic && be.ultimoClic != -2) {
					be.ultimoClic = k;
					w.playSound(cx, cy, cz, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), SoundCategory.BLOCKS, 0.7F, 0.9F + 0.5F * (1.0F - p), false);
				}
			}
		} else if (be.ultimoClic != -2 && t >= RuletaBE.DURACION && t < RuletaBE.DURACION + 20.0F) {
			be.ultimoClic = -2;
			w.playSound(cx, cy, cz, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.9F, 1.2F, false);
		}
	}

	// ---- piezas ----

	/** El borde de madera y la pista inclinada por donde corre la bola. */
	private static void taza(VertexConsumer vc, MatrixStack.Entry p, int luz) {
		int seg = 48;
		float yPistaIn = Y_RUEDA + 0.012F;
		for (int i = 0; i < seg; i++) {
			float a0 = (float) (Math.PI * 2.0 * i / seg);
			float a1 = (float) (Math.PI * 2.0 * (i + 1) / seg);
			anillo(vc, p, a0, a1, R_PISTA, Y_BORDE, R_BORDE, Y_BORDE, luz, MADERA);
			pared(vc, p, a0, a1, R_BORDE, Y0, Y_BORDE, luz, MADERA_OSC);
			anillo(vc, p, a0, a1, R_RUEDA + 0.01F, yPistaIn, R_PISTA, Y_BORDE, luz, PISTA);
			pared(vc, p, a0, a1, R_PISTA, Y_BORDE - 0.012F, Y_BORDE, luz, ORO);
		}
	}

	/** La rueda: las casillas de colores, sus divisiones doradas y el centro con la cruz. */
	private static void rueda(VertexConsumer vc, MatrixStack.Entry p, int luz, String rueda, float giro, float cas) {
		int n = rueda.length();
		float y = Y_RUEDA;
		for (int k = 0; k < n; k++) {
			char c = rueda.charAt(k);
			int[] col = c == 'R' ? ROJO : (c == 'N' ? NEGRO : VERDE);
			float a0 = k * cas + giro;
			float am = a0 + cas * 0.5F;
			float a1 = a0 + cas;
			anillo(vc, p, a0, am, 0.46F, y, R_RUEDA, y, luz, col);
			anillo(vc, p, am, a1, 0.46F, y, R_RUEDA, y, luz, col);
			anillo(vc, p, a0 - 0.012F, a0 + 0.012F, 0.46F, y + 0.002F, R_RUEDA, y + 0.002F, luz, ORO);
		}
		for (int i = 0; i < 40; i++) {
			float a0 = (float) (Math.PI * 2.0 * i / 40) + giro;
			float a1 = (float) (Math.PI * 2.0 * (i + 1) / 40) + giro;
			anillo(vc, p, a0, a1, R_RUEDA - 0.012F, y + 0.002F, R_RUEDA, y + 0.002F, luz, ORO);
			anillo(vc, p, a0, a1, 0.40F, y, 0.46F, y, luz, NEGRO);
			anillo(vc, p, a0, a1, 0.0F, y + 0.07F, 0.40F, y, luz, new int[] {34, 34, 38});
			anillo(vc, p, a0, a1, 0.0F, y + 0.071F, 0.07F, y + 0.071F, luz, ORO);
		}
		for (int k = 0; k < 4; k++) {
			float a = k * (float) (Math.PI / 2.0) + giro;
			anillo(vc, p, a - 0.05F, a + 0.05F, 0.05F, y + 0.082F, 0.36F, y + 0.082F, luz, ORO);
		}
		cubo(vc, p, 0.0F, y + 0.1F, 0.0F, 0.03F, luz, ORO);
	}

	/** Los últimos resultados en los espacios pintados al borde de la mesa (el más nuevo a la derecha). */
	private static void historial(VertexConsumer vc, MatrixStack.Entry p, int luz, String h) {
		int ini = HIST_N - h.length();
		for (int i = 0; i < h.length() && i < HIST_N; i++) {
			char c = h.charAt(i);
			int[] col = c == 'R' ? ROJO : (c == 'N' ? NEGRO : VERDE);
			float cz = HIST_Z0 + (ini + i) * HIST_PASO;
			float m = HIST_LADO * 0.5F;
			v4(vc, p, HIST_X - m, Y0 + 0.004F, cz - m, HIST_X + m, Y0 + 0.004F, cz - m, HIST_X + m, Y0 + 0.004F, cz + m, HIST_X - m, Y0 + 0.004F, cz + m, luz, col);
		}
	}

	// ---- geometría ----

	private static void vertice(VertexConsumer vc, MatrixStack.Entry p, float x, float y, float z, float nx, float ny, float nz, int luz, int[] c) {
		vc.vertex(p, x, y, z).color(c[0], c[1], c[2], 255).texture(0.5F, 0.5F).overlay(OverlayTexture.DEFAULT_UV).light(luz).normal(p, nx, ny, nz);
	}

	private static void v4(VertexConsumer vc, MatrixStack.Entry p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
		float x3, float y3, float z3, int luz, int[] c) {
		vertice(vc, p, x0, y0, z0, 0.0F, 1.0F, 0.0F, luz, c);
		vertice(vc, p, x1, y1, z1, 0.0F, 1.0F, 0.0F, luz, c);
		vertice(vc, p, x2, y2, z2, 0.0F, 1.0F, 0.0F, luz, c);
		vertice(vc, p, x3, y3, z3, 0.0F, 1.0F, 0.0F, luz, c);
	}

	/** Un trozo de anillo entre dos ángulos y dos radios (cada radio a su altura). El ángulo crece hacia la derecha. */
	private static void anillo(VertexConsumer vc, MatrixStack.Entry p, float a0, float a1, float r0, float y0, float r1, float y1, int luz, int[] c) {
		float c0 = (float) Math.cos(a0);
		float s0 = (float) Math.sin(a0);
		float c1 = (float) Math.cos(a1);
		float s1 = (float) Math.sin(a1);
		v4(vc, p, r0 * c0, y0, r0 * s0, r1 * c0, y1, r1 * s0, r1 * c1, y1, r1 * s1, r0 * c1, y0, r0 * s1, luz, c);
	}

	/** Un trozo de pared vertical de un cilindro. */
	private static void pared(VertexConsumer vc, MatrixStack.Entry p, float a0, float a1, float r, float yAbajo, float yArriba, int luz, int[] c) {
		float c0 = (float) Math.cos(a0);
		float s0 = (float) Math.sin(a0);
		float c1 = (float) Math.cos(a1);
		float s1 = (float) Math.sin(a1);
		float nx = (c0 + c1) * 0.5F;
		float nz = (s0 + s1) * 0.5F;
		vertice(vc, p, r * c0, yAbajo, r * s0, nx, 0.0F, nz, luz, c);
		vertice(vc, p, r * c0, yArriba, r * s0, nx, 0.0F, nz, luz, c);
		vertice(vc, p, r * c1, yArriba, r * s1, nx, 0.0F, nz, luz, c);
		vertice(vc, p, r * c1, yAbajo, r * s1, nx, 0.0F, nz, luz, c);
	}

	/** Un cubito centrado en el punto (la bola y la perilla del centro). */
	private static void cubo(VertexConsumer vc, MatrixStack.Entry p, float cx, float cy, float cz, float m, int luz, int[] c) {
		float x0 = cx - m;
		float x1 = cx + m;
		float y0 = cy - m;
		float y1 = cy + m;
		float z0 = cz - m;
		float z1 = cz + m;
		v4(vc, p, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, luz, c);
		cara(vc, p, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F, luz, c);
		cara(vc, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0.0F, 0.0F, 1.0F, luz, c);
		cara(vc, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1.0F, 0.0F, 0.0F, luz, c);
		cara(vc, p, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1.0F, 0.0F, 0.0F, luz, c);
	}

	private static void cara(VertexConsumer vc, MatrixStack.Entry p, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
		float x3, float y3, float z3, float nx, float ny, float nz, int luz, int[] c) {
		vertice(vc, p, x0, y0, z0, nx, ny, nz, luz, c);
		vertice(vc, p, x1, y1, z1, nx, ny, nz, luz, c);
		vertice(vc, p, x2, y2, z2, nx, ny, nz, luz, c);
		vertice(vc, p, x3, y3, z3, nx, ny, nz, luz, c);
	}
}
