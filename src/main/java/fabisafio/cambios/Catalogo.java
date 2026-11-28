package fabisafio.cambios;

import java.util.List;

/** Cambios de dificultad de la ruleta naranja (lo usan el servidor y el panel). */
public final class Catalogo {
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
		new Cambio("aranas-telaranas", 1, "Arañas de cueva en telarañas")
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
