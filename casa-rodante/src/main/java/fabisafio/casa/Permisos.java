package fabisafio.casa;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Quién puede usar la casa rodante: los roleplayers de /reglas (y el dueño), los de /roleplay y los operadores.
 * Se pregunta a los otros mods por reflexión, así este no depende de ellos.
 */
final class Permisos {
	private static Method reglas, roleplay;
	private static boolean buscado;

	private Permisos() {
	}

	static boolean puede(ServerPlayerEntity p) {
		if (p.hasPermissionLevel(2)) {
			return true;
		}
		buscar();
		return llamar(reglas, p) || llamar(roleplay, p.getUuid());
	}

	private static synchronized void buscar() {
		if (buscado) {
			return;
		}
		buscado = true;
		reglas = metodo("fabisafio.reglas.Reglas", "puedeEspiar", ServerPlayerEntity.class);
		roleplay = metodo("fabisafio.roleplay.Roleplay", "esRoleplayer", UUID.class);
	}

	private static Method metodo(String clase, String nombre, Class<?> tipo) {
		try {
			Method m = Class.forName(clase, true, Permisos.class.getClassLoader()).getDeclaredMethod(nombre, tipo);
			m.setAccessible(true);
			return m;
		} catch (Throwable t) {
			return null;
		}
	}

	private static boolean llamar(Method m, Object arg) {
		if (m == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(m.invoke(null, arg));
		} catch (Throwable t) {
			return false;
		}
	}
}
