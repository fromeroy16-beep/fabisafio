package fabisafio.agujero;

/** Solo el registro de los agujeros negros (igual que el servidor) para que el cliente los reconozca. */
public final class Agujeros {
	private Agujeros() {
	}

	public static void registrar() {
		AgujeroNegro.registrar();
	}
}
