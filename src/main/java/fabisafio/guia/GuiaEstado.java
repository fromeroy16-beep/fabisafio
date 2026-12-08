package fabisafio.guia;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.PersistentState;

/** Lo que la guía ya mostró a todos: familias de crafteos abiertas (en orden), mobs revelados y la fila de cada anuncio. */
final class GuiaEstado extends PersistentState {
	private static final PersistentState.Type<GuiaEstado> TIPO = new PersistentState.Type<>(GuiaEstado::new, GuiaEstado::leer, null);

	final Set<String> familias = new LinkedHashSet<>();
	/** Ya se abrieron las familias iniciales (madera, piedra, cuero) en este mundo. */
	boolean sembrado;
	/** Una fila por anuncio de mobs: ids separados por coma. */
	final List<List<String>> filas = new ArrayList<>();

	static GuiaEstado get(net.minecraft.server.MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_guia");
	}

	boolean revelado(String mob) {
		for (List<String> f : filas) {
			if (f.contains(mob)) {
				return true;
			}
		}
		return false;
	}

	private static GuiaEstado leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		GuiaEstado e = new GuiaEstado();
		e.sembrado = nbt.getBoolean("Sembrado");
		NbtList a = nbt.getList("Familias", NbtElement.STRING_TYPE);
		for (int i = 0; i < a.size(); i++) {
			e.familias.add(a.getString(i));
		}
		NbtList f = nbt.getList("Filas", NbtElement.STRING_TYPE);
		for (int i = 0; i < f.size(); i++) {
			String s = f.getString(i);
			if (!s.isEmpty()) {
				e.filas.add(new ArrayList<>(List.of(s.split(","))));
			}
		}
		return e;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList a = new NbtList();
		for (String s : familias) {
			a.add(NbtString.of(s));
		}
		nbt.put("Familias", a);
		nbt.putBoolean("Sembrado", sembrado);
		NbtList f = new NbtList();
		for (List<String> fila : filas) {
			f.add(NbtString.of(String.join(",", fila)));
		}
		nbt.put("Filas", f);
		return nbt;
	}
}
