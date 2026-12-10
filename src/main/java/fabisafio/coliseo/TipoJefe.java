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

	/** Vida según los jugadores presentes: el Brute 200 + 25 por jugador; el Gólem y el Rey, la mitad. */
	public double vida(int jugadores) {
		int n = Math.max(1, jugadores);
		return this == BRUTE ? 200.0 + 25.0 * n : 100.0 + 12.5 * n;
	}

	public static TipoJefe de(Entity e) {
		for (TipoJefe t : values()) {
			if (e.getCommandTags().contains(t.tag())) {
				return t;
			}
		}
		return null;
	}
}
