package fabisafio.bunker;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Los búnkers construidos en el mundo. */
public final class Bunkers {
	private Bunkers() {
	}

	/** Si esa posición cae dentro de la caja de algún búnker. */
	public static boolean enCaja(World nivel, BlockPos p) {
		return false;
	}
}
