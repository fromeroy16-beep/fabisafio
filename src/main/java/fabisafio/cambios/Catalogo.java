package fabisafio.cambios;

import java.util.List;

/** Cambios de dificultad de la ruleta naranja (lo usan el servidor y el panel). */
public final class Catalogo {
	/** Separador de campos en las líneas que van al panel. */
	public static final String SEP = "\u001f";
	public static final String[] PESTANAS = {"Mobs", "Lugares", "Daño", "Recursos"};

	public record Cambio(String id, int pestana, String nombre) {
	}

	public static final List<Cambio> LISTA = List.of(
		new Cambio("perla-endermite", 0, "Perla trae endermite"),
		new Cambio("endermites-fuertes", 0, "Endermites más fuertes"),
		new Cambio("bloques-creepers", 0, "Romper bloques da creepers"),
		new Cambio("creepers-electricos", 0, "Creepers eléctricos"),
		new Cambio("zombies-trepadores", 0, "Zombies trepadores"),
		new Cambio("zombies-mejorados", 0, "Zombies mejorados"),
		new Cambio("zombies-pico-diamante", 0, "Zombies con pico de diamante"),
		new Cambio("zombies-inteligentes", 0, "Zombies inteligentes (capa 40)"),
		new Cambio("aranas-fuerza", 0, "Arañas con Fuerza III"),
		new Cambio("aranas-fuerza-iv", 0, "Fuerza arácnida"),
		new Cambio("aranas-telarana", 0, "Arañas dejan telaraña"),
		new Cambio("enderman-100-dano", 0, "Enderman 100 de daño"),
		new Cambio("criaturas-detectan-invisibles", 0, "Mobs ven a los invisibles"),
		new Cambio("warden-sculk-shrieker", 0, "Wardens dejan Sculk Shrieker"),
		new Cambio("warden-deep-dark", 1, "Wardens en el Deep Dark"),
		new Cambio("blazes-nether", 1, "Blazes en el Nether"),
		new Cambio("zombies-nether", 1, "Zombies en el Nether"),
		new Cambio("wither-skeleton-nether", 1, "Wither Skeleton en el Nether"),
		new Cambio("wither-skeleton-noche", 1, "Noches de Withers"),
		new Cambio("bogged-noche", 1, "Bogged de noche"),
		new Cambio("stray-overworld", 1, "Stray en el Overworld"),
		new Cambio("aranas-cueva-overworld", 1, "Arañas de cueva de noche"),
		new Cambio("aranas-telaranas", 1, "Arañas de cueva en telarañas"),
		new Cambio("perla", 2, "Perlas 10 de daño"),
		new Cambio("perla-ignora-armadura", 2, "Perlas ignoran armadura"),
		new Cambio("magma", 2, "Magma letal"),
		new Cambio("dano-lava-fuego", 2, "Lava y fuego x3"),
		new Cambio("dano-fuego-lava-x10", 2, "Fuego y lava x10"),
		new Cambio("dano-caida", 2, "Daño de caída x2"),
		new Cambio("fuego-infinito-nether", 2, "Fuego infinito en el Nether"),
		new Cambio("fuego-sin-armadura-nether", 2, "Nether sin armadura arde"),
		new Cambio("dano-boton", 2, "Daño de botón"),
		new Cambio("dano-placa", 2, "Daño de placa"),
		new Cambio("sin-brotes", 3, "Sin brotes"),
		new Cambio("sin-leche", 3, "Sin leche"),
		new Cambio("sin-golems", 3, "Sin gólems"),
		new Cambio("extincion-animales", 3, "Extinción de animales"),
		new Cambio("sin-regeneracion", 3, "Sin regeneración natural"),
		new Cambio("sin-absorcion", 3, "Sin absorción"),
		new Cambio("respirar-bajo-agua", 3, "Puertas sin aire bajo el agua"),
		new Cambio("ahogamiento-aumentado", 3, "Ahogamiento aumentado"),
		new Cambio("dano-puertas", 3, "Daño de puertas"),
		new Cambio("mis-ojos", 3, "Mis Ojos!"),
		new Cambio("corazones-mobs", 3, "Mobs sueltan corazones"),
		new Cambio("candados-hermandad", 3, "Bloqueos nacen para la hermandad"),
		new Cambio("candados-cerrados", 3, "Bloqueos nacen solo para el dueño"),
		new Cambio("sin-saqueo", 3, "Sin saqueo"),
		new Cambio("sin-fortuna", 3, "Sin fortuna"),
		new Cambio("sin-rematar", 3, "Rematar no da botín"),
		new Cambio("sin-botin-spawners", 3, "Spawners sin botín"),
		new Cambio("granjas-saturadas", 3, "Las granjas se agotan"),
		new Cambio("sin-comercio", 3, "Aldeanos sin comercio"),
		new Cambio("sin-encantamientos", 3, "Sin encantamientos"),
		new Cambio("fabitas-verdes", 3, "Circulan fabitas verdes (10)"),
		new Cambio("fabitas-rojas", 3, "Circulan fabitas rojas (100)")
	);

	private Catalogo() {
	}

	public static Cambio de(String id) {
		for (Cambio c : LISTA) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}

	/** Pestañas para el panel de operador (el servidor las manda; el panel no las trae). */
	public static List<String> pestanasLineas() {
		return List.of(PESTANAS);
	}

	/** Los cambios en líneas "id␟pestaña␟nombre" para el panel de operador. */
	public static List<String> lineas() {
		List<String> l = new java.util.ArrayList<>();
		for (Cambio c : LISTA) {
			l.add(c.id() + SEP + c.pestana() + SEP + c.nombre());
		}
		return l;
	}

	/** Solo lo usa el panel de operador (su copia de esta clase viene vacía y se llena con esto); aquí no hace nada. */
	public static void cargar(List<String> pestanas, List<String> cambios) {
	}

	public static int cuantos(int pestana) {
		int n = 0;
		for (Cambio c : LISTA) {
			if (c.pestana() == pestana) {
				n++;
			}
		}
		return n;
	}
}
