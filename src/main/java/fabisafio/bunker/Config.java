package fabisafio.bunker;

/** Valores del búnker (los del prototipo por defecto). */
public final class Config {
	/** Si cualquiera puede abrir la puerta a mano (no: solo operadores y creativo). */
	public static final boolean PUERTA_TODOS = false;
	/** Segundos hasta que una puerta abierta a mano se cierra sola. */
	public static final int PUERTA_AUTO = 5;
	/** Segundos hasta que se reabre una puerta que cerraron a mano durante el contador. */
	public static final int PUERTA_REABRIR = 5;

	private Config() {
	}
}
