package fabisafio.momento;

import fabisafio.Fabisafio;
import fabisafio.mobs.MobsNuevos;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.Difficulty;

/**
 * Los creepers que caen en el Momento Peñis, en tu posición: 1 de vida, 1,5 s de mecha y tan rápidos como tú.
 * Los que explotan al contacto (Pastel y Dron) siguen igual.
 */
final class LluviaCreepers {
	static final String TAG = "fabisafio_momento_creeper";
	private static final Identifier VELOCIDAD = Identifier.of("fabisafio", "momento_creeper_velocidad");
	/** 1,5 s, igual que el Creeper de Minecraft. */
	private static final int MECHA = 30;
	/** El primero cae 10 s después del mensaje (10–11 s); después, uno cada 4–10 s por jugador. */
	private static final int PRIMERO_MIN = 10 * 20, PRIMERO_MAX = 11 * 20, CADA_MIN = 4 * 20, CADA_MAX = 10 * 20;

	/** Los creepers de Fabisafío y su mecha original en ticks (0 = explota al contacto). */
	private record Tipo(String mod, String id, int mecha) {
		Tipo(String id, int mecha) {
			this(MOD, id, mecha);
		}
	}

	private static final List<Tipo> FABISAFIO = List.of(new Tipo("nuclear_creeper", 60), new Tipo("root_creeper", 24),
		new Tipo("pastel_creeper", 0), new Tipo("matrioska_creeper", 30), new Tipo("resorte_creeper", 30), new Tipo("dron_creeper", 0),
		new Tipo("telarana_creeper", 30), new Tipo("racimo_creeper", 30), new Tipo("metal_creeper", 30),
		new Tipo("fabisafio_bestias", "creeper_espejo", 30), new Tipo("fabisafio_bestias", "creeper_rojo", 30));
	private static final String MOD = "fabisafio_creepers";

	private static final Map<UUID, Long> proximoElectrico = new HashMap<>();
	private static final Map<UUID, Long> proximoFabisafio = new HashMap<>();
	private static final Map<UUID, Long> proximoNormal = new HashMap<>();
	/** Creepers con otra mecha (Nuclear y Raíz) que se ajustan a 1,5 s: la entidad, su mecha y los ticks encendido. */
	private static final List<Object[]> conMecha = new ArrayList<>();
	private static final Map<Class<?>, Field> campos = new HashMap<>();

	private LluviaCreepers() {
	}

	static void limpiar() {
		proximoElectrico.clear();
		proximoFabisafio.clear();
		proximoNormal.clear();
		conMecha.clear();
	}

	/** Cada tick, por jugador vivo. */
	static void jugador(ServerPlayerEntity p, long tick, boolean electrico, boolean fabisafio, boolean normal) {
		ServerWorld w = p.getServerWorld();
		if (w.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		if (electrico && toca(proximoElectrico, p, tick)) {
			electrico(p);
		}
		if (fabisafio && toca(proximoFabisafio, p, tick)) {
			fabisafio(p);
		}
		if (normal && toca(proximoNormal, p, tick)) {
			normal(p);
		}
	}

	/** Se dejó de lanzar uno de los tipos: el siguiente empieza de cero. */
	static void parar(boolean electrico, boolean fabisafio, boolean normal) {
		if (!normal) {
			proximoNormal.clear();
		}
		if (!electrico) {
			proximoElectrico.clear();
		}
		if (!fabisafio) {
			proximoFabisafio.clear();
		}
	}

	private static boolean toca(Map<UUID, Long> proximo, ServerPlayerEntity p, long tick) {
		Long en = proximo.get(p.getUuid());
		if (en == null) {
			proximo.put(p.getUuid(), tick + entre(p, PRIMERO_MIN, PRIMERO_MAX));
			return false;
		}
		if (tick < en) {
			return false;
		}
		// en una zona exprimida (cambio "granjas-saturadas") caen más seguido
		proximo.put(p.getUuid(), tick + Math.max(20L, (long) (entre(p, CADA_MIN, CADA_MAX) * fabisafio.granjas.Granjas.factorCaza(p))));
		return true;
	}

	private static int entre(ServerPlayerEntity p, int min, int max) {
		return min + p.getRandom().nextInt(max - min + 1);
	}

	private static void electrico(ServerPlayerEntity p) {
		CreeperEntity c = EntityType.CREEPER.create(p.getServerWorld());
		if (c == null) {
			return;
		}
		NbtCompound t = new NbtCompound();
		c.writeCustomDataToNbt(t);
		t.putBoolean("powered", true);
		t.putShort("Fuse", (short) MECHA);
		c.readCustomDataFromNbt(t);
		poner(p, c, true);
	}

	/** Creeper normal (no eléctrico), con las mismas reglas: 1 de vida, 1,5 s de mecha y tan rápido como tú. */
	private static void normal(ServerPlayerEntity p) {
		CreeperEntity c = EntityType.CREEPER.create(p.getServerWorld());
		if (c == null) {
			return;
		}
		NbtCompound t = new NbtCompound();
		c.writeCustomDataToNbt(t);
		t.putShort("Fuse", (short) MECHA);
		c.readCustomDataFromNbt(t);
		poner(p, c, true);
	}

	private static void fabisafio(ServerPlayerEntity p) {
		List<EntityType<?>> tipos = new ArrayList<>();
		List<Tipo> datos = new ArrayList<>();
		for (Tipo t : FABISAFIO) {
			Registries.ENTITY_TYPE.getOrEmpty(Identifier.of(t.mod(), t.id())).ifPresent(e -> {
				tipos.add(e);
				datos.add(t);
			});
		}
		if (tipos.isEmpty()) {
			// sin el mod de creepers caen Creepers Eléctricos
			electrico(p);
			return;
		}
		int i = p.getRandom().nextInt(tipos.size());
		Entity e = tipos.get(i).create(p.getServerWorld());
		if (!(e instanceof MobEntity m)) {
			if (e != null) {
				e.discard();
			}
			return;
		}
		Tipo t = datos.get(i);
		poner(p, m, !t.id().equals("dron_creeper"));
		if (t.mecha() > 0 && t.mecha() != MECHA && campo(m) != null) {
			conMecha.add(new Object[] {m, t.mecha(), new int[1]});
		}
	}

	private static void poner(ServerPlayerEntity p, MobEntity m, boolean igualarVelocidad) {
		ServerWorld w = p.getServerWorld();
		m.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), 0.0F);
		m.initialize(w, w.getLocalDifficulty(p.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
		m.addCommandTag(TAG);
		m.addCommandTag(MobsNuevos.TAG_MANUAL);
		if (!w.spawnEntity(m)) {
			return;
		}
		// después de aparecer: el panel ya le puso su vida y su velocidad
		m.setHealth(1.0F);
		if (igualarVelocidad) {
			igualar(m, p);
		}
		m.setTarget(p);
	}

	/** Tan rápido como el jugador corriendo (un mob en el suelo avanza según su velocidad al cuadrado). */
	private static void igualar(MobEntity m, ServerPlayerEntity p) {
		EntityAttributeInstance vel = m.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (vel == null) {
			return;
		}
		double jugador = p.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (!p.isSprinting()) {
			jugador *= 1.3;
		}
		double objetivo = Math.sqrt(jugador * 0.98);
		vel.removeModifier(VELOCIDAD);
		vel.addPersistentModifier(new EntityAttributeModifier(VELOCIDAD, objetivo - vel.getValue(), EntityAttributeModifier.Operation.ADD_VALUE));
	}

	/** Nuclear (3 s) y Raíz (1,2 s): su mecha se adelanta o se frena para que exploten a los 1,5 s. */
	static void tick() {
		Iterator<Object[]> it = conMecha.iterator();
		while (it.hasNext()) {
			Object[] x = it.next();
			MobEntity m = (MobEntity) x[0];
			if (m.isRemoved() || !m.isAlive()) {
				it.remove();
				continue;
			}
			int mecha = (Integer) x[1];
			int[] encendido = (int[]) x[2];
			Field f = campo(m);
			if (f == null) {
				it.remove();
				continue;
			}
			try {
				int fuse = f.getInt(m);
				if (fuse <= 0) {
					encendido[0] = 0;
					continue;
				}
				encendido[0]++;
				f.setInt(m, Math.max(1, Math.min(mecha, Math.round(encendido[0] * mecha / (float) MECHA))));
			} catch (IllegalAccessException | RuntimeException ex) {
				it.remove();
			}
		}
	}

	private static Field campo(Entity e) {
		Class<?> k = e.getClass();
		if (campos.containsKey(k)) {
			return campos.get(k);
		}
		Field f = null;
		try {
			f = k.getDeclaredField("fuse");
			if (f.getType() != int.class) {
				f = null;
			} else {
				f.setAccessible(true);
			}
		} catch (ReflectiveOperationException | RuntimeException ex) {
			Fabisafio.LOG.warn("[momento] no se pudo ajustar la mecha de {}", k.getSimpleName());
		}
		campos.put(k, f);
		return f;
	}
}
