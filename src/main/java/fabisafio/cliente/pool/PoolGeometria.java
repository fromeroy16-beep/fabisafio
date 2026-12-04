package fabisafio.cliente.pool;

import fabisafio.pool.PoolMedidas;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Arma la mesa, las bolas y el taco con cuadriláteros (sin modelos): todo en las coordenadas de la mesa (x largo, z ancho, y arriba). */
final class PoolGeometria {
	private static final double HL = PoolMedidas.HL;
	private static final double HW = PoolMedidas.HW;
	private static final float Y_P = (float) PoolMedidas.Y_PANO;
	private static final float Y_R = (float) PoolMedidas.Y_RIEL;
	private static final float Y_B = (float) (PoolMedidas.Y_PANO + PoolMedidas.ALTO_BANDA);
	private static final float BANDA = (float) PoolMedidas.ALTO_BANDA;
	private static final int[][] PANOS = {{40, 150, 92}, {52, 96, 200}, {120, 52, 190}, {190, 52, 64}};
	private static final int LON = 16;
	private static final int LAT = 10;
	private static final float[][] ESFERA = esfera();

	private PoolGeometria() {
	}

	static Identifier tex(String n) {
		return Identifier.of("fabisafio", "textures/pool/" + n + ".png");
	}

	static void v(VertexConsumer vc, MatrixStack.Entry p, float x, float y, float z, float u, float w, float nx, float ny, float nz, int luz, int[] c) {
		vc.vertex(p, x, y, z).color(c[0], c[1], c[2], 255).texture(u, w).overlay(OverlayTexture.DEFAULT_UV).light(luz).normal(p, nx, ny, nz);
	}

	private static void cara(VertexConsumer vc, MatrixStack.Entry p, float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, int luz, int[] col) {
		v(vc, p, a[0], a[1], a[2], 0.0F, 0.0F, nx, ny, nz, luz, col);
		v(vc, p, b[0], b[1], b[2], 0.0F, 1.0F, nx, ny, nz, luz, col);
		v(vc, p, c[0], c[1], c[2], 1.0F, 1.0F, nx, ny, nz, luz, col);
		v(vc, p, d[0], d[1], d[2], 1.0F, 0.0F, nx, ny, nz, luz, col);
	}

	/** Una caja con cada cara estirando la textura entera. */
	static void caja(VertexConsumer vc, MatrixStack.Entry p, float x0, float y0, float z0, float x1, float y1, float z1, int luz, int[] col) {
		cara(vc, p, new float[] {x0, y1, z0}, new float[] {x0, y1, z1}, new float[] {x1, y1, z1}, new float[] {x1, y1, z0}, 0, 1, 0, luz, col);
		cara(vc, p, new float[] {x1, y0, z0}, new float[] {x1, y1, z0}, new float[] {x1, y1, z1}, new float[] {x1, y0, z1}, 1, 0, 0, luz, col);
		cara(vc, p, new float[] {x0, y0, z1}, new float[] {x0, y1, z1}, new float[] {x0, y1, z0}, new float[] {x0, y0, z0}, -1, 0, 0, luz, col);
		cara(vc, p, new float[] {x1, y0, z1}, new float[] {x1, y1, z1}, new float[] {x0, y1, z1}, new float[] {x0, y0, z1}, 0, 0, 1, luz, col);
		cara(vc, p, new float[] {x0, y0, z0}, new float[] {x0, y1, z0}, new float[] {x1, y1, z0}, new float[] {x1, y0, z0}, 0, 0, -1, luz, col);
	}

	/** Un círculo plano visto desde arriba. */
	private static void disco(VertexConsumer vc, MatrixStack.Entry p, float cx, float y, float cz, float r, int luz, int[] col) {
		int seg = 20;
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2.0 * i / seg;
			double a1 = Math.PI * 2.0 * (i + 1) / seg;
			float x0 = cx + (float) Math.cos(a0) * r;
			float z0 = cz + (float) Math.sin(a0) * r;
			float x1 = cx + (float) Math.cos(a1) * r;
			float z1 = cz + (float) Math.sin(a1) * r;
			v(vc, p, cx, y, cz, 0.5F, 0.5F, 0, 1, 0, luz, col);
			v(vc, p, x0, y, z0, 0.5F, 0.5F, 0, 1, 0, luz, col);
			v(vc, p, x1, y, z1, 0.5F, 0.5F, 0, 1, 0, luz, col);
			v(vc, p, x1, y, z1, 0.5F, 0.5F, 0, 1, 0, luz, col);
		}
	}

	static void mesa(MatrixStack ps, VertexConsumerProvider buf, int luz, int fieltro) {
		MatrixStack.Entry p = ps.peek();
		int[] blanco = {255, 255, 255};
		int[] pano = PANOS[Math.max(0, Math.min(3, fieltro))];
		int[] banda = {pano[0] * 78 / 100, pano[1] * 78 / 100, pano[2] * 78 / 100};
		float hl = (float) HL;
		float hw = (float) HW;
		float ex = hl + BANDA;
		float ez = hw + BANDA;
		VertexConsumer vp = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(tex("pano")));
		caja(vp, p, -ex, Y_P - 0.04F, -ez, ex, Y_P, ez, luz, pano);
		float g = 0.19F;
		for (int s = -1; s <= 1; s += 2) {
			float z0 = s > 0 ? hw : -hw - BANDA;
			float z1 = z0 + BANDA;
			caja(vp, p, -hl + g, Y_P, z0, -g, Y_B, z1, luz, banda);
			caja(vp, p, g, Y_P, z0, hl - g, Y_B, z1, luz, banda);
			float x0 = s > 0 ? hl : -hl - BANDA;
			caja(vp, p, x0, Y_P, -hw + g, x0 + BANDA, Y_B, hw - g, luz, banda);
		}
		VertexConsumer vm = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(tex("madera")));
		float riel = 0.60F;
		for (int s = -1; s <= 1; s += 2) {
			float z0 = s > 0 ? ez : -1.0F;
			float z1 = s > 0 ? 1.0F : -ez;
			caja(vm, p, -2.0F, riel, z0, 2.0F, Y_R, z1, luz, blanco);
			float x0 = s > 0 ? ex : -2.0F;
			float x1 = s > 0 ? 2.0F : -ex;
			caja(vm, p, x0, riel, -ez, x1, Y_R, ez, luz, blanco);
		}
		VertexConsumer vo = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(tex("madera_oscura")));
		caja(vo, p, -1.92F, 0.42F, -0.92F, 1.92F, riel, 0.92F, luz, blanco);
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				caja(vo, p, sx * 1.76F - 0.12F, 0.0F, sz * 0.76F - 0.12F, sx * 1.76F + 0.12F, 0.42F, sz * 0.76F + 0.12F, luz, blanco);
			}
		}
		VertexConsumer vq = buf.getBuffer(RenderLayer.getEntityCutoutNoCull(tex("perla")));
		for (int s = -1; s <= 1; s += 2) {
			for (int k = 1; k <= 3; k++) {
				for (int h = -1; h <= 1; h += 2) {
					float x = h * k * 0.4F;
					float z = s * (ez + 1.0F) / 2.0F;
					caja(vq, p, x - 0.022F, Y_R, z - 0.022F, x + 0.022F, Y_R + 0.003F, z + 0.022F, luz, blanco);
				}
			}
			for (int k = -1; k <= 1; k++) {
				float x = s * (ex + 2.0F) / 2.0F;
				float z = k * 0.4F;
				caja(vq, p, x - 0.022F, Y_R, z - 0.022F, x + 0.022F, Y_R + 0.003F, z + 0.022F, luz, blanco);
			}
		}
		// una capa a la vez: pedir otra capa cierra el buffer anterior, así que no se puede intercalar
		bocas(buf.getBuffer(RenderLayer.getEntityCutoutNoCull(tex("cuero"))), p, luz, 0.235F, 0.225F, 0.0F);
		bocas(buf.getBuffer(RenderLayer.getEntityCutoutNoCull(tex("negro"))), p, luz, 0.2F, 0.19F, 0.002F);
	}

	private static void bocas(VertexConsumer vc, MatrixStack.Entry p, int luz, float rEsquina, float rLado, float alza) {
		int[] blanco = {255, 255, 255};
		float hl = (float) HL;
		float hw = (float) HW;
		float ez = hw + BANDA;
		float yb = Y_R + 0.004F + alza;
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				disco(vc, p, sx * (hl + 0.06F), yb, sz * (hw + 0.06F), rEsquina, luz, blanco);
			}
			disco(vc, p, 0.0F, yb, sx * (ez + 0.05F), rLado, luz, blanco);
		}
	}

	private static float[][] esfera() {
		float[][] r = new float[LON * LAT * 4][];
		int n = 0;
		for (int i = 0; i < LAT; i++) {
			for (int j = 0; j < LON; j++) {
				int[][] c = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
				for (int[] q : c) {
					double lat = Math.PI * q[0] / LAT;
					double lon = Math.PI * 2.0 * q[1] / LON;
					float nx = (float) (Math.sin(lat) * Math.cos(lon));
					float ny = (float) Math.cos(lat);
					float nz = (float) (Math.sin(lat) * Math.sin(lon));
					r[n++] = new float[] {nx, ny, nz, (float) q[1] / LON, (float) q[0] / LAT};
				}
			}
		}
		return r;
	}

	/** Una bola de radio {@code radio} centrada en el origen de la pila actual. */
	static void bola(MatrixStack ps, VertexConsumer vc, float radio, int luz) {
		MatrixStack.Entry p = ps.peek();
		int[] b = {255, 255, 255};
		for (float[] e : ESFERA) {
			v(vc, p, e[0] * radio, e[1] * radio, e[2] * radio, e[3], e[4], e[0], e[1], e[2], luz, b);
		}
	}

	/** El taco, con la punta en el origen y el cuerpo hacia -x (8 caras). */
	static void taco(MatrixStack ps, VertexConsumer vc, int luz) {
		MatrixStack.Entry p = ps.peek();
		int[] b = {255, 255, 255};
		float largo = 1.45F;
		float r0 = 0.011F;
		float r1 = 0.024F;
		for (int i = 0; i < 8; i++) {
			double a0 = Math.PI * 2.0 * i / 8;
			double a1 = Math.PI * 2.0 * (i + 1) / 8;
			float c0 = (float) Math.cos(a0);
			float s0 = (float) Math.sin(a0);
			float c1 = (float) Math.cos(a1);
			float s1 = (float) Math.sin(a1);
			float u0 = i / 8.0F;
			float u1 = (i + 1) / 8.0F;
			v(vc, p, 0.0F, c0 * r0, s0 * r0, u0, 0.0F, 0, c0, s0, luz, b);
			v(vc, p, -largo, c0 * r1, s0 * r1, u0, 1.0F, 0, c0, s0, luz, b);
			v(vc, p, -largo, c1 * r1, s1 * r1, u1, 1.0F, 0, c1, s1, luz, b);
			v(vc, p, 0.0F, c1 * r0, s1 * r0, u1, 0.0F, 0, c1, s1, luz, b);
		}
	}

	/** Una cinta plana (una raya) entre dos puntos de la mesa, a la altura {@code y}. */
	static void cinta(VertexConsumer vc, MatrixStack.Entry p, float x0, float z0, float x1, float z1, float y, float ancho, int luz, int[] col) {
		float dx = x1 - x0;
		float dz = z1 - z0;
		float l = (float) Math.sqrt(dx * dx + dz * dz);
		if (l < 1.0e-5F) {
			return;
		}
		float px = -dz / l * ancho * 0.5F;
		float pz = dx / l * ancho * 0.5F;
		v(vc, p, x0 - px, y, z0 - pz, 0.5F, 0.5F, 0, 1, 0, luz, col);
		v(vc, p, x0 + px, y, z0 + pz, 0.5F, 0.5F, 0, 1, 0, luz, col);
		v(vc, p, x1 + px, y, z1 + pz, 0.5F, 0.5F, 0, 1, 0, luz, col);
		v(vc, p, x1 - px, y, z1 - pz, 0.5F, 0.5F, 0, 1, 0, luz, col);
	}

	/** Una raya de guiones. */
	static void guiones(VertexConsumer vc, MatrixStack.Entry p, float x0, float z0, float x1, float z1, float y, float ancho, int luz, int[] col, float on, float off) {
		float dx = x1 - x0;
		float dz = z1 - z0;
		float l = (float) Math.sqrt(dx * dx + dz * dz);
		if (l < 1.0e-5F) {
			return;
		}
		float ux = dx / l;
		float uz = dz / l;
		for (float t = 0.0F; t < l; t += on + off) {
			float f = Math.min(l, t + on);
			cinta(vc, p, x0 + ux * t, z0 + uz * t, x0 + ux * f, z0 + uz * f, y, ancho, luz, col);
		}
	}

	/** Un aro plano de radio {@code r} (la bola fantasma de la puntería). */
	static void aro(VertexConsumer vc, MatrixStack.Entry p, float cx, float cz, float r, float y, float ancho, int luz, int[] col) {
		int seg = 24;
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2.0 * i / seg;
			double a1 = Math.PI * 2.0 * (i + 1) / seg;
			cinta(vc, p, cx + (float) Math.cos(a0) * r, cz + (float) Math.sin(a0) * r, cx + (float) Math.cos(a1) * r, cz + (float) Math.sin(a1) * r, y, ancho, luz, col);
		}
	}
}
