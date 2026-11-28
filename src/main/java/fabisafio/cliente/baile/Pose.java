package fabisafio.cliente.baile;

/** Pose de un bailarín en un momento del golpe (calcada del visor aprobado). */
final class Pose {
	private static final float[] P = {0.1F, 0.25F, 0.4F, 0.6F, 0.97F};
	private static final float[] DX = {0.2F, 0.6F, 0.0F, -0.7F, -0.5F};
	private static final float[] DY = {-0.55F, 0.55F, 0.45F, 0.0F, -0.5F};
	private static final float[] ROLL = {0.0F, -0.24F, 0.0F, 0.24F, 0.12F};
	private static final float[] YAW = {0.05F, 0.3F, 0.0F, -0.3F, -0.18F};
	private static final float[] CAB_Z = {-0.05F, -0.22F, 0.0F, 0.2F, 0.12F};
	private static final float[] CAB_X = {-0.2F, -0.35F, -0.35F, -0.3F, -0.1F};
	private static final float PI2 = (float) (Math.PI * 2);

	float dX, dY, roll;
	float raizY, raizRy, raizRz, raizSy;
	float torsoX, torsoY, torsoZ;
	float cabX, cabY, cabZ;
	float hX, hY, hZ, inercia, codoX;

	private static float clave(float[] v, float f) {
		int n = P.length;
		int i = n - 1;
		for (int k = 0; k < n; k++) {
			if (P[k] <= f) {
				i = k;
			}
		}
		float p0 = P[i];
		float p1 = i + 1 < n ? P[i + 1] : P[0] + 1.0F;
		float x = f < p0 ? f + 1.0F : f;
		float t = (x - p0) / (p1 - p0);
		float a = v[(i - 1 + n) % n], b = v[i], c = v[(i + 1) % n], d = v[(i + 2) % n];
		float t2 = t * t, t3 = t2 * t;
		return 0.5F * (2 * b + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (-a + 3 * b - 3 * c + d) * t3);
	}

	private static float fr(float x) {
		return ((x % 1.0F) + 1.0F) % 1.0F;
	}

	private static float tarde(float[] v, float f, float d) {
		return clave(v, fr(f - d));
	}

	void calcular(float b) {
		float f = fr(b);
		dX = clave(DX, f);
		dY = clave(DY, f);
		roll = clave(ROLL, f);
		float rebote = (float) (Math.exp(-6 * f) * Math.sin(PI2 * 2.2F * f));
		float a;
		if (f < 0.6F) {
			a = (float) Math.pow(1 - f / 0.6F, 2);
		} else if (f >= 0.85F) {
			a = (float) Math.pow((f - 0.85F) / 0.15F, 2);
		} else {
			a = -0.25F * (float) Math.sin(Math.PI * (f - 0.6F) / 0.25F);
		}
		float lado = (float) Math.sin(PI2 * (f + 0.08F));
		float aa = Math.max(0, a);

		raizRy = -0.15F * lado;
		raizRz = 0.1F * lado;
		raizY = -18 - 1.2F * aa + 0.5F * rebote;
		raizSy = 1 - 0.04F * aa;

		float yawP = tarde(YAW, f, 0.03F);
		torsoX = 0.14F * a + 0.06F * rebote;
		torsoY = yawP;
		torsoZ = -0.6F * tarde(ROLL, f, 0.03F) + 0.05F * rebote;

		cabX = tarde(CAB_X, f, 0.07F) + 0.14F * a + 0.12F * rebote;
		cabY = -0.5F * yawP + 0.1F * (float) Math.sin(PI2 * (f - 0.1F));
		cabZ = 1.3F * tarde(CAB_Z, f, 0.08F);

		// brazos arriba que se mecen adelante y atrás (juntos): en el golpe pegan hacia adelante y vuelven suave hacia atrás
		float v = f < 0.45F ? (float) Math.pow(f / 0.45F, 0.7) : (float) Math.pow(1 - (f - 0.45F) / 0.55F, 1.6);
		inercia = 0.0F;
		hX = -2.55F + 0.55F - 2 * 0.55F * v - 0.1F * rebote;
		hY = 0.06F * yawP;
		hZ = 0.35F;
		codoX = -0.2F - 0.9F * (1 - v) + 0.25F * rebote;
	}
}
