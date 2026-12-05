package fabisafio.supernova;

import fabisafio.bunker.Bunkers;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Lo que rompe la supernova al explotar (solo con /destruccion si): cada columna de su círculo, de arriba abajo hasta el vacío, de
 * dentro hacia fuera al ritmo en que crece la esfera. Los bloques del búnker no se tocan y las columnas bajo el búnker (y un
 * margen alrededor) tampoco, para que siga en pie sobre su pilar.
 */
public final class SupernovaRomper {
	private static final int BLOQUES_POR_TICK = 30000;
	private static final int COLUMNAS_POR_TICK = 450;
	private static final int MARGEN_BUNKER = 4;
	private static final BlockState AIRE = Blocks.AIR.getDefaultState();
	private static final List<Trabajo> TRABAJOS = new ArrayList<>();

	private SupernovaRomper() {
	}

	static Trabajo empezar(ServerWorld nivel, double x, double z, float radioMax) {
		Trabajo t = new Trabajo(nivel, x, z, radioMax);
		TRABAJOS.add(t);
		return t;
	}

	public static int cancelarTodos() {
		int n = TRABAJOS.size();
		TRABAJOS.clear();
		return n;
	}

	public static void alTick(MinecraftServer servidor) {
		if (TRABAJOS.isEmpty()) {
			return;
		}
		int bloques = BLOQUES_POR_TICK;
		int columnas = COLUMNAS_POR_TICK;
		Iterator<Trabajo> it = TRABAJOS.iterator();
		while (it.hasNext() && bloques > 0 && columnas > 0) {
			Trabajo t = it.next();
			ServerWorld nivel = t.nivel;
			int arriba = nivel.getTopY() - 1;
			int abajo = nivel.getBottomY();
			BlockPos.Mutable pos = new BlockPos.Mutable();
			while (!t.terminado() && t.dist[t.siguiente] <= t.limite && bloques > 0 && columnas > 0) {
				int x = t.cx + t.dx[t.siguiente];
				int z = t.cz + t.dz[t.siguiente];
				if (t.enBunker(x, z)) {
					t.siguiente++;
					continue;
				}
				int y = t.yPendiente == Integer.MIN_VALUE ? arriba : t.yPendiente;
				for (; y >= abajo && bloques > 0; y--) {
					pos.set(x, y, z);
					BlockState estado = nivel.getBlockState(pos);
					if (!estado.isAir() && !Bunkers.protegido(nivel, pos, estado)) {
						nivel.setBlockState(pos, AIRE, 18);
						bloques--;
					}
				}
				if (y < abajo) {
					t.yPendiente = Integer.MIN_VALUE;
					t.siguiente++;
					columnas--;
				} else {
					t.yPendiente = y;
				}
			}
			if (t.terminado()) {
				it.remove();
			}
		}
	}

	public static void alApagar(MinecraftServer servidor) {
		TRABAJOS.clear();
	}

	static final class Trabajo {
		final ServerWorld nivel;
		final int cx;
		final int cz;
		final int[] dx;
		final int[] dz;
		final float[] dist;
		final int[][] cajas;
		int siguiente;
		float limite;
		int yPendiente = Integer.MIN_VALUE;

		Trabajo(ServerWorld nivel, double x, double z, float radioMax) {
			this.nivel = nivel;
			this.cx = (int) Math.floor(x);
			this.cz = (int) Math.floor(z);
			this.cajas = Bunkers.cajas(nivel, MARGEN_BUNKER);
			int r = (int) Math.ceil(radioMax);
			int lado = 2 * r + 1;
			long[] tmp = new long[lado * lado];
			int n = 0;
			for (int a = -r; a <= r; a++) {
				for (int b = -r; b <= r; b++) {
					int d2 = a * a + b * b;
					if (d2 <= radioMax * radioMax) {
						tmp[n++] = (long) d2 << 32 | (long) (a + 32768) << 16 | b + 32768;
					}
				}
			}
			Arrays.sort(tmp, 0, n);
			this.dx = new int[n];
			this.dz = new int[n];
			this.dist = new float[n];
			for (int i = 0; i < n; i++) {
				this.dx[i] = (int) (tmp[i] >> 16 & 65535L) - 32768;
				this.dz[i] = (int) (tmp[i] & 65535L) - 32768;
				this.dist[i] = (float) Math.sqrt(tmp[i] >>> 32);
			}
		}

		boolean terminado() {
			return this.siguiente >= this.dx.length;
		}

		/** Si esa columna cae sobre el búnker (con su margen): no se toca de arriba abajo. */
		boolean enBunker(int x, int z) {
			for (int[] c : this.cajas) {
				if (x >= c[0] && x <= c[1] && z >= c[2] && z <= c[3]) {
					return true;
				}
			}
			return false;
		}
	}
}
