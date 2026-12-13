package fabisafio.reglas;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Quién es roleplayer y quién es el dueño, para los demás módulos (y para el mod de la montaña, por reflexión). */
public final class Roles {
	private static Method roleplay;
	private static boolean buscado;

	private Roles() {
	}

	/** Roleplayer de /reglas o de /roleplay. */
	public static boolean esRoleplayer(PlayerEntity p) {
		if (!(p instanceof ServerPlayerEntity sp)) {
			return false;
		}
		if (Reglas.roleplayerDeReglas(sp)) {
			return true;
		}
		if (!buscado) {
			buscado = true;
			try {
				roleplay = Class.forName("fabisafio.roleplay.Roleplay", true, Roles.class.getClassLoader()).getDeclaredMethod("esRoleplayer", UUID.class);
				roleplay.setAccessible(true);
			} catch (Throwable t) {
				roleplay = null;
			}
		}
		try {
			return roleplay != null && Boolean.TRUE.equals(roleplay.invoke(null, sp.getUuid()));
		} catch (Throwable t) {
			return false;
		}
	}

	/** El dueño del servidor (el de /reglas). */
	public static boolean esDueno(PlayerEntity p) {
		return p instanceof ServerPlayerEntity sp && Reglas.esDuenoJugador(sp);
	}
}
