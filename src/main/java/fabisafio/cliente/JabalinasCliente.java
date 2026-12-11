package fabisafio.cliente;

import java.util.LinkedHashSet;
import java.util.Set;

/** Las jabalinas lanzadas que ve este cliente (ids de entidad que el servidor avisó). */
public final class JabalinasCliente {
	private static final Set<Integer> IDS = new LinkedHashSet<>();

	private JabalinasCliente() {
	}

	public static void marcar(int id) {
		IDS.add(id);
		while (IDS.size() > 96) {
			IDS.remove(IDS.iterator().next());
		}
	}

	public static boolean es(int id) {
		return IDS.contains(id);
	}
}
