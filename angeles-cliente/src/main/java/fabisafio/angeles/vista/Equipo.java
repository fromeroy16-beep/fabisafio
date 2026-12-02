package fabisafio.angeles.vista;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Team;

public final class Equipo {
	private Equipo() {
	}

	public static boolean esFantasma(Entity e) {
		if (!(e instanceof PlayerEntity)) {
			return false;
		}
		Team t = e.getScoreboardTeam();
		return t != null && "fabisafio_fantasmas".equals(t.getName());
	}
}
