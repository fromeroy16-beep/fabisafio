package fabisafio.cambios;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** Cambios de dificultad activos (se guardan con el mundo). */
public final class Cambios extends PersistentState {
	private static final PersistentState.Type<Cambios> TIPO = new PersistentState.Type<>(Cambios::new, Cambios::leer, null);
	/** Copia rápida para consultar desde cualquier parte del servidor. */
	private static volatile Set<String> activos = Set.of();
	private static final List<Object[]> TAREAS = new ArrayList<>();
	private static long tick;

	private final Set<String> lista = new LinkedHashSet<>();
	/** % con que los mobs sueltan un corazón rojo (cambio "corazones-mobs"). */
	private int corazones = 2;
	private static volatile int probCorazones = 2;

	public static boolean activo(String id) {
		return activos.contains(id);
	}

	public static List<String> activos() {
		return List.copyOf(activos);
	}

	public static Cambios get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_cambios");
	}

	public static void cargar(MinecraftServer server) {
		activos = Set.copyOf(get(server).lista);
		probCorazones = get(server).corazones;
	}

	public static int probCorazones() {
		return probCorazones;
	}

	public static void ponerCorazones(MinecraftServer server, int pct) {
		Cambios c = get(server);
		c.corazones = Math.max(1, Math.min(100, pct));
		probCorazones = c.corazones;
		c.markDirty();
	}

	public static void limpiar() {
		activos = Set.of();
		TAREAS.clear();
	}

	public static void activar(MinecraftServer server, List<String> ids) {
		Cambios c = get(server);
		for (String id : ids) {
			if (Catalogo.de(id) != null && c.lista.add(id)) {
				activos = Set.copyOf(c.lista);
				Efectos.alActivar(server, id);
				Recursos.alActivar(server, id);
			}
		}
		c.markDirty();
		Recursos.avisarClientes(server);
	}

	public static boolean quitar(MinecraftServer server, String id) {
		Cambios c = get(server);
		List<String> quitados = id == null ? List.copyOf(c.lista) : c.lista.contains(id) ? List.of(id) : List.of();
		c.lista.removeAll(quitados);
		activos = Set.copyOf(c.lista);
		c.markDirty();
		quitados.forEach(q -> Recursos.alQuitar(server, q));
		if (!quitados.isEmpty()) {
			Efectos.alQuitar(server);
		}
		Recursos.avisarClientes(server);
		return !quitados.isEmpty();
	}

	/** Algo que pasa unos ticks después (p. ej. el endermite de la perla). */
	public static void despues(int ticks, Runnable r) {
		TAREAS.add(new Object[] {tick + ticks, r});
	}

	public static void tick(MinecraftServer server) {
		tick++;
		if (TAREAS.isEmpty()) {
			return;
		}
		List<Runnable> listos = new ArrayList<>();
		for (Iterator<Object[]> it = TAREAS.iterator(); it.hasNext();) {
			Object[] t = it.next();
			if (tick >= (Long) t[0]) {
				it.remove();
				listos.add((Runnable) t[1]);
			}
		}
		listos.forEach(Runnable::run);
	}

	private static Cambios leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		Cambios c = new Cambios();
		if (nbt.contains("Corazones")) {
			c.corazones = nbt.getInt("Corazones");
		}
		NbtList a = nbt.getList("Activos", NbtElement.STRING_TYPE);
		for (int i = 0; i < a.size(); i++) {
			c.lista.add(a.getString(i));
		}
		return c;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList a = new NbtList();
		for (String s : lista) {
			a.add(NbtString.of(s));
		}
		nbt.put("Activos", a);
		nbt.putInt("Corazones", corazones);
		return nbt;
	}
}
