package fabisafio.cliente.baile;

import net.minecraft.client.render.BufferBuilder;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Arma el muñeco (piernas quietas que quedan fuera de pantalla, brazos con codo) con las UV de la skin, ya transformado al espacio de la escena. */
final class Bailarin {
	private static final Vector3f SOL = new Vector3f(-3, 5, 10).normalize();
	private final Vector3f n = new Vector3f();
	private final Vector3f[] c = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
	private BufferBuilder b;

	void dibujar(BufferBuilder bb, Matrix4f pivote, Pose p, boolean fino) {
		b = bb;
		Matrix4f raiz = new Matrix4f(pivote).translate(0, p.raizY, 0).rotateXYZ(0, p.raizRy, p.raizRz).scale(1, p.raizSy, 1);
		// piernas: siguen el cuerpo más allá del borde para que nunca se vea el corte de la cintura
		parte(new Matrix4f(raiz).translate(-2, 6, 0), 4, 12, 4, 0, 16, 0, 32, 0.25F, 0, 12);
		parte(new Matrix4f(raiz).translate(2, 6, 0), 4, 12, 4, 16, 48, 0, 48, 0.25F, 0, 12);
		Matrix4f torso = new Matrix4f(raiz).translate(0, 12, 0).rotateXYZ(p.torsoX, p.torsoY, p.torsoZ);
		parte(new Matrix4f(torso).translate(0, 6, 0), 8, 12, 4, 16, 16, 16, 32, 0.25F, 0, 12);
		Matrix4f cabeza = new Matrix4f(torso).translate(0, 12, 0).rotateXYZ(p.cabX, p.cabY, p.cabZ).translate(0, 4, 0);
		parte(cabeza, 8, 8, 8, 0, 0, 32, 0, 0.5F, 0, 8);
		int w = fino ? 3 : 4;
		float x = fino ? 5.5F : 6.0F;
		brazo(torso, -x, w, 40, 16, 40, 32, p, -1);
		brazo(torso, x, w, 32, 48, 48, 48, p, 1);
		b = null;
	}

	private void brazo(Matrix4f torso, float x, int w, int u, int v, int ou, int ov, Pose p, int lado) {
		Matrix4f hombro = new Matrix4f(torso).translate(x, 10, 0).rotateXYZ(p.hX, p.hY, lado * p.hZ + p.inercia);
		parte(new Matrix4f(hombro).translate(0, -1, 0), w, 12, 4, u, v, ou, ov, 0.25F, 0, 6);
		Matrix4f codo = new Matrix4f(hombro).translate(0, -4, 0).rotateXYZ(p.codoX, 0, 0.15F * p.inercia).translate(0, -3, 0);
		parte(codo, w, 12, 4, u, v, ou, ov, 0.25F, 6, 12);
	}

	/** Base y capa (inflada) de una caja; ya/yb: franja de alto que se usa de la textura. */
	private void parte(Matrix4f m, int w, int h, int d, int u, int v, int ou, int ov, float inf, int ya, int yb) {
		caja(m, w, h, d, u, v, 0, ya, yb, 1.0F);
		caja(m, w, h, d, ou, ov, inf, ya, yb, 0.5F);
	}

	private void caja(Matrix4f m, int w, int h, int d, int u, int v, float inf, int ya, int yb, float capa) {
		int hh = yb - ya;
		float x = w / 2.0F + inf, y = hh / 2.0F + inf, z = d / 2.0F + inf;
		// +x, -x, +y, -y, +z (frente), -z — mismas caras que el visor
		cara(m, 1, 0, 0, x, y, z, x, y, -z, x, -y, -z, x, -y, z, u + d + w, v + d + ya, d, hh, capa);
		cara(m, -1, 0, 0, -x, y, -z, -x, y, z, -x, -y, z, -x, -y, -z, u, v + d + ya, d, hh, capa);
		cara(m, 0, 1, 0, -x, y, -z, x, y, -z, x, y, z, -x, y, z, u + d, v, w, d, capa);
		cara(m, 0, -1, 0, -x, -y, z, x, -y, z, x, -y, -z, -x, -y, -z, u + d + w, v, w, d, capa);
		cara(m, 0, 0, 1, -x, y, z, x, y, z, x, -y, z, -x, -y, z, u + d, v + d + ya, w, hh, capa);
		cara(m, 0, 0, -1, x, y, -z, -x, y, -z, -x, -y, -z, x, -y, -z, u + 2 * d + w, v + d + ya, w, hh, capa);
	}

	private void cara(Matrix4f m, float nx, float ny, float nz, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2,
		float z2, float x3, float y3, float z3, int fx, int fy, int fw, int fh, float capa) {
		m.transformDirection(n.set(nx, ny, nz)).normalize();
		// luz como el visor: ambiente + sol, pasado a sRGB
		float luz = (float) Math.pow(Math.min(1.0F, 0.54F + 0.48F * Math.max(0, n.dot(SOL))), 1 / 2.2);
		float u0 = fx / 64.0F, v0 = fy / 64.0F, u1 = (fx + fw) / 64.0F, v1 = (fy + fh) / 64.0F;
		m.transformPosition(c[0].set(x0, y0, z0));
		m.transformPosition(c[1].set(x1, y1, z1));
		m.transformPosition(c[2].set(x2, y2, z2));
		m.transformPosition(c[3].set(x3, y3, z3));
		b.vertex(c[0].x, c[0].y, c[0].z).texture(u0, v0).color(luz, luz, luz, capa);
		b.vertex(c[1].x, c[1].y, c[1].z).texture(u1, v0).color(luz, luz, luz, capa);
		b.vertex(c[2].x, c[2].y, c[2].z).texture(u1, v1).color(luz, luz, luz, capa);
		b.vertex(c[3].x, c[3].y, c[3].z).texture(u0, v1).color(luz, luz, luz, capa);
	}
}
