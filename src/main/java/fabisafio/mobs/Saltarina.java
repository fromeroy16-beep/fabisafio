package fabisafio.mobs;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/**
 * Araña Saltarina (mod de criaturas):
 *  - su salto sigue la velocidad del panel (más rápida salta más lejos y más fuerte);
 *  - un golpe por segundo como una araña: al caerte encima ya no te muerde justo después.
 */
public final class Saltarina {
	private static final Identifier ID = Identifier.of("fabisafio_criaturas", "saltarina");
	private static final int FASE_SALTO = 2;
	private static final int ENTRE_GOLPES = 20;
	private static final Map<MobEntity, Integer> fases = new WeakHashMap<>();
	private static final Map<UUID, Long> ultimoGolpe = new HashMap<>();
	private static Method getFase;
	private static boolean sinFase;
	private static long tick;

	private Saltarina() {
	}

	public static void registrar() {
		ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
			if (e instanceof MobEntity m && es(m)) {
				fases.put(m, -1);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> {
			if (e instanceof MobEntity m && es(m)) {
				fases.remove(m);
				ultimoGolpe.remove(m.getUuid());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			tick++;
			saltos();
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victima, fuente, dano) -> golpe(victima, fuente));
	}

	private static boolean es(Entity e) {
		return Registries.ENTITY_TYPE.getId(e.getType()).equals(ID);
	}

	/** Al empezar el salto, la velocidad del salto se multiplica por la velocidad del panel (respecto a la normal). */
	private static void saltos() {
		if (fases.isEmpty() || sinFase) {
			return;
		}
		for (MobEntity m : new ArrayList<>(fases.keySet())) {
			if (m.isRemoved() || !m.isAlive()) {
				continue;
			}
			int fase = fase(m);
			if (fase < 0) {
				return;
			}
			Integer antes = fases.put(m, fase);
			if (fase == FASE_SALTO && antes != null && antes != FASE_SALTO) {
				double k = factor(m);
				if (Math.abs(k - 1.0) > 0.01) {
					Vec3d v = m.getVelocity();
					m.setVelocity(v.x * k, v.y, v.z * k);
					m.velocityModified = true;
				}
			}
		}
	}

	private static int fase(MobEntity m) {
		try {
			if (getFase == null) {
				getFase = m.getClass().getMethod("getFase");
			}
			return (Integer) getFase.invoke(m);
		} catch (ReflectiveOperationException | RuntimeException ex) {
			sinFase = true;
			fabisafio.Fabisafio.LOG.warn("[saltarina] no se pudo leer su salto", ex);
			return -1;
		}
	}

	@SuppressWarnings("unchecked")
	private static double factor(MobEntity m) {
		try {
			DefaultAttributeContainer d = DefaultAttributeRegistry.get((EntityType<? extends LivingEntity>) m.getType());
			double normal = d.getBaseValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
			if (normal <= 0.0) {
				return 1.0;
			}
			return Math.max(0.3, Math.min(3.0, m.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) / normal));
		} catch (RuntimeException ex) {
			return 1.0;
		}
	}

	/** Un golpe por segundo a jugadores, como cualquier araña. */
	private static boolean golpe(LivingEntity victima, DamageSource fuente) {
		if (!(victima instanceof PlayerEntity) || !(fuente.getAttacker() instanceof MobEntity m) || fuente.getSource() != m || !es(m)) {
			return true;
		}
		Long antes = ultimoGolpe.get(m.getUuid());
		if (antes != null && tick - antes < ENTRE_GOLPES) {
			return false;
		}
		ultimoGolpe.put(m.getUuid(), tick);
		return true;
	}
}
