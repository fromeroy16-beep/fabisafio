package fabisafio.mobs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;

/** Vida, daño y velocidad por mob (como mobstats de fabisafio-mobs), guardado con el mundo. -1 = vanilla. */
@SuppressWarnings("unchecked")
public final class MobsVida extends PersistentState {
	/** Marca de los mobs a los que el panel les cambió algo: si después se vuelve a vanilla, al cargarse se les devuelve lo normal. */
	public static final String TAG = "fabisafio_stats";
	public static final double MAX_VIDA = 1024.0, MAX_DANO = 2048.0, MIN_VEL = 0.01, MAX_VEL = 2.0;
	private static final PersistentState.Type<MobsVida> TIPO = new PersistentState.Type<>(MobsVida::new, MobsVida::leer, null);
	private static volatile Map<String, double[]> datos = Map.of();

	private final Map<String, double[]> mapa = new TreeMap<>();

	/** Va después de los demás mods: lo del panel es lo que queda (p. ej. sobre el fabisafio-mobs viejo). */
	private static final Identifier FASE = Identifier.of("fabisafio", "vida_panel");
	/** Lo que tiene guardado el mod viejo fabisafio-mobs (si está instalado): a esos mobs siempre se les pone lo del panel. */
	private static Map<String, ?> viejo;

	public static void registrar() {
		ServerEntityEvents.ENTITY_LOAD.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, FASE);
		ServerEntityEvents.ENTITY_LOAD.register(FASE, (e, w) -> {
			if (e instanceof LivingEntity le && !(e instanceof PlayerEntity)) {
				aplicar(le, le.age < 2, pisado(le));
			}
		});
		if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("fabisafio_mobs")) {
			try {
				viejo = (Map<String, ?>) Class.forName("fabisafio.mobs.MobsStats").getMethod("datos").invoke(null);
			} catch (ReflectiveOperationException | RuntimeException ex) {
				fabisafio.Fabisafio.LOG.warn("[mobs] no se pudo leer el fabisafio-mobs viejo", ex);
			}
			fabisafio.Fabisafio.LOG.warn("[mobs] el mod fabisafio-mobs viejo está instalado: choca con el panel de mobs, quítalo");
		}
	}

	/** El mod viejo está instalado (para avisar a los operadores). */
	public static boolean hayViejo() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("fabisafio_mobs");
	}

	private static boolean pisado(LivingEntity le) {
		return viejo != null && viejo.containsKey(Registries.ENTITY_TYPE.getId(le.getType()).toString());
	}

	private static MobsVida get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_vida");
	}

	public static void cargar(MinecraftServer server) {
		datos = Map.copyOf(get(server).mapa);
	}

	public static void limpiar() {
		datos = Map.of();
	}

	/** "id vida daño velocidad probabilidad" por cada mob con valores propios y por cada mob nuevo (para el panel). */
	public static List<String> texto() {
		List<String> l = new ArrayList<>();
		Map<String, Integer> p = Reemplazos.efectivas();
		datos.forEach((k, v) -> l.add(k + " " + v[0] + " " + v[1] + " " + v[2] + " " + p.getOrDefault(k, -1)));
		p.forEach((k, v) -> {
			if (!datos.containsKey(k)) {
				l.add(k + " -1.0 -1.0 -1.0 " + v);
			}
		});
		return l;
	}

	public static void cambiar(MinecraftServer server, String id, int campo, double valor) {
		MobsVida m = get(server);
		List<String> tocados = new ArrayList<>();
		if (campo == 3 || campo == 4 || campo == -3) {
			// probabilidad: 3 = poner %, 4 = volver al de siempre, -3 = todas al de siempre
			Reemplazos.poner(server, campo == -3 ? null : id, campo == 3 ? (int) Math.round(valor) : -1);
			return;
		}
		if (campo == -2) {
			tocados.addAll(m.mapa.keySet());
			m.mapa.clear();
		} else {
			Identifier i = Identifier.tryParse(id);
			if (i == null || !Registries.ENTITY_TYPE.containsId(i)) {
				return;
			}
			if (campo == -1) {
				m.mapa.remove(id);
			} else if (campo >= 0 && campo <= 2) {
				double v = campo == 0 ? Math.max(1.0, Math.min(MAX_VIDA, valor))
					: campo == 1 ? Math.max(0.0, Math.min(MAX_DANO, valor)) : Math.max(MIN_VEL, Math.min(MAX_VEL, valor));
				double[] d = m.mapa.computeIfAbsent(id, k -> new double[] {-1.0, -1.0, -1.0});
				d[campo] = v;
			} else {
				return;
			}
			tocados.add(id);
		}
		m.markDirty();
		datos = Map.copyOf(m.mapa);
		for (String t : tocados) {
			reaplicar(server, t);
		}
	}

	private static void reaplicar(MinecraftServer server, String id) {
		for (ServerWorld w : server.getWorlds()) {
			List<LivingEntity> lista = new ArrayList<>();
			for (Entity e : w.iterateEntities()) {
				if (e instanceof LivingEntity le && !(e instanceof PlayerEntity) && Registries.ENTITY_TYPE.getId(e.getType()).toString().equals(id)) {
					lista.add(le);
				}
			}
			for (LivingEntity le : lista) {
				aplicar(le, true, true);
			}
		}
	}

	/** Vuelve a poner lo del panel (o lo de vanilla) a un mob; p. ej. cuando un cambio naranja deja de tocarle el daño. */
	public static void reaplicar(LivingEntity le) {
		aplicar(le, false, true);
	}

	private static void aplicar(LivingEntity le, boolean curar, boolean forzar) {
		double[] d = datos.get(Registries.ENTITY_TYPE.getId(le.getType()).toString());
		// guardado con valores del panel que ya no están: se le devuelve lo de vanilla
		if (d == null && !forzar && !le.getCommandTags().contains(TAG)) {
			return;
		}
		if (d != null) {
			le.addCommandTag(TAG);
		} else {
			le.removeCommandTag(TAG);
		}
		double[] v = d != null ? d : new double[] {-1.0, -1.0, -1.0};
		poner(le, EntityAttributes.GENERIC_MAX_HEALTH, v[0]);
		poner(le, EntityAttributes.GENERIC_ATTACK_DAMAGE, v[1]);
		poner(le, EntityAttributes.GENERIC_MOVEMENT_SPEED, v[2]);
		if (curar || le.getHealth() > le.getMaxHealth()) {
			le.setHealth(le.getMaxHealth());
		}
	}

	@SuppressWarnings("unchecked")
	private static void poner(LivingEntity le, RegistryEntry<EntityAttribute> attr, double propio) {
		EntityAttributeInstance inst = le.getAttributeInstance(attr);
		if (inst == null) {
			return;
		}
		if (propio >= 0.0) {
			inst.setBaseValue(propio);
			return;
		}
		try {
			DefaultAttributeContainer def = DefaultAttributeRegistry.get((EntityType<? extends LivingEntity>) le.getType());
			if (def != null && def.has(attr)) {
				inst.setBaseValue(def.getBaseValue(attr));
			}
		} catch (Exception ignorado) {
			// tipo sin atributos por defecto
		}
	}

	private static MobsVida leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		MobsVida m = new MobsVida();
		NbtCompound c = nbt.getCompound("Mobs");
		for (String k : c.getKeys()) {
			NbtCompound x = c.getCompound(k);
			m.mapa.put(k, new double[] {x.getDouble("Vida"), x.getDouble("Dano"), x.contains("Velocidad") ? x.getDouble("Velocidad") : -1.0});
		}
		return m;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtCompound c = new NbtCompound();
		mapa.forEach((k, v) -> {
			NbtCompound x = new NbtCompound();
			x.putDouble("Vida", v[0]);
			x.putDouble("Dano", v[1]);
			x.putDouble("Velocidad", v[2]);
			c.put(k, x);
		});
		nbt.put("Mobs", c);
		return nbt;
	}
}
