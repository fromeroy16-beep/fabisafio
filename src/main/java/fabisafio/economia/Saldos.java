package fabisafio.economia;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** El saldo digital de cada jugador, guardado en el mundo. */
public final class Saldos extends PersistentState {
	private static final PersistentState.Type<Saldos> TIPO = new PersistentState.Type<>(Saldos::new, Saldos::leer, null);
	private final Map<UUID, Long> saldos = new HashMap<>();

	public static Saldos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_saldos");
	}

	public long saldo(UUID jugador) {
		return saldos.getOrDefault(jugador, 0L);
	}

	public void poner(UUID jugador, long valor) {
		long v = Math.max(0L, Math.min(Fabitas.MAXIMO, valor));
		if (v == 0L) {
			saldos.remove(jugador);
		} else {
			saldos.put(jugador, v);
		}
		markDirty();
	}

	private static Saldos leer(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		Saldos d = new Saldos();
		NbtList lista = tag.getList("saldos", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < lista.size(); i++) {
			NbtCompound c = lista.getCompound(i);
			try {
				d.saldos.put(UUID.fromString(c.getString("id")), c.getLong("saldo"));
			} catch (IllegalArgumentException ignorado) {
				// una entrada rota no tumba las demás
			}
		}
		return d;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		NbtList lista = new NbtList();
		for (Map.Entry<UUID, Long> e : saldos.entrySet()) {
			NbtCompound c = new NbtCompound();
			c.putString("id", e.getKey().toString());
			c.putLong("saldo", e.getValue());
			lista.add(c);
		}
		tag.put("saldos", lista);
		return tag;
	}
}
