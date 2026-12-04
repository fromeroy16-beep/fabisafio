package fabisafio.economia.mesa;

/** Los juegos de las mesas de apuestas. El orden no se cambia: es el de los registros. */
public enum JuegoMesa {
	BLACKJACK("blackjack", "Blackjack", true, 2, 3),
	COLOR("color", "Color de la ruleta", true, 2, 2),
	MONEDA("moneda", "Cara o cruz", true, 2, 2),
	DADOS("dados", "Dados", true, 2, 3),
	MAYOR("mayor", "Mayor o menor", false, 2, 2),
	RULETA_RUSA("ruleta_rusa", "Ruleta rusa", false, 2, 2),
	RULETA("ruleta", "Ruleta de casino", true, 4, 4);

	public static final JuegoMesa[] VALORES = values();
	public final String id;
	public final String nombre;
	/** Si ya se puede jugar (los demás tienen su mesa pero todavía no abren). */
	public final boolean disponible;
	/** Cuántos bloques mide la mesa hacia donde mira (largo) y hacia la derecha (ancho). */
	public final int largo;
	public final int ancho;

	JuegoMesa(String id, String nombre, boolean disponible, int largo, int ancho) {
		this.id = id;
		this.nombre = nombre;
		this.disponible = disponible;
		this.largo = largo;
		this.ancho = ancho;
	}

	public static JuegoMesa de(String id) {
		for (JuegoMesa j : VALORES) {
			if (j.id.equals(id)) {
				return j;
			}
		}
		return null;
	}
}
