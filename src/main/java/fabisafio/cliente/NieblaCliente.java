package fabisafio.cliente;

/** Niebla de Peñis: niebla gris y espesa (unos 8 bloques) que entra y se va en unos segundos. */
public final class NieblaCliente {
	private static float nivel;
	private static long ultimo = System.nanoTime();

	private NieblaCliente() {
	}

	/** 0 = sin niebla, 1 = niebla completa. Se llama una vez por cuadro desde la niebla del juego. */
	public static float nivel() {
		long ahora = System.nanoTime();
		float dt = Math.min(0.2F, (ahora - ultimo) / 1.0E9F);
		ultimo = ahora;
		float objetivo = MomentoCliente.activos().contains("niebla") ? 1.0F : 0.0F;
		nivel += (objetivo - nivel) * Math.min(1.0F, dt * 0.6F);
		if (Math.abs(objetivo - nivel) < 0.002F) {
			nivel = objetivo;
		}
		return nivel;
	}

	/** El color de la niebla: gris claro de día, oscuro de noche. */
	public static float[] color(float r, float g, float b, float k, float luz) {
		float gr = 0.68F * luz + 0.06F, gg = 0.72F * luz + 0.06F, gb = 0.76F * luz + 0.07F;
		return new float[] {r + (gr - r) * k, g + (gg - g) * k, b + (gb - b) * k};
	}
}
