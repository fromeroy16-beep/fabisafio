package fabisafio.hermandad;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.PersistentState;

/** Quién colocó cada mesa, horno o cofre y quién puede usarlo. Se guarda por dimensión y posición. */
public final class CandadosDatos extends PersistentState {
	private static final PersistentState.Type<CandadosDatos> TIPO = new PersistentState.Type<>(CandadosDatos::new, CandadosDatos::leer, null);

	public static final int TODOS = 0, HERMANDAD = 1, YO = 2;

	public static final class Entrada {
		public final UUID dueno;
		public String nombre;
		public int modo;

		Entrada(UUID dueno, String nombre, int modo) {
			this.dueno = dueno;
			this.nombre = nombre;
			this.modo = modo;
		}
	}

	private final Map<String, Entrada> mapa = new HashMap<>();

	public static CandadosDatos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_candados");
	}

	private static String clave(World w, BlockPos p) {
		return w.getRegistryKey().getValue() + "@" + p.asLong();
	}

	public Entrada obtener(World w, BlockPos p) {
		return mapa.get(clave(w, p));
	}

	public void poner(World w, BlockPos p, UUID dueno, String nombre, int modo) {
		mapa.put(clave(w, p), new Entrada(dueno, nombre, modo));
		markDirty();
	}

	public void quitar(World w, BlockPos p) {
		if (mapa.remove(clave(w, p)) != null) {
			markDirty();
		}
	}

	private static CandadosDatos leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		CandadosDatos d = new CandadosDatos();
		NbtList lista = nbt.getList("Candados", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < lista.size(); i++) {
			NbtCompound c = lista.getCompound(i);
			try {
				d.mapa.put(c.getString("K"), new Entrada(UUID.fromString(c.getString("D")), c.getString("N"), c.getInt("M")));
			} catch (IllegalArgumentException e) {
				// entrada rota: se descarta
			}
		}
		return d;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList lista = new NbtList();
		for (Map.Entry<String, Entrada> e : mapa.entrySet()) {
			NbtCompound c = new NbtCompound();
			c.putString("K", e.getKey());
			c.putString("D", e.getValue().dueno.toString());
			c.putString("N", e.getValue().nombre);
			c.putInt("M", e.getValue().modo);
			lista.add(c);
		}
		nbt.put("Candados", lista);
		return nbt;
	}
}
