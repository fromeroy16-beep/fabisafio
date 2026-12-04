package fabisafio.cambios;

import java.util.Set;

/** En la vista solo se guarda la lista de cambios activos que manda el servidor. */
public final class Recursos {
	public static volatile Set<String> activosCliente = Set.of();

	private Recursos() {
	}
}
