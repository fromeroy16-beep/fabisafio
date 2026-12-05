package fabisafio.bunker;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Lo que el momento del búnker en marcha le pide a las puertas. */
public final class MomentoBunker {
	private MomentoBunker() {
	}

	/** Si la puerta de ese origen la maneja el momento (entonces nadie la abre ni la cierra a mano). */
	public static boolean gestionaPuerta(World nivel, BlockPos origen) {
		return false;
	}
}
