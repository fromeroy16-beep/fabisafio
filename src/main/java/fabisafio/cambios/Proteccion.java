package fabisafio.cambios;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * ¿Este bloque está protegido por otro mod del servidor (por ejemplo la montaña)? Los mods se conectan con el entrypoint
 * "fabisafio:proteccion", así este mod no necesita saber nada de ellos y funciona igual si no están.
 */
public final class Proteccion {
	private static volatile List<BiPredicate<World, BlockPos>> fuentes;

	private Proteccion() {
	}

	public static boolean protegido(World w, BlockPos pos) {
		if (fabisafio.zonas.Zonas.protegido(w, pos)) {
			return true;
		}
		List<BiPredicate<World, BlockPos>> f = fuentes;
		if (f == null) {
			f = cargar();
		}
		for (BiPredicate<World, BlockPos> p : f) {
			if (p.test(w, pos)) {
				return true;
			}
		}
		return false;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static synchronized List<BiPredicate<World, BlockPos>> cargar() {
		if (fuentes == null) {
			List<BiPredicate<World, BlockPos>> l = new ArrayList<>();
			for (BiPredicate p : FabricLoader.getInstance().getEntrypoints("fabisafio:proteccion", BiPredicate.class)) {
				l.add(p);
			}
			fuentes = l;
		}
		return fuentes;
	}
}
