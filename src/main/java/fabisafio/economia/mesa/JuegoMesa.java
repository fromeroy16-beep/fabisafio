package fabisafio.economia.mesa;

/** Los juegos de las mesas de apuestas. El orden no se cambia: es el de los registros. */
public enum JuegoMesa {
	BLACKJACK("blackjack", "Blackjack", true),
	COLOR("color", "Color de la ruleta", true),
	MONEDA("moneda", "Cara o cruz", true),
	DADOS("dados", "Dados", true),
	MAYOR("mayor", "Mayor o menor", false),
	RULETA_RUSA("ruleta_rusa", "Ruleta rusa", false),
	RULETA("ruleta", "Ruleta de casino", true);

	public static final JuegoMesa[] VALORES = values();
	public final String id;
	public final String nombre;
	/** Si ya se puede jugar (los demás tienen su mesa pero todavía no abren). */
	public final boolean disponible;

	JuegoMesa(String id, String nombre, boolean disponible) {
		this.id = id;
		this.nombre = nombre;
		this.disponible = disponible;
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
