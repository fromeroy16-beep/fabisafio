package fabisafio.angeles.vista;

/** Lo que el servidor le ha contado al jugador de un ángel: solo nombre, rareza y textos. */
final class AngelVista {
	final int idx;
	final String nombre;
	final int rareza;
	final String rarezaNombre;
	final int rarezaColor;
	final boolean guardian;
	final String familiaTxt;
	final String habilidad;
	final String detalle;
	final String titulo;
	final String efecto;
	final String resumen;
	final String uso;

	AngelVista(InfoPayload p) {
		this.idx = p.idx();
		this.nombre = p.nombre();
		this.rareza = p.rareza();
		this.rarezaNombre = p.rarezaNombre();
		this.rarezaColor = p.rarezaColor();
		this.guardian = p.guardian();
		this.familiaTxt = p.familia();
		this.habilidad = p.habilidad();
		this.detalle = p.detalle();
		this.titulo = p.titulo();
		this.efecto = p.efecto();
		this.resumen = p.resumen();
		this.uso = p.uso();
	}

	String nombreCompleto() {
		return this.nombre;
	}

	String familia() {
		return this.familiaTxt;
	}

	boolean legendario() {
		return this.rareza == 4;
	}
}
