package fabisafio.coliseo;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossBar;

/** Los tres jefes del coliseo. */
public enum TipoJefe {
	BRUTE("brute", "Brute gladiador", BossBar.Color.RED),
	GOLEM("golem", "Gólem de magma", BossBar.Color.YELLOW),
	REY("rey", "Rey Wither", BossBar.Color.PURPLE);

	public final String id;
	public final String nombre;
	public final BossBar.Color color;

	TipoJefe(String id, String nombre, BossBar.Color color) {
		this.id = id;
		this.nombre = nombre;
		this.color = color;
	}

	public String tag() {
		return "fab_jefe_" + id;
	}

	/**
	 * Vida efectiva según los jugadores presentes (con 16: Brute 25600, Gólem 18000, Rey 15000). La vida real es siempre {@link #REAL}
	 * y el daño que reciben se escala (ver {@code Jefes.factorDano}), porque Minecraft no deja pasar de 1024.
	 */
	public double vida(int jugadores) {
		int n = Math.max(1, jugadores);
		return switch (this) {
			case BRUTE -> 800.0 + 1550.0 * n;
			case GOLEM -> 400.0 + 1100.0 * n;
			default -> 600.0 + 900.0 * n;
		};
	}

	public static final double REAL = 1024.0;

	public static TipoJefe de(Entity e) {
		for (TipoJefe t : values()) {
			if (e.getCommandTags().contains(t.tag())) {
				return t;
			}
		}
		return null;
	}
}
