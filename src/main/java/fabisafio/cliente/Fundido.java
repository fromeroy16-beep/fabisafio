package fabisafio.cliente;

final class Fundido {
	private final float subir;
	private final float bajar;
	private float k;
	private long ultimo;

	Fundido(float subir, float bajar) {
		this.subir = subir;
		this.bajar = bajar;
	}

	float avanzar(boolean visible) {
		return avanzar(visible, bajar);
	}

	float avanzar(boolean visible, float bajarAhora) {
		long ahora = System.nanoTime();
		float dt = (ahora - ultimo) / 1.0E9F;
		if (ultimo == 0L || dt > 0.5F) {
			dt = 0.0F;
		}
		ultimo = ahora;
		k = visible ? Math.min(1.0F, k + dt / subir) : Math.max(0.0F, k - dt / bajarAhora);
		return k * k * (3.0F - 2.0F * k);
	}

	boolean apagado() {
		return k == 0.0F;
	}

	void cero() {
		k = 0.0F;
	}
}
