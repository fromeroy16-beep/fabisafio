package fabisafio.meteoritos;

import fabisafio.bunker.Bunkers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/**
 * El cráter que deja un meteorito: se abre por tandas (6000 bloques por tick) para no atascar el servidor, de dentro hacia
 * fuera, y el fondo se forra de magma, piedra negra y basalto. Igual que el del prototipo; los bloques del búnker no se tocan.
 */
public final class Crater {
	private static final int POR_TICK = 6000;
	private static final int MAGMA = 6;
	private static final Deque<Crater> COLA = new ArrayDeque<>();
	private final ServerWorld nivel;
	private final List<BlockPos> quitar = new ArrayList<>();
	private final List<BlockPos> forrar = new ArrayList<>();
	private int i;
	private int j;
	private int magma;
	private final Random r;

	private Crater(ServerWorld nivel, BlockPos c, Random r, float tamano, float fondoK) {
		this.nivel = nivel;
		this.r = r;
		float escala = tamano * (0.9F + r.nextFloat() * 0.2F);
		int radio = Math.max(6, Math.round(25.0F * escala));
		int hondo = Math.max(3, Math.round(30.0F * escala * fondoK));
		int encima = Math.round(14.0F * Math.max(0.6F, escala));
		float[] bulto = new float[12];
		for (int k = 0; k < bulto.length; k++) {
			bulto[k] = 0.85F + r.nextFloat() * 0.3F;
		}
		for (int dx = -radio - 3; dx <= radio + 3; dx++) {
			for (int dz = -radio - 3; dz <= radio + 3; dz++) {
				double ang = Math.atan2(dz, dx);
				float f = (float) ((ang + Math.PI) / (Math.PI * 2) * bulto.length);
				int k0 = (int) Math.floor(f) % bulto.length;
				int k1 = (k0 + 1) % bulto.length;
				float m = f - (float) Math.floor(f);
				float rr = radio * (bulto[k0] * (1.0F - m) + bulto[k1] * m);
				double dist = Math.sqrt(dx * dx + dz * dz);
				double h = dist / rr;
				if (h > 1.12) {
					continue;
				}
				double paso = Math.max(1.0, rr / hondo);
				int fondo = h < 1.0 ? -Math.min(hondo, (int) Math.floor((rr - dist) / paso) + 1) : 0;
				int techo = h < 1.0 ? (int) Math.round(encima * (1.0 - h * 0.6)) : 0;
				if (h < 1.0) {
					for (int dy = fondo; dy <= techo; dy++) {
						this.quitar.add(c.add(dx, dy, dz));
					}
				}
				for (int dy = fondo - 2; dy < fondo; dy++) {
					this.forrar.add(c.add(dx, dy, dz));
				}
			}
		}
		this.quitar.sort((a, b) -> Double.compare(a.getSquaredDistance(c), b.getSquaredDistance(c)));
	}

	/** Pone en cola un cráter: radio 25 × tamaño, fondoK = cuánto de hondo (1 = lo normal). */
	public static void abrir(ServerWorld nivel, BlockPos centro, Random r, float tamano, float fondoK) {
		COLA.add(new Crater(nivel, centro, r, tamano, fondoK));
	}

	public static void limpiar() {
		COLA.clear();
	}

	public static void avanzar() {
		int presupuesto = POR_TICK;
		while (presupuesto > 0 && !COLA.isEmpty()) {
			Crater c = COLA.peek();
			presupuesto = c.paso(presupuesto);
			if (c.terminado()) {
				COLA.poll();
			}
		}
	}

	private boolean terminado() {
		return this.i >= this.quitar.size() && this.j >= this.forrar.size();
	}

	private static boolean rompible(BlockState s, ServerWorld n, BlockPos p) {
		return !s.isAir() && s.getHardness(n, p) >= 0.0F && n.getBlockEntity(p) == null;
	}

	private int paso(int presupuesto) {
		int banderas = 18;
		while (presupuesto > 0 && this.i < this.quitar.size()) {
			BlockPos p = this.quitar.get(this.i++);
			if (this.nivel.isChunkLoaded(p)) {
				BlockState s = this.nivel.getBlockState(p);
				if ((rompible(s, this.nivel, p) || !s.getFluidState().isEmpty()) && !Bunkers.protegido(this.nivel, p, s)) {
					this.nivel.setBlockState(p, Blocks.AIR.getDefaultState(), banderas);
					presupuesto--;
				}
			}
		}
		while (presupuesto > 0 && this.i >= this.quitar.size() && this.j < this.forrar.size()) {
			BlockPos p = this.forrar.get(this.j++);
			if (!this.nivel.isChunkLoaded(p)) {
				continue;
			}
			BlockState s = this.nivel.getBlockState(p);
			if (!rompible(s, this.nivel, p) || Bunkers.protegido(this.nivel, p, s)) {
				continue;
			}
			float x = this.r.nextFloat();
			BlockState nuevo;
			if (this.magma < MAGMA && this.r.nextFloat() < (float) MAGMA / Math.max(1, this.forrar.size() / 3)) {
				nuevo = Blocks.MAGMA_BLOCK.getDefaultState();
				this.magma++;
			} else if (x < 0.22F) {
				nuevo = Blocks.BLACKSTONE.getDefaultState();
			} else if (x < 0.36F) {
				nuevo = Blocks.BASALT.getDefaultState();
			} else {
				continue;
			}
			this.nivel.setBlockState(p, nuevo, banderas);
			presupuesto--;
			BlockPos arriba = p.up();
			if (this.r.nextFloat() < 0.03F && this.nivel.isAir(arriba) && AbstractFireBlock.canPlaceAt(this.nivel, arriba, Direction.UP)) {
				this.nivel.setBlockState(arriba, AbstractFireBlock.getState(this.nivel, arriba), 3);
			}
		}
		return presupuesto;
	}
}
