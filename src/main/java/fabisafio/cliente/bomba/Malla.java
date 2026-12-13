package fabisafio.cliente.bomba;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.BufferBuilder;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Una malla lisa (triángulos con normal y color por vértice) para el avión y la bomba: se dibuja con luz sencilla, sin píxeles. */
final class Malla {
	private final List<float[]> v = new ArrayList<>();
	private static final Vector3f LUZ = new Vector3f(0.35F, 1.0F, 0.25F).normalize();

	/** Un triángulo: tres vértices (x, y, z, nx, ny, nz, r, g, b). */
	void tri(float[] a, float[] b, float[] c) {
		v.add(a);
		v.add(b);
		v.add(c);
	}

	static float[] p(float x, float y, float z, float nx, float ny, float nz, int rgb) {
		return new float[] {x, y, z, nx, ny, nz, (rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F};
	}

	/** Caja centrada en (cx, cy, cz). */
	void caja(float cx, float cy, float cz, float w, float h, float d, int rgb) {
		float x0 = cx - w / 2, x1 = cx + w / 2, y0 = cy - h / 2, y1 = cy + h / 2, z0 = cz - d / 2, z1 = cz + d / 2;
		quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, rgb);
		quad(x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, rgb);
		quad(x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, 0, 0, 1, rgb);
		quad(x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, 0, 0, -1, rgb);
		quad(x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0, 1, 0, 0, rgb);
		quad(x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, -1, 0, 0, rgb);
	}

	void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
		float nx, float ny, float nz, int rgb) {
		tri(p(ax, ay, az, nx, ny, nz, rgb), p(bx, by, bz, nx, ny, nz, rgb), p(cx, cy, cz, nx, ny, nz, rgb));
		tri(p(ax, ay, az, nx, ny, nz, rgb), p(cx, cy, cz, nx, ny, nz, rgb), p(dx, dy, dz, nx, ny, nz, rgb));
	}

	/** Pieza torneada a lo largo de +x: perfil = {radio, x} desde atrás hacia adelante; x0 = dónde empieza. */
	void torno(float[][] perfil, float x0, float cy, float cz, int seg, int rgb) {
		for (int i = 0; i < perfil.length - 1; i++) {
			float r0 = perfil[i][0], a0 = x0 + perfil[i][1], r1 = perfil[i + 1][0], a1 = x0 + perfil[i + 1][1];
			float dr = r1 - r0, dx = a1 - a0, len = (float) Math.sqrt(dr * dr + dx * dx);
			float nax = len < 1e-4F ? 0 : -dr / len, nrad = len < 1e-4F ? 1 : dx / len;
			for (int k = 0; k < seg; k++) {
				double t0 = Math.PI * 2 * k / seg, t1 = Math.PI * 2 * (k + 1) / seg;
				float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
				float[] A = p(a0, cy + r0 * c0, cz + r0 * s0, nax, nrad * c0, nrad * s0, rgb);
				float[] B = p(a1, cy + r1 * c0, cz + r1 * s0, nax, nrad * c0, nrad * s0, rgb);
				float[] C = p(a1, cy + r1 * c1, cz + r1 * s1, nax, nrad * c1, nrad * s1, rgb);
				float[] D = p(a0, cy + r0 * c1, cz + r0 * s1, nax, nrad * c1, nrad * s1, rgb);
				tri(A, B, C);
				tri(A, C, D);
			}
		}
	}

	/** Placa con la forma de un polígono convexo en el plano x-z (alas), de grosor g, a la altura cy. */
	void placa(float[][] puntos, float cy, float g, int rgb) {
		float mx = 0, mz = 0;
		for (float[] q : puntos) {
			mx += q[0];
			mz += q[1];
		}
		mx /= puntos.length;
		mz /= puntos.length;
		float yt = cy + g / 2, yb = cy - g / 2;
		for (int i = 0; i < puntos.length; i++) {
			float[] a = puntos[i], b = puntos[(i + 1) % puntos.length];
			tri(p(mx, yt, mz, 0, 1, 0, rgb), p(a[0], yt, a[1], 0, 1, 0, rgb), p(b[0], yt, b[1], 0, 1, 0, rgb));
			tri(p(mx, yb, mz, 0, -1, 0, rgb), p(b[0], yb, b[1], 0, -1, 0, rgb), p(a[0], yb, a[1], 0, -1, 0, rgb));
			float ex = b[0] - a[0], ez = b[1] - a[1], l = (float) Math.sqrt(ex * ex + ez * ez);
			float nx = ez / Math.max(l, 1e-4F), nz = -ex / Math.max(l, 1e-4F);
			quad(a[0], yb, a[1], a[0], yt, a[1], b[0], yt, b[1], b[0], yb, b[1], nx, 0, nz, rgb);
		}
	}

	/** Placa vertical (deriva) en el plano x-y, centrada en z = cz. */
	void placaVertical(float[][] puntos, float cz, float g, int rgb) {
		Malla m = new Malla();
		m.placa(puntos, 0, g, rgb);
		for (float[] q : m.v) {
			// x-z → x-y: el polígono se para
			v.add(new float[] {q[0], q[2], cz + q[1], q[3], q[5], q[4], q[6], q[7], q[8]});
		}
	}

	/** Media esfera aplanada (cabina). */
	void cupula(float cx, float cy, float cz, float rx, float ry, float rz, int rgb) {
		int seg = 20, anillos = 8;
		for (int i = 0; i < anillos; i++) {
			double f0 = Math.PI / 2 * i / anillos, f1 = Math.PI / 2 * (i + 1) / anillos;
			for (int k = 0; k < seg; k++) {
				double t0 = Math.PI * 2 * k / seg, t1 = Math.PI * 2 * (k + 1) / seg;
				float[][] q = new float[4][];
				double[][] ang = {{f0, t0}, {f1, t0}, {f1, t1}, {f0, t1}};
				for (int j = 0; j < 4; j++) {
					float nx = (float) (Math.cos(ang[j][0]) * Math.cos(ang[j][1])), nz = (float) (Math.cos(ang[j][0]) * Math.sin(ang[j][1])),
						ny = (float) Math.sin(ang[j][0]);
					q[j] = p(cx + nx * rx, cy + ny * ry, cz + nz * rz, nx, ny, nz, rgb);
				}
				tri(q[0], q[1], q[2]);
				tri(q[0], q[2], q[3]);
			}
		}
	}

	/** Dibuja la malla con su matriz de modelo (en coordenadas relativas a la cámara) y la vista. */
	void dibujar(BufferBuilder b, Matrix4f vista, Matrix4f modelo, float alfa) {
		Matrix4f m = new Matrix4f(vista).mul(modelo);
		Matrix3f giro = new Matrix3f();
		modelo.get3x3(giro);
		Vector3f n = new Vector3f();
		for (float[] q : v) {
			n.set(q[3], q[4], q[5]);
			giro.transform(n);
			n.normalize();
			float luz = 0.52F + 0.48F * Math.max(0.0F, n.dot(LUZ));
			b.vertex(m, q[0], q[1], q[2]).color(q[6] * luz, q[7] * luz, q[8] * luz, alfa);
		}
	}
}
