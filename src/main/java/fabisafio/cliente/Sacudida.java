package fabisafio.cliente;

/** Golpe de cámara de los efectos grandes (impacto de un meteorito, la supernova...): la vista tiembla y se calma sola. */
public final class Sacudida {
	private static long desde = -1L;
	private static float fuerza;

	private Sacudida() {
	}

	/** Un golpe de estos grados; si ya hay otro más fuerte, se queda el más fuerte. */
	public static void golpe(float grados) {
		long ahora = System.nanoTime();
		if (desde < 0L || grados >= ahora(ahora)) {
			desde = ahora;
			fuerza = grados;
		}
	}

	private static float ahora(long ahora) {
		if (desde < 0L) {
			return 0.0F;
		}
		float dt = (float) (ahora - desde) / 1.0E9F;
		if (dt > 1.8F) {
			desde = -1L;
			return 0.0F;
		}
		return fuerza * (float) Math.exp(-dt / 0.45F);
	}

	/** Cuántos grados se le suman a la cámara: {giro, cabeceo}. */
	public static float[] desvio() {
		long ahora = System.nanoTime();
		float g = ahora(ahora);
		if (g <= 0.0F) {
			return null;
		}
		double t = (ahora - desde) / 1.0E9;
		return new float[] {(float) (Math.sin(t * 31.0) * 0.7 + Math.sin(t * 47.0 + 1.1) * 0.3) * g,
			(float) (Math.sin(t * 37.0 + 0.6) * 0.7 + Math.sin(t * 53.0 + 2.0) * 0.3) * g};
	}

	public static void limpiar() {
		desde = -1L;
	}
}
