package fabisafio.bunker;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

/**
 * Lo que había antes del búnker: cada bloque que la obra (ladera, explanada y estructura) cambia se anota una vez con su
 * estado original (y el contenido de cofres, hornos, etc.). Se guarda comprimido en la carpeta del mundo y al demoler el
 * búnker se vuelve a poner todo como estaba.
 */
final class Respaldo {
	private static final String CARPETA = "fabisafio_bunkers";

	private final LongOpenHashSet vistos = new LongOpenHashSet();
	final LongArrayList posiciones = new LongArrayList();
	final IntArrayList estados = new IntArrayList();
	final List<BlockState> paleta = new ArrayList<>();
	private final Map<BlockState, Integer> indice = new HashMap<>();
	final Map<Long, NbtCompound> contenidos = new HashMap<>();

	/** Anota el estado actual de p, solo la primera vez (lo que había antes de la obra). */
	void anotar(ServerWorld w, BlockPos p) {
		long k = p.asLong();
		if (!vistos.add(k)) {
			return;
		}
		BlockState s = w.getBlockState(p);
		posiciones.add(k);
		estados.add(indice.computeIfAbsent(s, x -> {
			paleta.add(x);
			return paleta.size() - 1;
		}));
		if (s.hasBlockEntity()) {
			BlockEntity be = w.getBlockEntity(p);
			if (be != null) {
				contenidos.put(k, be.createNbtWithIdentifyingData(w.getRegistryManager()));
			}
		}
	}

	void anotarCaja(ServerWorld w, BlockPos esquina, int sx, int sy, int sz) {
		BlockPos.Mutable p = new BlockPos.Mutable();
		for (int y = 0; y < sy; y++) {
			for (int z = 0; z < sz; z++) {
				for (int x = 0; x < sx; x++) {
					anotar(w, p.set(esquina.getX() + x, esquina.getY() + y, esquina.getZ() + z));
				}
			}
		}
	}

	private static Path archivo(MinecraftServer server, Bunkers.Bunker b) {
		String nombre = b.clave().replaceAll("[^A-Za-z0-9_-]", "_");
		return server.getSavePath(WorldSavePath.ROOT).resolve(CARPETA).resolve(nombre + ".nbt");
	}

	void guardar(MinecraftServer server, Bunkers.Bunker b) {
		try {
			NbtCompound t = new NbtCompound();
			NbtList pal = new NbtList();
			for (BlockState s : paleta) {
				pal.add(NbtHelper.fromBlockState(s));
			}
			t.put("paleta", pal);
			t.put("pos", new NbtLongArray(posiciones.toLongArray()));
			t.put("estado", new NbtIntArray(estados.toIntArray()));
			NbtList be = new NbtList();
			for (Map.Entry<Long, NbtCompound> e : contenidos.entrySet()) {
				NbtCompound c = new NbtCompound();
				c.putLong("p", e.getKey());
				c.put("d", e.getValue());
				be.add(c);
			}
			t.put("contenidos", be);
			Path f = archivo(server, b);
			Files.createDirectories(f.getParent());
			NbtIo.writeCompressed(t, f);
		} catch (Exception ex) {
			System.err.println("[fabisafio] no pude guardar el terreno original del búnker " + b.nombre() + ": " + ex);
		}
	}

	/** El respaldo de este búnker, o null si no hay (búnkeres hechos antes de esta versión). */
	static Respaldo leer(MinecraftServer server, Bunkers.Bunker b) {
		Path f = archivo(server, b);
		if (!Files.exists(f)) {
			return null;
		}
		try {
			NbtCompound t = NbtIo.readCompressed(f, NbtSizeTracker.ofUnlimitedBytes());
			Respaldo r = new Respaldo();
			NbtList pal = t.getList("paleta", NbtElement.COMPOUND_TYPE);
			for (int i = 0; i < pal.size(); i++) {
				r.paleta.add(NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), pal.getCompound(i)));
			}
			r.posiciones.addElements(0, t.getLongArray("pos"));
			r.estados.addElements(0, t.getIntArray("estado"));
			NbtList be = t.getList("contenidos", NbtElement.COMPOUND_TYPE);
			for (int i = 0; i < be.size(); i++) {
				NbtCompound c = be.getCompound(i);
				r.contenidos.put(c.getLong("p"), c.getCompound("d"));
			}
			return r.posiciones.size() == r.estados.size() ? r : null;
		} catch (Exception ex) {
			System.err.println("[fabisafio] no pude leer el terreno original del búnker " + b.nombre() + ": " + ex);
			return null;
		}
	}

	static void borrar(MinecraftServer server, Bunkers.Bunker b) {
		try {
			Files.deleteIfExists(archivo(server, b));
		} catch (Exception ignorado) {
			// queda el archivo; no molesta
		}
	}

	/** Pone de vuelta el bloque número i (con su contenido si tenía). */
	void restaurar(ServerWorld w, int i, BlockPos.Mutable p) {
		long k = posiciones.getLong(i);
		p.set(BlockPos.unpackLongX(k), BlockPos.unpackLongY(k), BlockPos.unpackLongZ(k));
		int e = estados.getInt(i);
		BlockState s = e >= 0 && e < paleta.size() ? paleta.get(e) : Blocks.AIR.getDefaultState();
		if (w.getBlockState(p) != s) {
			w.setBlockState(p, s, 18);
		}
		NbtCompound c = contenidos.get(k);
		if (c != null) {
			BlockEntity be = w.getBlockEntity(p);
			if (be != null) {
				be.read(c, w.getRegistryManager());
				be.markDirty();
			}
		}
	}
}
