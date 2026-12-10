package fabisafio.coliseo;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/**
 * El cuerpo del Peñis gigante: un humanoide con su skin. Esta clase va igual en el servidor y en la vista (el cliente la necesita para
 * conocer el tipo y leer su estado); la lógica la lleva {@code PenisFinal} y el dibujo {@code PenisRenderer}.
 */
public class PenisEntity extends MobEntity {
	public static final Identifier ID = Identifier.of("fabisafio", "penis");
	public static EntityType<PenisEntity> TIPO;
	/** Su vida de verdad (3200). Minecraft limita la vida máxima de un mob a 1024, así que se le da 1024 y cada golpe se reduce en proporción. */
	public static final float VIDA = 3200.0F;
	public static final float VIDA_REAL = 1024.0F;
	public static final double ESCALA = 9.3;

	/** Bits de ESTADO. */
	public static final int GIRANDO = 1;
	public static final int RIENDO = 2;
	public static final int FASE2 = 4;
	public static final int AVISANDO = 8;

	private static final TrackedData<Integer> ESTADO = DataTracker.registerData(PenisEntity.class, TrackedDataHandlerRegistry.INTEGER);
	/** Ticks desde que empezó la risa; -1 si no se ríe. */
	private static final TrackedData<Integer> RISA = DataTracker.registerData(PenisEntity.class, TrackedDataHandlerRegistry.INTEGER);
	/** Ticks que faltan para el aplauso mientras avisa. */
	private static final TrackedData<Integer> APLAUSO = DataTracker.registerData(PenisEntity.class, TrackedDataHandlerRegistry.INTEGER);

	public PenisEntity(EntityType<? extends PenisEntity> tipo, World nivel) {
		super(tipo, nivel);
	}

	public static void registrar() {
		TIPO = Registry.register(Registries.ENTITY_TYPE, ID, EntityType.Builder.<PenisEntity>create(PenisEntity::new, SpawnGroup.MISC)
			.dimensions(0.6F, 1.8F).maxTrackingRange(24).makeFireImmune().build(ID.toString()));
		FabricDefaultAttributeRegistry.register(TIPO, MobEntity.createMobAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 1024.0)
			.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
			.add(EntityAttributes.GENERIC_SCALE, ESCALA));
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(ESTADO, 0);
		builder.add(RISA, -1);
		builder.add(APLAUSO, 0);
	}

	@Override
	protected float modifyAppliedDamage(DamageSource fuente, float cantidad) {
		return super.modifyAppliedDamage(fuente, cantidad) * (VIDA_REAL / VIDA);
	}

	public int estado() {
		return this.dataTracker.get(ESTADO);
	}

	public boolean tiene(int bit) {
		return (estado() & bit) != 0;
	}

	public void fijarEstado(int v) {
		if (v != estado()) {
			this.dataTracker.set(ESTADO, v);
		}
	}

	public int risaT() {
		return this.dataTracker.get(RISA);
	}

	public void fijarRisa(int t) {
		if (t != risaT()) {
			this.dataTracker.set(RISA, t);
		}
	}

	public int aplausoT() {
		return this.dataTracker.get(APLAUSO);
	}

	public void fijarAplauso(int t) {
		if (t != aplausoT()) {
			this.dataTracker.set(APLAUSO, t);
		}
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean isFireImmune() {
		return true;
	}

	@Override
	public boolean canBreatheInWater() {
		return true;
	}

	@Override
	public boolean handleFallDamage(float distancia, float multiplicador, DamageSource fuente) {
		return false;
	}
}
