package fabisafio.hermandad;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** Todas las hermandades del mundo y los nombres de los jugadores que ya conocemos (para expulsar a quien no está conectado). */
public final class HermandadDatos extends PersistentState {
	private static final PersistentState.Type<HermandadDatos> TIPO = new PersistentState.Type<>(HermandadDatos::new, HermandadDatos::leer, null);

	public final List<Hermandad> lista = new ArrayList<>();
	public final Map<UUID, String> nombres = new LinkedHashMap<>();

	public static HermandadDatos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_hermandades");
	}

	public Hermandad de(UUID jugador) {
		for (Hermandad h : lista) {
			if (h.esMiembro(jugador)) {
				return h;
			}
		}
		return null;
	}

	public Hermandad porNombre(String nombre) {
		for (Hermandad h : lista) {
			if (h.nombre.equalsIgnoreCase(nombre)) {
				return h;
			}
		}
		return null;
	}

	public UUID idDe(String nombre) {
		for (Map.Entry<UUID, String> e : nombres.entrySet()) {
			if (e.getValue().equalsIgnoreCase(nombre)) {
				return e.getKey();
			}
		}
		return null;
	}

	private static UUID uuid(String s) {
		try {
			return UUID.fromString(s);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static HermandadDatos leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		HermandadDatos d = new HermandadDatos();
		NbtList ns = nbt.getList("Nombres", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < ns.size(); i++) {
			NbtCompound c = ns.getCompound(i);
			UUID id = uuid(c.getString("Id"));
			if (id != null) {
				d.nombres.put(id, c.getString("Nombre"));
			}
		}
		NbtList hs = nbt.getList("Hermandades", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < hs.size(); i++) {
			NbtCompound c = hs.getCompound(i);
			UUID id = uuid(c.getString("Id"));
			UUID fundador = uuid(c.getString("Fundador"));
			if (id == null || fundador == null) {
				continue;
			}
			Hermandad h = new Hermandad(id, c.getString("Nombre"), fundador);
			h.color = c.getInt("Color");
			NbtList ms = c.getList("Miembros", NbtElement.COMPOUND_TYPE);
			for (int j = 0; j < ms.size(); j++) {
				NbtCompound m = ms.getCompound(j);
				UUID mid = uuid(m.getString("Id"));
				if (mid != null) {
					Rango r;
					try {
						r = Rango.valueOf(m.getString("Rango"));
					} catch (IllegalArgumentException e) {
						r = Rango.MIEMBRO;
					}
					h.miembros.put(mid, r);
				}
			}
			d.lista.add(h);
		}
		return d;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList ns = new NbtList();
		for (Map.Entry<UUID, String> e : nombres.entrySet()) {
			NbtCompound c = new NbtCompound();
			c.putString("Id", e.getKey().toString());
			c.putString("Nombre", e.getValue());
			ns.add(c);
		}
		nbt.put("Nombres", ns);
		NbtList hs = new NbtList();
		for (Hermandad h : lista) {
			NbtCompound c = new NbtCompound();
			c.putString("Id", h.id.toString());
			c.putString("Nombre", h.nombre);
			c.putString("Fundador", h.fundador.toString());
			c.putInt("Color", h.color);
			NbtList ms = new NbtList();
			for (Map.Entry<UUID, Rango> e : h.miembros.entrySet()) {
				NbtCompound m = new NbtCompound();
				m.putString("Id", e.getKey().toString());
				m.putString("Rango", e.getValue().name());
				ms.add(m);
			}
			c.put("Miembros", ms);
			hs.add(c);
		}
		nbt.put("Hermandades", hs);
		return nbt;
	}
}
