package fabisafio.casa;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** Qué interior le toca a cada casa, de quién es cada casa y dónde quedó por última vez (para salir). */
public final class CasasDatos extends PersistentState {
	private static final PersistentState.Type<CasasDatos> TIPO = new PersistentState.Type<>(CasasDatos::new, CasasDatos::leer, null);

	/** Último sitio conocido de la casa: dimensión, posición de salida y giro. */
	public record Salida(String dim, double x, double y, double z, float giro) {
	}

	private int siguiente;
	private final Map<UUID, Integer> huecos = new HashMap<>();
	private final Map<UUID, UUID> duenos = new HashMap<>();
	private final Map<Integer, Salida> salidas = new HashMap<>();
	private final Set<Integer> construidos = new HashSet<>();

	public static CasasDatos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_casas");
	}

	/** El interior de esta casa (se le asigna uno nuevo la primera vez). */
	public int hueco(UUID casa) {
		Integer h = huecos.get(casa);
		if (h == null) {
			h = siguiente++;
			huecos.put(casa, h);
			markDirty();
		}
		return h;
	}

	public Integer huecoSiExiste(UUID casa) {
		return huecos.get(casa);
	}

	public UUID casaDelHueco(int hueco) {
		for (Map.Entry<UUID, Integer> e : huecos.entrySet()) {
			if (e.getValue() == hueco) {
				return e.getKey();
			}
		}
		return null;
	}

	/** La casa de este jugador (se le crea una la primera vez). */
	public UUID casaDe(UUID jugador) {
		UUID c = duenos.get(jugador);
		if (c == null) {
			c = UUID.randomUUID();
			duenos.put(jugador, c);
			markDirty();
		}
		return c;
	}

	public boolean construido(int hueco) {
		return construidos.contains(hueco);
	}

	public void marcarConstruido(int hueco) {
		if (construidos.add(hueco)) {
			markDirty();
		}
	}

	public Salida salida(int hueco) {
		return salidas.get(hueco);
	}

	public void ponerSalida(int hueco, Salida s) {
		Salida antes = salidas.put(hueco, s);
		if (!s.equals(antes)) {
			markDirty();
		}
	}

	private static CasasDatos leer(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		CasasDatos d = new CasasDatos();
		d.siguiente = tag.getInt("siguiente");
		NbtList l = tag.getList("huecos", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < l.size(); i++) {
			NbtCompound c = l.getCompound(i);
			try {
				UUID casa = UUID.fromString(c.getString("casa"));
				int h = c.getInt("hueco");
				d.huecos.put(casa, h);
				if (c.getBoolean("hecho")) {
					d.construidos.add(h);
				}
				if (c.contains("dim")) {
					d.salidas.put(h, new Salida(c.getString("dim"), c.getDouble("x"), c.getDouble("y"), c.getDouble("z"), c.getFloat("giro")));
				}
			} catch (IllegalArgumentException ignorado) {
				// una entrada rota no tumba las demás
			}
		}
		NbtList dl = tag.getList("duenos", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < dl.size(); i++) {
			NbtCompound c = dl.getCompound(i);
			try {
				d.duenos.put(UUID.fromString(c.getString("jugador")), UUID.fromString(c.getString("casa")));
			} catch (IllegalArgumentException ignorado) {
				// idem
			}
		}
		return d;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registros) {
		tag.putInt("siguiente", siguiente);
		NbtList l = new NbtList();
		for (Map.Entry<UUID, Integer> e : huecos.entrySet()) {
			NbtCompound c = new NbtCompound();
			c.putString("casa", e.getKey().toString());
			c.putInt("hueco", e.getValue());
			c.putBoolean("hecho", construidos.contains(e.getValue()));
			Salida s = salidas.get(e.getValue());
			if (s != null) {
				c.putString("dim", s.dim());
				c.putDouble("x", s.x());
				c.putDouble("y", s.y());
				c.putDouble("z", s.z());
				c.putFloat("giro", s.giro());
			}
			l.add(c);
		}
		tag.put("huecos", l);
		NbtList dl = new NbtList();
		for (Map.Entry<UUID, UUID> e : duenos.entrySet()) {
			NbtCompound c = new NbtCompound();
			c.putString("jugador", e.getKey().toString());
			c.putString("casa", e.getValue().toString());
			dl.add(c);
		}
		tag.put("duenos", dl);
		return tag;
	}
}
