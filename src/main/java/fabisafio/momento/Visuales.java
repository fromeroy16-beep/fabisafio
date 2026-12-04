package fabisafio.momento;

/** Lo que el cliente necesita saber de los momentos para dibujar (sin el catálogo completo). */
public final class Visuales {
	public static final String VIDA_OCULTA = "vida_oculta";
	public static final String VIDA_OCULTA_CREEPERS = "vida_oculta_creepers";

	private Visuales() {
	}

	/** Los momentos que esconden la vida del jugador. */
	public static boolean ocultaVida(String id) {
		return VIDA_OCULTA.equals(id) || VIDA_OCULTA_CREEPERS.equals(id);
	}
}
