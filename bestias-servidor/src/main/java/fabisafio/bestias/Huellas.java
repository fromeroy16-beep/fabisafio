package fabisafio.bestias;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Bloques que dejan algunas bestias y que se quitan solos: telarañas de la tejedora y nieve del zombie congelado. */
public final class Huellas {
	private record Huella(ServerWorld w, BlockPos p, Block b, long hasta) {
	}

	private static final List<Huella> LISTA = new ArrayList<>();

	private Huellas() {
	}

	/** Pone el bloque si ahí hay aire (y no está protegido) y lo quita a los "ticks". */
	public static boolean poner(ServerWorld w, BlockPos p, Block b, int ticks) {
		if (!w.isAir(p) || Util.protegido(w, p) || LISTA.size() > 600) {
			return false;
		}
		w.setBlockState(p, b.getDefaultState(), 3);
		LISTA.add(new Huella(w, p.toImmutable(), b, w.getTime() + ticks));
		return true;
	}

	static void tick(ServerWorld w) {
		if (LISTA.isEmpty() || w.getTime() % 10L != 0L) {
			return;
		}
		Iterator<Huella> it = LISTA.iterator();
		while (it.hasNext()) {
			Huella h = it.next();
			if (h.w() != w) {
				continue;
			}
			if (w.getTime() >= h.hasta()) {
				if (w.isChunkLoaded(h.p()) && w.getBlockState(h.p()).isOf(h.b())) {
					w.setBlockState(h.p(), Blocks.AIR.getDefaultState(), 3);
				}
				it.remove();
			}
		}
	}
}
