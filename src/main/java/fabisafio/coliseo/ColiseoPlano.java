package fabisafio.coliseo;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * El plano del coliseo en coordenadas locales: x crece hacia dentro (de la entrada al tesoro), z a los lados (centrado en 0) e y hacia arriba
 * (y = 0 es el aire sobre el suelo). {@link #celda} dice qué bloque va en cada punto, o null si ahí no se toca nada.
 * <p>
 * Recorrido: porche → vestíbulo → sala 1 (Brute) → pasillo con reja → sala 2 (Gólem) → pasillo con reja → arena circular (Rey Wither) → pasillo con reja → tesoro.
 */
final class ColiseoPlano {
	static final int HA = 30;
	static final int CX = 159;
	static final int R = 36;

	/** Una sala o pasillo rectangular: el interior es de aire y alrededor lleva dos bloques de muro, suelo y techo. */
	static final class Sala {
		final int x0, x1, z0, z1, techo;
		final boolean abiertaAtras, grande;
		final int paso;

		Sala(int x0, int x1, int z0, int z1, int techo, boolean abiertaAtras, boolean grande, int paso) {
			this.x0 = x0;
			this.x1 = x1;
			this.z0 = z0;
			this.z1 = z1;
			this.techo = techo;
			this.abiertaAtras = abiertaAtras;
			this.grande = grande;
			this.paso = paso;
		}

		boolean dentro(int x, int y, int z) {
			return x >= x0 && x <= x1 && z >= z0 && z <= z1 && y >= 0 && y <= techo;
		}

		boolean conMuro(int x, int y, int z) {
			return x >= (abiertaAtras ? x0 : x0 - 2) && x <= x1 + 2 && z >= z0 - 2 && z <= z1 + 2 && y >= -2 && y <= techo + 2;
		}

		boolean lampara(int x, int z) {
			return Math.floorMod(x - x0, paso) == paso / 2 && (grande ? Math.floorMod(z, 8) == 0 && Math.abs(z) < Math.min(-z0, z1) : z == 0);
		}
	}

	static final Sala ENTRADA = new Sala(-5, -1, -3, 3, 5, true, false, 4);
	static final Sala VESTIBULO = new Sala(0, 12, -6, 6, 7, false, false, 4);
	static final Sala SALA1 = new Sala(13, 53, -20, 20, 23, false, true, 8);
	static final Sala PASILLO1 = new Sala(54, 63, -3, 3, 6, false, false, 4);
	static final Sala SALA2 = new Sala(64, 112, -24, 24, 25, false, true, 8);
	static final Sala PASILLO2 = new Sala(113, 122, -3, 3, 6, false, false, 4);
	static final Sala ACCESO = new Sala(123, 133, -3, 3, 6, false, false, 4);
	static final Sala SALIDA = new Sala(185, 195, -3, 3, 6, false, false, 4);
	static final Sala TESORO = new Sala(196, 211, -4, 4, 6, false, false, 4);
	static final Sala[] SALAS = {ENTRADA, VESTIBULO, SALA1, PASILLO1, SALA2, PASILLO2, ACCESO, SALIDA, TESORO};

	/** Las rejas que se abren al caer cada jefe: x fijo, z de -3 a 3, y de 0 a 6. */
	static final int[] REJA_X = {54, 113, 195};

	/** Límites del recorrido completo, para recorrerlo al construir o demoler. */
	static final int X_MIN = -5, X_MAX = 213, Y_MIN = -2, Y_MAX = HA + 1, Z_MIN = -(R + 2), Z_MAX = R + 2;

	record Cofre(int sala, Direction cara) {
	}

	static final Map<Long, Cofre> COFRES = new HashMap<>();

	static {
		for (int i = 0; i < 6; i++) {
			COFRES.put(BlockPos.asLong(18 + 6 * i, 0, -20), new Cofre(0, Direction.SOUTH));
		}
		for (int i = 0; i < 8; i++) {
			COFRES.put(BlockPos.asLong(68 + 5 * i, 0, -24), new Cofre(1, Direction.SOUTH));
			COFRES.put(BlockPos.asLong(68 + 5 * i, 0, 24), new Cofre(1, Direction.NORTH));
		}
		for (int i = 0; i < 7; i++) {
			for (int y = 0; y < 2; y++) {
				COFRES.put(BlockPos.asLong(198 + 2 * i, y, -4), new Cofre(2, Direction.SOUTH));
				COFRES.put(BlockPos.asLong(198 + 2 * i, y, 4), new Cofre(2, Direction.NORTH));
			}
		}
	}

	private ColiseoPlano() {
	}

	// ---------------------------------------------------------------- consultas

	static Sala salaEn(int x, int y, int z) {
		for (Sala s : SALAS) {
			if (s.dentro(x, y, z)) {
				return s;
			}
		}
		return null;
	}

	private static int d2(int x, int z) {
		return (x - CX) * (x - CX) + z * z;
	}

	static boolean enArena(int x, int y, int z) {
		return y >= 0 && y < HA && d2(x, z) <= R * R;
	}

	static boolean esInterior(int x, int y, int z) {
		return salaEn(x, y, z) != null || enArena(x, y, z);
	}

	/** En qué sala de jefe está este punto (0 Brute, 1 Gólem, 2 arena del Rey) o -1. */
	static int salaJefe(int x, int z) {
		if (z >= -20 && z <= 20 && x >= 13 && x <= 53) {
			return 0;
		}
		if (z >= -24 && z <= 24 && x >= 64 && x <= 112) {
			return 1;
		}
		if (d2(x, z) <= R * R && x >= 123 && x <= 195) {
			return 2;
		}
		return -1;
	}

	// ---------------------------------------------------------------- bloques

	private static BlockState b(net.minecraft.block.Block bl) {
		return bl.getDefaultState();
	}

	private static int hash(int x, int y, int z) {
		int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return (h & 0x7fffffff) % 10;
	}

	private static BlockState muro(int x, int y, int z, boolean exterior) {
		int n = hash(x, y, z);
		if (exterior) {
			return n < 5 ? b(Blocks.BLACKSTONE) : n < 8 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
		}
		return n < 6 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : n < 8 ? b(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)
			: n < 9 ? b(Blocks.BLACKSTONE) : b(Blocks.POLISHED_BLACKSTONE);
	}

	private static BlockState suelo(int x, int z) {
		boolean par = ((x + z) & 1) == 0;
		if (x < 13) {
			return par ? b(Blocks.POLISHED_BLACKSTONE) : b(Blocks.POLISHED_BLACKSTONE_BRICKS);
		}
		if (x <= 53) {
			int r2 = (x - 33) * (x - 33) + z * z;
			if (r2 < 16) {
				return b(Blocks.RED_NETHER_BRICKS);
			}
			if (r2 >= 225 && r2 < 256) {
				return b(Blocks.GILDED_BLACKSTONE);
			}
			return par ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.BLACKSTONE);
		}
		if (x <= 63) {
			return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
		}
		if (x <= 112) {
			int r2 = (x - 88) * (x - 88) + z * z;
			if (r2 < 25) {
				return b(Blocks.RED_NETHER_BRICKS);
			}
			if (r2 >= 324 && r2 < 361) {
				return b(Blocks.GILDED_BLACKSTONE);
			}
			return par ? b(Blocks.POLISHED_BASALT) : b(Blocks.BLACKSTONE);
		}
		if (x <= 122) {
			return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
		}
		if (x <= 195) {
			int r2 = d2(x, z);
			if (r2 < 25) {
				return b(Blocks.RED_NETHER_BRICKS);
			}
			if (r2 >= 64 && r2 < 81 || r2 >= 400 && r2 < 441) {
				return b(Blocks.GILDED_BLACKSTONE);
			}
			return par ? b(Blocks.POLISHED_BLACKSTONE) : b(Blocks.BLACKSTONE);
		}
		return z == 0 ? b(Blocks.GILDED_BLACKSTONE) : b(Blocks.POLISHED_BLACKSTONE_BRICKS);
	}

	private static BlockState cadena() {
		return b(Blocks.CHAIN);
	}

	private static BlockState farol() {
		return b(Blocks.LANTERN).with(LanternBlock.HANGING, true);
	}

	private static BlockState reja() {
		return b(Blocks.IRON_BARS).with(PaneBlock.NORTH, true).with(PaneBlock.SOUTH, true);
	}

	/**
	 * El bloque que va en (x, y, z) o null si no se toca. {@code abiertos}: bits de las salas ya vencidas (rejas abiertas).
	 * Los bloques con orientación salen en la orientación local; quien construye los gira.
	 */
	static BlockState celda(int x, int y, int z, int abiertos) {
		Sala s = salaEn(x, y, z);
		if (s != null) {
			return interior(s, x, y, z, abiertos);
		}
		if (enArena(x, y, z)) {
			return arena(x, y, z);
		}
		return cascara(x, y, z);
	}

	private static BlockState interior(Sala s, int x, int y, int z, int abiertos) {
		Cofre c = COFRES.get(BlockPos.asLong(x, y, z));
		if (c != null) {
			return b(Blocks.CHEST).with(ChestBlock.FACING, c.cara()).with(ChestBlock.CHEST_TYPE, ChestType.SINGLE);
		}
		for (int i = 0; i < REJA_X.length; i++) {
			if (x == REJA_X[i] && Math.abs(z) <= 3 && y <= 6) {
				return (abiertos & (1 << i)) != 0 ? b(Blocks.AIR) : reja();
			}
		}
		if (s == SALA1 && Math.abs(z) == 20 && x >= 15 && x <= 51 && (x - 15) % 6 == 0) {
			return columna(y, SALA1.techo);
		}
		if (s == SALA2 && Math.abs(z) == 24 && x >= 70 && x <= 110 && (x - 70) % 5 == 0) {
			return columna(y, SALA2.techo);
		}
		if (s.grande && s.lampara(x, z) && y >= s.techo - 3) {
			return y == s.techo - 3 ? farol() : cadena();
		}
		return b(Blocks.AIR);
	}

	private static BlockState columna(int y, int techo) {
		if (y == 0 || y == techo) {
			return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
		}
		if (y == 4 || y == techo - 4) {
			return b(Blocks.GILDED_BLACKSTONE);
		}
		return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
	}

	private static BlockState arena(int x, int y, int z) {
		int d2 = d2(x, z);
		if (d2 >= 29 * 29) {
			int nivel = (int) (Math.sqrt(d2) - 28.0);
			if (y < nivel) {
				return y == nivel - 1 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.BLACKSTONE);
			}
		}
		if (y >= HA - 4 && Math.floorMod(x - CX, 8) == 0 && Math.floorMod(z, 8) == 0 && d2 <= 33 * 33) {
			return y == HA - 4 ? farol() : cadena();
		}
		return b(Blocks.AIR);
	}

	private static BlockState cascara(int x, int y, int z) {
		Sala duena = null;
		for (Sala s : SALAS) {
			if (s.conMuro(x, y, z)) {
				duena = s;
				break;
			}
		}
		boolean cilindro = y >= -2 && y <= HA + 1 && d2(x, z) <= (R + 2) * (R + 2);
		if (duena == null && !cilindro) {
			return null;
		}
		// suelo bajo un interior
		if (y == -1 && esInterior(x, 0, z)) {
			return suelo(x, z);
		}
		if (y == -2) {
			return b(Blocks.BLACKSTONE);
		}
		// techo bajo el que hay un interior: lámparas
		if (esInterior(x, y - 1, z)) {
			Sala debajo = salaEn(x, y - 1, z);
			if (debajo != null && y - 1 == debajo.techo && debajo.lampara(x, z)) {
				return b(Blocks.SHROOMLIGHT);
			}
			if (debajo == null && y == HA && Math.floorMod(x - CX, 8) == 0 && Math.floorMod(z, 8) == 0 && d2(x, z) <= 33 * 33) {
				return b(Blocks.SHROOMLIGHT);
			}
		}
		// capa pegada al interior: bandas; las demás, piedra sin más
		boolean pegado = esInterior(x - 1, y, z) || esInterior(x + 1, y, z) || esInterior(x, y, z - 1) || esInterior(x, y, z + 1)
			|| esInterior(x, y - 1, z) || esInterior(x, y + 1, z);
		if (!pegado) {
			return muro(x, y, z, true);
		}
		boolean lateral = esInterior(x - 1, y, z) || esInterior(x + 1, y, z) || esInterior(x, y, z - 1) || esInterior(x, y, z + 1);
		if (lateral && y >= 2 && y % 6 == 3) {
			return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
		}
		return muro(x, y, z, false);
	}
}
