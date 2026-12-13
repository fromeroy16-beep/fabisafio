package fabisafio.mobs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

/**
 * Probabilidades de los mobs nuevos: cuando nace solo un mob normal (zombie, esqueleto, araña, creeper, calamar...), con cierta
 * probabilidad nace en su lugar uno de los mobs nuevos que le toca por lugar (si ese mob está encendido en la ruleta amarilla).
 * El % de cada uno se cambia en el panel (Vida y daño → Probabilidad).
 */
public final class Reemplazos extends PersistentState {
	private static final PersistentState.Type<Reemplazos> TIPO = new PersistentState.Type<>(Reemplazos::new, Reemplazos::leer, null);
	public static final String NS = "fabisafio_bestias";

	private record Regla(String id, Set<String> huespedes, BiPredicate<ServerWorldAccess, BlockPos> donde, int defecto) {
	}

	private static final Set<String> ZOMBIE = Set.of("minecraft:zombie"), ESQUELETO = Set.of("minecraft:skeleton"),
		ARANA = Set.of("minecraft:spider"), CREEPER = Set.of("minecraft:creeper"), CALAMAR = Set.of("minecraft:squid", "minecraft:glow_squid"),
		HOSTILES = Set.of("minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:creeper");
	private static final BiPredicate<ServerWorldAccess, BlockPos> CUALQUIERA = (w, p) -> true;

	private static final List<Regla> REGLAS = new ArrayList<>();
	private final Map<String, Integer> prob = new HashMap<>();
	private static volatile Map<String, Integer> probs = Map.of();
	private static MinecraftServer servidor;

	static {
		regla("hongo_venenoso", ZOMBIE, (w, p) -> biomas(w, p, BiomeKeys.DARK_FOREST, BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP) || cueva(w, p), 15);
		regla("pulpo_rio", CALAMAR, (w, p) -> w.getBiome(p).isIn(BiomeTags.IS_RIVER) || biomas(w, p, BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP), 25);
		regla("nautilus_volador", CALAMAR, (w, p) -> w.getBiome(p).isIn(BiomeTags.IS_OCEAN) || w.getBiome(p).isIn(BiomeTags.IS_BEACH), 20);
		regla("abejorro", ZOMBIE, (w, p) -> biomas(w, p, BiomeKeys.FLOWER_FOREST, BiomeKeys.MEADOW, BiomeKeys.SUNFLOWER_PLAINS, BiomeKeys.PLAINS,
			BiomeKeys.CHERRY_GROVE), 10);
		regla("erizo", ZOMBIE, (w, p) -> w.getBiome(p).isIn(BiomeTags.IS_FOREST) || biomas(w, p, BiomeKeys.PLAINS, BiomeKeys.SUNFLOWER_PLAINS), 8);
		regla("arana_acuatica", ARANA, Reemplazos::cercaDelAgua, 15);
		regla("arana_madre", ARANA, (w, p) -> biomas(w, p, BiomeKeys.DARK_FOREST) || cueva(w, p), 6);
		regla("arana_tejedora", ARANA, (w, p) -> w.getBiome(p).isIn(BiomeTags.IS_FOREST) || cueva(w, p), 12);
		regla("esqueleto_pirata", ESQUELETO, (w, p) -> w.getBiome(p).isIn(BiomeTags.IS_BEACH) || biomas(w, p, BiomeKeys.STONY_SHORE), 20);
		regla("esqueleto_francotirador", ESQUELETO, (w, p) -> w.getBiome(p).isIn(BiomeTags.IS_FOREST) || w.getBiome(p).isIn(BiomeTags.IS_JUNGLE)
			|| w.getBiome(p).isIn(BiomeTags.IS_MOUNTAIN) || w.getBiome(p).isIn(BiomeTags.IS_TAIGA), 10);
		regla("esqueleto_armado", ESQUELETO, CUALQUIERA, 8);
		regla("esqueleto_bailarin", ESQUELETO, CUALQUIERA, 8);
		regla("zombie_hinchado", ZOMBIE, CUALQUIERA, 8);
		regla("zombie_mochilero", ZOMBIE, CUALQUIERA, 6);
		regla("zombie_lloron", ZOMBIE, CUALQUIERA, 6);
		regla("zombie_congelado", ZOMBIE, Reemplazos::frio, 25);
		regla("creeper_espejo", CREEPER, CUALQUIERA, 6);
		regla("creeper_rojo", CREEPER, CUALQUIERA, 5);
	}

	private static void regla(String id, Set<String> h, BiPredicate<ServerWorldAccess, BlockPos> donde, int defecto) {
		REGLAS.add(new Regla(NS + ":" + id, h, donde, defecto));
	}

	@SafeVarargs
	private static boolean biomas(ServerWorldAccess w, BlockPos p, RegistryKey<Biome>... ks) {
		RegistryEntry<Biome> b = w.getBiome(p);
		for (RegistryKey<Biome> k : ks) {
			if (b.matchesKey(k)) {
				return true;
			}
		}
		return false;
	}

	private static boolean cueva(ServerWorldAccess w, BlockPos p) {
		return p.getY() < 50 && !w.isSkyVisible(p);
	}

	private static boolean frio(ServerWorldAccess w, BlockPos p) {
		return w.getBiome(p).value().getPrecipitation(p) == Biome.Precipitation.SNOW;
	}

	private static boolean cercaDelAgua(ServerWorldAccess w, BlockPos p) {
		if (w.getBiome(p).isIn(BiomeTags.IS_RIVER) || biomas(w, p, BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP)) {
			return true;
		}
		BlockPos.Mutable m = new BlockPos.Mutable();
		for (int dx = -4; dx <= 4; dx += 2) {
			for (int dz = -4; dz <= 4; dz += 2) {
				for (int dy = -2; dy <= 1; dy++) {
					FluidState f = w.getFluidState(m.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz));
					if (f.isIn(FluidTags.WATER)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public static void registrar() {
		ServerWorldEvents.LOAD.register((s, w) -> {
			if (w.getRegistryKey() == World.OVERWORLD) {
				servidor = s;
				probs = Map.copyOf(get(s).prob);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			probs = Map.of();
			servidor = null;
		});
	}

	/** Los mobs nuevos con su % para el panel (todos, también los de creepers y criaturas: esos salen sobre cualquier hostil). */
	public static Map<String, Integer> efectivas() {
		Map<String, Integer> m = new LinkedHashMap<>();
		for (MobsNuevos.Grupo g : MobsNuevos.grupos()) {
			for (String id : g.ids()) {
				m.put(id, prob(id));
			}
		}
		return m;
	}

	private static Regla reglaDe(String id) {
		for (Regla r : REGLAS) {
			if (r.id().equals(id)) {
				return r;
			}
		}
		return null;
	}

	public static int prob(String id) {
		Integer p = probs.get(id);
		if (p != null) {
			return p;
		}
		Regla r = reglaDe(id);
		return r != null ? r.defecto() : 0;
	}

	public static void poner(MinecraftServer server, String id, int pct) {
		Reemplazos d = get(server);
		if (id == null) {
			d.prob.clear();
		} else if (pct < 0) {
			d.prob.remove(id);
		} else {
			d.prob.put(id, Math.max(0, Math.min(100, pct)));
		}
		d.markDirty();
		probs = Map.copyOf(d.prob);
	}

	/** MobEntity.initialize: el mob normal que nació solo puede cambiarse por uno nuevo. true = se cambió (y el normal se borra). */
	public static boolean alAparecer(MobEntity m, ServerWorldAccess w, SpawnReason motivo) {
		if (motivo != SpawnReason.NATURAL && motivo != SpawnReason.CHUNK_GENERATION || m.isRemoved()) {
			return false;
		}
		String host = Registries.ENTITY_TYPE.getId(m.getType()).toString();
		if (!HOSTILES.contains(host) && !CALAMAR.contains(host)) {
			return false;
		}
		BlockPos pos = m.getBlockPos();
		List<String> candidatos = new ArrayList<>();
		for (Regla r : REGLAS) {
			if (r.huespedes().contains(host) && MobsNuevos.encendido(r.id()) && r.donde().test(w, pos)) {
				candidatos.add(r.id());
			}
		}
		// los mobs de creepers y criaturas: sobre cualquier hostil, si se les puso %
		if (HOSTILES.contains(host)) {
			for (MobsNuevos.Grupo g : MobsNuevos.grupos()) {
				for (String id : g.ids()) {
					if (reglaDe(id) == null && MobsNuevos.encendido(id) && probs.getOrDefault(id, 0) > 0) {
						candidatos.add(id);
					}
				}
			}
		}
		if (candidatos.isEmpty()) {
			return false;
		}
		Collections.shuffle(candidatos);
		for (String id : candidatos) {
			if (m.getRandom().nextInt(100) >= prob(id)) {
				continue;
			}
			Identifier i = Identifier.tryParse(id);
			if (i == null || !Registries.ENTITY_TYPE.containsId(i)) {
				continue;
			}
			EntityType<?> t = Registries.ENTITY_TYPE.get(i);
			Entity e = t.create(w.toServerWorld());
			if (!(e instanceof MobEntity nuevo)) {
				if (e != null) {
					e.discard();
				}
				continue;
			}
			nuevo.refreshPositionAndAngles(m.getX(), m.getY(), m.getZ(), m.getYaw(), m.getPitch());
			nuevo.initialize(w, w.getLocalDifficulty(pos), motivo, null);
			if (!nuevo.isRemoved() && w.spawnEntity(nuevo)) {
				return true;
			}
		}
		return false;
	}

	private static Reemplazos get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_probabilidades");
	}

	private static Reemplazos leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		Reemplazos r = new Reemplazos();
		NbtCompound c = nbt.getCompound("Prob");
		for (String k : c.getKeys()) {
			r.prob.put(k, c.getInt(k));
		}
		return r;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtCompound c = new NbtCompound();
		prob.forEach(c::putInt);
		nbt.put("Prob", c);
		return nbt;
	}
}
