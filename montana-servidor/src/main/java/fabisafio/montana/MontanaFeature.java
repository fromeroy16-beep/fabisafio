package fabisafio.montana;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.noise.NoiseConfig;

/** Pone la montaña en cada chunk que se genera cerca del centro; lo demás del mundo queda como siempre. */
public final class MontanaFeature extends Feature<DefaultFeatureConfig> {
	private static final BlockState AIRE = Blocks.AIR.getDefaultState();
	private static final BlockState PASTO = Blocks.GRASS_BLOCK.getDefaultState();
	private static final BlockState TIERRA = Blocks.DIRT.getDefaultState();
	/** Igual que la paleta del boceto: el número es el que usa montana.bin. */
	private static final BlockState[] PALETA = new BlockState[25];

	static {
		PALETA[1] = PASTO;
		PALETA[2] = TIERRA;
		PALETA[3] = Blocks.STONE.getDefaultState();
		PALETA[4] = Blocks.ANDESITE.getDefaultState();
		PALETA[5] = Blocks.GRAVEL.getDefaultState();
		PALETA[6] = Blocks.COARSE_DIRT.getDefaultState();
		PALETA[7] = Blocks.COBBLESTONE.getDefaultState();
		PALETA[8] = Blocks.STONE_BRICKS.getDefaultState();
		PALETA[9] = Blocks.MOSSY_STONE_BRICKS.getDefaultState();
		PALETA[10] = Blocks.OAK_LOG.getDefaultState();
		PALETA[11] = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
		PALETA[12] = Blocks.SPRUCE_LOG.getDefaultState();
		PALETA[13] = Blocks.SPRUCE_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
		PALETA[14] = Blocks.DEEPSLATE.getDefaultState();
		PALETA[15] = Blocks.LODESTONE.getDefaultState();
		PALETA[16] = Blocks.SNOW_BLOCK.getDefaultState();
		PALETA[17] = Blocks.CHISELED_STONE_BRICKS.getDefaultState();
		PALETA[18] = Blocks.MOSS_BLOCK.getDefaultState();
		PALETA[19] = Blocks.SMOOTH_BASALT.getDefaultState();
		PALETA[20] = Blocks.CYAN_TERRACOTTA.getDefaultState();
		PALETA[21] = Blocks.TUFF.getDefaultState();
		PALETA[22] = Blocks.DIRT_PATH.getDefaultState();
		PALETA[23] = Blocks.DARK_OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
		PALETA[24] = Blocks.DARK_OAK_LOG.getDefaultState();
		for (int i = 1; i < PALETA.length; i++) {
			if (PALETA[i] == null) {
				PALETA[i] = Blocks.STONE.getDefaultState();
			}
		}
	}

	/** Dónde hay baranda (x, y, z del bloque), para que cada poste se una al de al lado. */
	private static volatile Set<Integer> barandas;

	public MontanaFeature() {
		super(DefaultFeatureConfig.CODEC);
	}

	/** ¿Esta columna cae dentro del círculo de la montaña? Lo de afuera (losas, barandas, faroles del boceto) no se pone. */
	private static boolean dentro(int x, int z) {
		return (long) x * x + (long) z * z <= (long) Montana.RADIO * Montana.RADIO;
	}

	private static int clave(int x, int y, int z) {
		return ((x + 512) & 0x3FF) << 20 | ((y + 512) & 0x3FF) << 10 | ((z + 512) & 0x3FF);
	}

	private static Set<Integer> barandas(MontanaDatos d) {
		Set<Integer> s = barandas;
		if (s == null) {
			s = new HashSet<>();
			for (int[] c : d.cercos) {
				if (dentro(c[0], c[2])) {
					s.add(clave(c[0], MontanaDatos.bloqueY(c[1]), c[2]));
				}
			}
			barandas = s;
		}
		return s;
	}

	@Override
	public boolean generate(FeatureContext<DefaultFeatureConfig> ctx) {
		StructureWorldAccess w = ctx.getWorld();
		BlockPos o = ctx.getOrigin();
		int cx = o.getX() >> 4, cz = o.getZ() >> 4;
		int x0 = cx << 4, z0 = cz << 4;
		// ¿el chunk está cerca del centro?
		long dx = x0 > 0 ? x0 : (x0 + 15 < 0 ? -(x0 + 15) : 0);
		long dz = z0 > 0 ? z0 : (z0 + 15 < 0 ? -(z0 + 15) : 0);
		long alcance = Montana.RADIO + Montana.FALDA;
		if (dx * dx + dz * dz > alcance * alcance) {
			return false;
		}

		MontanaDatos d = MontanaDatos.get();
		ServerWorld sw = w.toServerWorld();
		ChunkGenerator gen = ctx.getGenerator();
		NoiseConfig ruido = sw.getChunkManager().getNoiseConfig();
		int base = Montana.base(w, gen, ruido);
		Chunk ch = w.getChunk(cx, cz);
		int fondo = w.getBottomY(), tope = w.getTopY();
		BlockPos.Mutable p = new BlockPos.Mutable();
		long radio2 = (long) Montana.RADIO * Montana.RADIO;

		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = x0 + lx, z = z0 + lz;
				long r2 = (long) x * x + (long) z * z;
				if (r2 <= radio2) {
					columna(d, ch, p, x, z, lx, lz, base, fondo, tope);
				} else if (r2 <= alcance * alcance) {
					falda(d, w, gen, ruido, ch, p, x, z, lx, lz, base, fondo, tope, Math.sqrt(r2));
				}
			}
		}
		extras(d, ch, p, cx, cz, base, fondo, tope);
		return true;
	}

	/** Columna de la montaña: los bloques del boceto, y se despeja lo natural que sobresale. */
	private static void columna(MontanaDatos d, Chunk ch, BlockPos.Mutable p, int x, int z, int lx, int lz, int base, int fondo, int tope) {
		int off = ((x + d.n) * d.sx + (z + d.n)) * d.sy;
		int yBase = base + d.y0;
		for (int g = 0; g < d.sy; g++) {
			int y = yBase + g;
			if (y < fondo || y >= tope) {
				continue;
			}
			int b = d.celdas[off + g] & 0xFF;
			ch.setBlockState(p.set(x, y, z), b == 0 ? AIRE : PALETA[b], false);
		}
		int alto = Math.min(tope - 1, ch.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, lx, lz));
		for (int y = yBase + d.sy; y <= alto; y++) {
			ch.setBlockState(p.set(x, y, z), AIRE, false);
		}
	}

	/** Y del primer aire sobre la montaña en su borde, en la dirección de (x, z): de ahí arranca la rampa, sin escalón. */
	private static int inicioFalda(MontanaDatos d, int x, int z, double r, int base) {
		double k = Montana.RADIO / r;
		int bx = (int) Math.round(x * k), bz = (int) Math.round(z * k);
		if (bx < -d.n || bx > d.n || bz < -d.n || bz > d.n) {
			return base;
		}
		int off = ((bx + d.n) * d.sx + (bz + d.n)) * d.sy;
		for (int g = d.sy - 1; g >= 0; g--) {
			if (d.celdas[off + g] != 0) {
				return base + d.y0 + g + 1;
			}
		}
		return base;
	}

	/** Rampa suave desde el pie de la montaña hasta el terreno natural. */
	private static void falda(MontanaDatos d, StructureWorldAccess w, ChunkGenerator gen, NoiseConfig ruido, Chunk ch, BlockPos.Mutable p,
			int x, int z, int lx, int lz, int base, int fondo, int tope, double r) {
		int nat;
		try {
			nat = gen.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, w, ruido);   // primer aire sobre el suelo natural
		} catch (RuntimeException e) {
			return;
		}
		double t = Math.min(1.0, (r - Montana.RADIO) / Montana.FALDA);
		double s = t * t * (3 - 2 * t);
		int inicio = inicioFalda(d, x, z, r, base);
		int meta = (int) Math.round(inicio + (nat - inicio) * s);
		if (meta > nat) {
			for (int y = Math.max(nat, fondo); y < meta && y < tope; y++) {
				ch.setBlockState(p.set(x, y, z), y == meta - 1 ? PASTO : TIERRA, false);
			}
		} else if (meta < nat) {
			int alto = Math.min(tope - 1, Math.max(nat, ch.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, lx, lz)));
			for (int y = Math.max(meta, fondo); y <= alto; y++) {
				ch.setBlockState(p.set(x, y, z), AIRE, false);
			}
			for (int y = Math.max(meta - 4, fondo); y < meta && y < tope; y++) {
				ch.setBlockState(p.set(x, y, z), y == meta - 1 ? PASTO : TIERRA, false);
			}
		}
	}

	/** Losas del camino, barandas y faroles de este chunk. */
	private static void extras(MontanaDatos d, Chunk ch, BlockPos.Mutable p, int cx, int cz, int base, int fondo, int tope) {
		BlockState losa = Blocks.STONE_BRICK_SLAB.getDefaultState();
		for (int[] e : d.losas) {
			if (dentro(e[0], e[2])) {
				poner(ch, p, cx, cz, e[0], base + MontanaDatos.bloqueY(e[1]), e[2], losa, fondo, tope);
			}
		}
		Set<Integer> hay = barandas(d);
		for (int[] e : d.cercos) {
			if (!dentro(e[0], e[2])) {
				continue;
			}
			int y = MontanaDatos.bloqueY(e[1]);
			BlockState poste = Blocks.SPRUCE_FENCE.getDefaultState()
				.with(FenceBlock.NORTH, hay.contains(clave(e[0], y, e[2] - 1)))
				.with(FenceBlock.SOUTH, hay.contains(clave(e[0], y, e[2] + 1)))
				.with(FenceBlock.EAST, hay.contains(clave(e[0] + 1, y, e[2])))
				.with(FenceBlock.WEST, hay.contains(clave(e[0] - 1, y, e[2])));
			poner(ch, p, cx, cz, e[0], base + y, e[2], poste, fondo, tope);
		}
		BlockState farol = Blocks.LANTERN.getDefaultState();
		for (int[] e : d.faroles) {
			if (dentro(e[0], e[2])) {
				poner(ch, p, cx, cz, e[0], base + MontanaDatos.bloqueY(e[1]), e[2], farol, fondo, tope);
			}
		}
	}

	private static void poner(Chunk ch, BlockPos.Mutable p, int cx, int cz, int x, int y, int z, BlockState estado, int fondo, int tope) {
		if ((x >> 4) != cx || (z >> 4) != cz || y < fondo || y >= tope) {
			return;
		}
		ch.setBlockState(p.set(x, y, z), estado, false);
	}
}
