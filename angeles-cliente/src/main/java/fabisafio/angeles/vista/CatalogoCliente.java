package fabisafio.angeles.vista;

import java.util.HashMap;
import java.util.Map;

/** Ángeles que el servidor ha enseñado a este jugador. No hay ninguna lista guardada en el mod. */
final class CatalogoCliente {
	private static final Map<Integer, AngelVista> INFO = new HashMap<>();

	private CatalogoCliente() {
	}

	static void guardar(InfoPayload p) {
		INFO.put(p.idx(), new AngelVista(p));
	}

	static AngelVista porIdx(int idx) {
		return INFO.get(idx);
	}

	/** Cuántos dibujos de ángel hay (para el rodillo de la máquina). */
	static int n() {
		return Icono.total();
	}

	static void limpiar() {
		INFO.clear();
	}
}
