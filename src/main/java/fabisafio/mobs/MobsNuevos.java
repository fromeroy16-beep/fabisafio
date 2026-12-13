package fabisafio.mobs;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

/**
 * Ruleta amarilla: aparición de los mobs nuevos (los que declaran los mods Fabisafio en "fabisafio_mobs.apagados_por_defecto").
 * Nacen apagados; los mobs de vanilla siempre aparecen normal.
 */
public final class MobsNuevos extends PersistentState {
	/** Un mod de mobs nuevos y sus mobs (pestaña del panel). */
	public record Grupo(String nombre, List<String> ids) {
	}

	private static final PersistentState.Type<MobsNuevos> TIPO = new PersistentState.Type<>(MobsNuevos::new, MobsNuevos::leer, null);
	/** Igual que el mod fabisafio-mobs: lo que no deja aparecer mientras están apagados. */
	private static final Set<SpawnReason> BLOQUEADOS = Set.of(SpawnReason.NATURAL, SpawnReason.CHUNK_GENERATION, SpawnReason.STRUCTURE,
		SpawnReason.SPAWNER, SpawnReason.TRIAL_SPAWNER, SpawnReason.PATROL, SpawnReason.REINFORCEMENT, SpawnReason.EVENT, SpawnReason.JOCKEY,
		SpawnReason.TRIGGERED);
	/** Puesto a mano (huevo, /summon, dispensador...): se queda aunque su aparición esté apagada. */
	public static final String TAG_MANUAL = "fabisafio_puesto";
	/** Nombre de la pestaña y los mobs que ya existen en los mods de creepers y criaturas. */
	private static final String[][] INTEGRADOS = {
		{"Creepers", "fabisafio_creepers:nuclear_creeper", "fabisafio_creepers:root_creeper", "fabisafio_creepers:pastel_creeper",
			"fabisafio_creepers:matrioska_creeper", "fabisafio_creepers:resorte_creeper", "fabisafio_creepers:dron_creeper",
			"fabisafio_creepers:telarana_creeper", "fabisafio_creepers:racimo_creeper", "fabisafio_creepers:metal_creeper"},
		{"Criaturas", "fabisafio_criaturas:saltarina", "fabisafio_criaturas:escorpion", "fabisafio_criaturas:escarabajo",
			"fabisafio_criaturas:ciempies", "fabisafio_criaturas:medusa", "fabisafio_criaturas:fantasma", "fabisafio_criaturas:lanzahuesos",
			"fabisafio_criaturas:flashbang", "fabisafio_criaturas:encadenado"},
		{"Creepers", "fabisafio_bestias:creeper_espejo", "fabisafio_bestias:creeper_rojo"},
		{"Mobs del mundo", "fabisafio_bestias:hongo_venenoso", "fabisafio_bestias:pulpo_rio", "fabisafio_bestias:nautilus_volador",
			"fabisafio_bestias:abejorro", "fabisafio_bestias:erizo"},
		{"Arañas", "fabisafio_bestias:arana_acuatica", "fabisafio_bestias:arana_madre", "fabisafio_bestias:arana_tejedora"},
		{"Esqueletos", "fabisafio_bestias:esqueleto_pirata", "fabisafio_bestias:esqueleto_francotirador", "fabisafio_bestias:esqueleto_armado",
			"fabisafio_bestias:esqueleto_bailarin"},
		{"Zombies", "fabisafio_bestias:zombie_hinchado", "fabisafio_bestias:zombie_mochilero", "fabisafio_bestias:zombie_lloron",
			"fabisafio_bestias:zombie_congelado"}};
	private static List<Grupo> grupos;
	private static Set<String> todos;
	private static volatile Set<String> encendidos = Set.of();

	private final Set<String> lista = new LinkedHashSet<>();

	/** Los mobs nuevos de los mods instalados (igual en cliente y servidor). */
	public static synchronized List<Grupo> grupos() {
		if (grupos == null) {
			List<Grupo> g = new ArrayList<>();
			Set<String> t = new LinkedHashSet<>();
			for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
				try {
					CustomValue cv = mod.getMetadata().getCustomValue("fabisafio_mobs");
					if (cv == null || cv.getType() != CustomValue.CvType.OBJECT) {
						continue;
					}
					CustomValue l = cv.getAsObject().get("apagados_por_defecto");
					if (l == null || l.getType() != CustomValue.CvType.ARRAY) {
						continue;
					}
					List<String> ids = new ArrayList<>();
					for (CustomValue v : l.getAsArray()) {
						if (v.getType() == CustomValue.CvType.STRING && t.add(v.getAsString().trim())) {
							ids.add(v.getAsString().trim());
						}
					}
					if (!ids.isEmpty()) {
						// varios mods con el mismo nombre (p. ej. los creepers) van juntos en una sola página del panel
						String nombre = nombre(mod.getMetadata().getName());
						boolean unido = false;
						for (int k = 0; k < g.size(); k++) {
							if (g.get(k).nombre().equals(nombre)) {
								List<String> juntos = new ArrayList<>(g.get(k).ids());
								juntos.addAll(ids);
								g.set(k, new Grupo(nombre, List.copyOf(juntos)));
								unido = true;
								break;
							}
						}
						if (!unido) {
							g.add(new Grupo(nombre, List.copyOf(ids)));
						}
					}
				} catch (Exception ignorado) {
					// metadata rara: se ignora ese mod
				}
			}
			// los mobs de los mods de creepers y criaturas siempre salen en la ruleta amarilla, aunque el jar del servidor no los declare
			for (String[] integrado : INTEGRADOS) {
				List<String> faltan = new ArrayList<>();
				for (int k = 1; k < integrado.length; k++) {
					if (t.add(integrado[k])) {
						faltan.add(integrado[k]);
					}
				}
				if (faltan.isEmpty()) {
					continue;
				}
				boolean unido = false;
				for (int k = 0; k < g.size(); k++) {
					if (g.get(k).nombre().equals(integrado[0])) {
						List<String> juntos = new ArrayList<>(g.get(k).ids());
						juntos.addAll(faltan);
						g.set(k, new Grupo(integrado[0], List.copyOf(juntos)));
						unido = true;
						break;
					}
				}
				if (!unido) {
					g.add(new Grupo(integrado[0], List.copyOf(faltan)));
				}
			}
			g.sort((a, b) -> a.nombre().compareToIgnoreCase(b.nombre()));
			grupos = List.copyOf(g);
			todos = Set.copyOf(t);
		}
		return grupos;
	}

	/** "Fabisafio: creepers" → "Creepers". */
	private static String nombre(String n) {
		int i = n.lastIndexOf(':');
		String s = (i >= 0 ? n.substring(i + 1) : n).trim();
		for (String cola : new String[] {" (servidor)", " (imagen y sonido)"}) {
			if (s.endsWith(cola)) {
				s = s.substring(0, s.length() - cola.length()).trim();
			}
		}
		return s.isEmpty() ? n : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
	}

	/** Los grupos para mandarlos al panel: "Nombre|id,id". El cliente no los saca de sus mods (los "vista" no traen la lista). */
	public static List<String> gruposTexto() {
		List<String> l = new ArrayList<>();
		for (Grupo g : grupos()) {
			l.add(g.nombre() + "|" + String.join(",", g.ids()));
		}
		return l;
	}

	/** Lo contrario de {@link #gruposTexto()}. */
	public static List<Grupo> gruposDeTexto(List<String> lineas) {
		List<Grupo> g = new ArrayList<>();
		for (String l : lineas) {
			int i = l.indexOf('|');
			if (i <= 0) {
				continue;
			}
			List<String> ids = new ArrayList<>();
			for (String id : l.substring(i + 1).split(",")) {
				if (!id.isBlank()) {
					ids.add(id.trim());
				}
			}
			if (!ids.isEmpty()) {
				g.add(new Grupo(l.substring(0, i), List.copyOf(ids)));
			}
		}
		return List.copyOf(g);
	}

	public static boolean esNuevo(String id) {
		grupos();
		return todos.contains(id);
	}

	public static boolean encendido(String id) {
		return encendidos.contains(id);
	}

	public static List<String> encendidos() {
		return List.copyOf(encendidos);
	}

	/** MobEntity.initialize: true si este mob nuevo no debe llegar a existir. Los puestos a mano quedan marcados. */
	public static boolean bloquea(MobEntity m, SpawnReason motivo) {
		String id = Registries.ENTITY_TYPE.getId(m.getType()).toString();
		if (!esNuevo(id)) {
			return false;
		}
		if (!BLOQUEADOS.contains(motivo)) {
			m.addCommandTag(TAG_MANUAL);
			return false;
		}
		return !encendidos.contains(id);
	}

	/**
	 * Un mob nuevo guardado en el mundo (apareció cuando estaba encendido) cuya aparición ahora está apagada: no vuelve.
	 * Se quedan los puestos a mano, los que tienen nombre o son persistentes, y los que van montados.
	 */
	public static boolean sobra(MobEntity m) {
		String id = Registries.ENTITY_TYPE.getId(m.getType()).toString();
		return esNuevo(id) && !encendidos.contains(id) && !m.getCommandTags().contains(TAG_MANUAL) && !m.isPersistent() && !m.hasCustomName()
			&& !m.hasVehicle() && !m.hasPassengers();
	}

	/** Al apagar: los que ya andan sueltos por el mundo también se van. */
	private static void limpiarMundo(MinecraftServer server) {
		for (ServerWorld w : server.getWorlds()) {
			List<MobEntity> fuera = new ArrayList<>();
			for (Entity e : w.iterateEntities()) {
				if (e instanceof MobEntity m && sobra(m)) {
					fuera.add(m);
				}
			}
			fuera.forEach(Entity::discard);
		}
	}

	private static MobsNuevos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_mobs_nuevos");
	}

	public static void cargar(MinecraftServer server) {
		encendidos = Set.copyOf(get(server).lista);
	}

	public static void limpiar() {
		encendidos = Set.of();
	}

	public static void encender(MinecraftServer server, List<String> ids) {
		MobsNuevos m = get(server);
		for (String id : ids) {
			if (esNuevo(id)) {
				m.lista.add(id);
			}
		}
		encendidos = Set.copyOf(m.lista);
		m.markDirty();
	}

	/** id null = todos. */
	public static boolean apagar(MinecraftServer server, String id) {
		MobsNuevos m = get(server);
		boolean ok = id == null ? !m.lista.isEmpty() : m.lista.remove(id);
		if (id == null) {
			m.lista.clear();
		}
		encendidos = Set.copyOf(m.lista);
		m.markDirty();
		limpiarMundo(server);
		return ok;
	}

	private static MobsNuevos leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		MobsNuevos m = new MobsNuevos();
		NbtList a = nbt.getList("Encendidos", NbtElement.STRING_TYPE);
		for (int i = 0; i < a.size(); i++) {
			m.lista.add(a.getString(i));
		}
		return m;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList a = new NbtList();
		for (String s : lista) {
			a.add(NbtString.of(s));
		}
		nbt.put("Encendidos", a);
		return nbt;
	}
}
