package fabisafio.economia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
	/** Lo que cada jugador tiene apostado en una partida en curso (si el servidor se reinicia, se le devuelve). */
	private final Map<UUID, Long> pendientes = new HashMap<>();
	/** Apuestas al color de la próxima ruleta: duran hasta que la ruleta gire. */
	private final List<ApuestaColor> colores = new ArrayList<>();

	public record ApuestaColor(UUID jugador, int color, long monto) {
	}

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

	public long pendiente(UUID jugador) {
		return pendientes.getOrDefault(jugador, 0L);
	}

	public void sumarPendiente(UUID jugador, long delta) {
		long v = Math.max(0L, pendiente(jugador) + delta);
		if (v == 0L) {
			pendientes.remove(jugador);
		} else {
			pendientes.put(jugador, v);
		}
		markDirty();
	}

	/** Al arrancar el servidor: lo que quedó apostado en partidas sin terminar vuelve al saldo. */
	public void devolverPendientes() {
		if (pendientes.isEmpty()) {
			return;
		}
		for (Map.Entry<UUID, Long> e : pendientes.entrySet()) {
			poner(e.getKey(), saldo(e.getKey()) + e.getValue());
		}
		pendientes.clear();
		markDirty();
	}

	public List<ApuestaColor> colores() {
		return List.copyOf(colores);
	}

	public void agregarColor(ApuestaColor a) {
		colores.add(a);
		markDirty();
	}

	public boolean quitarColor(ApuestaColor a) {
		boolean b = colores.remove(a);
		if (b) {
			markDirty();
		}
		return b;
	}

	/** Saca todas las apuestas al color (cuando la ruleta ya giró). */
	public List<ApuestaColor> tomarColores() {
		List<ApuestaColor> l = List.copyOf(colores);
		colores.clear();
		markDirty();
		return l;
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
		NbtList pend = tag.getList("pendientes", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < pend.size(); i++) {
			NbtCompound c = pend.getCompound(i);
			try {
				d.pendientes.put(UUID.fromString(c.getString("id")), c.getLong("monto"));
			} catch (IllegalArgumentException ignorado) {
				// una entrada rota no tumba las demás
			}
		}
		NbtList col = tag.getList("colores", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < col.size(); i++) {
			NbtCompound c = col.getCompound(i);
			try {
				d.colores.add(new ApuestaColor(UUID.fromString(c.getString("id")), c.getInt("color"), c.getLong("monto")));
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
		NbtList pend = new NbtList();
		for (Map.Entry<UUID, Long> e : pendientes.entrySet()) {
			NbtCompound c = new NbtCompound();
			c.putString("id", e.getKey().toString());
			c.putLong("monto", e.getValue());
			pend.add(c);
		}
		tag.put("pendientes", pend);
		NbtList col = new NbtList();
		for (ApuestaColor a : colores) {
			NbtCompound c = new NbtCompound();
			c.putString("id", a.jugador().toString());
			c.putInt("color", a.color());
			c.putLong("monto", a.monto());
			col.add(c);
		}
		tag.put("colores", col);
		return tag;
	}
}
