package fabisafio.reglas;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * A los roleplayers no se les ve el nombre sobre la cabeza: van en un equipo del marcador con la etiqueta oculta.
 * Solo se toca a quien no tiene equipo o ya está en este (el de los fantasmas de ángeles lo devuelve aquí al revivir).
 */
final class NombresOcultos {
	static final String EQUIPO = "fabisafio_roleplay";
	private static Method roleplay;
	private static boolean buscado;

	private NombresOcultos() {
	}

	static void tick(MinecraftServer s) {
		Scoreboard sb = s.getScoreboard();
		for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
			Team actual = p.getScoreboardTeam();
			boolean enEste = actual != null && EQUIPO.equals(actual.getName());
			boolean rp = esRoleplayer(p);
			if (rp && actual == null) {
				sb.addScoreHolderToTeam(p.getNameForScoreboard(), equipo(sb));
			} else if (!rp && enEste) {
				sb.removeScoreHolderFromTeam(p.getNameForScoreboard(), actual);
			}
		}
	}

	private static Team equipo(Scoreboard sb) {
		Team t = sb.getTeam(EQUIPO);
		if (t == null) {
			t = sb.addTeam(EQUIPO);
		}
		if (t.getNameTagVisibilityRule() != AbstractTeam.VisibilityRule.NEVER) {
			t.setNameTagVisibilityRule(AbstractTeam.VisibilityRule.NEVER);
		}
		return t;
	}

	/** Roleplayer de /reglas (sin contar al dueño) o de /roleplay. */
	private static boolean esRoleplayer(ServerPlayerEntity p) {
		if (Reglas.roleplayerDeReglas(p)) {
			return true;
		}
		if (!buscado) {
			buscado = true;
			try {
				roleplay = Class.forName("fabisafio.roleplay.Roleplay", true, NombresOcultos.class.getClassLoader())
					.getDeclaredMethod("esRoleplayer", UUID.class);
				roleplay.setAccessible(true);
			} catch (Throwable t) {
				roleplay = null;
			}
		}
		try {
			return roleplay != null && Boolean.TRUE.equals(roleplay.invoke(null, p.getUuid()));
		} catch (Throwable t) {
			return false;
		}
	}
}
