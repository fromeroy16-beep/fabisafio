package fabisafio.aldeano;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.world.World;

/**
 * Solo la parte visible: cuándo se activó y cuándo empezó a volver a ser bloque (los manda el servidor).
 * Los datos van en el mismo orden que en el servidor.
 */
public class AldeanoEntity extends PathAwareEntity {
	private static final TrackedData<String> ACTIVADO = DataTracker.registerData(AldeanoEntity.class, TrackedDataHandlerRegistry.STRING);
	private static final TrackedData<String> APAGANDO = DataTracker.registerData(AldeanoEntity.class, TrackedDataHandlerRegistry.STRING);

	public AldeanoEntity(EntityType<? extends PathAwareEntity> tipo, World nivel) {
		super(tipo, nivel);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return MobEntity.createMobAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder datos) {
		super.initDataTracker(datos);
		datos.add(ACTIVADO, "-1000");
		datos.add(APAGANDO, "-1");
	}

	public long activadoEn() {
		try {
			return Long.parseLong(dataTracker.get(ACTIVADO));
		} catch (NumberFormatException e) {
			return -1000L;
		}
	}

	public long apagandoEn() {
		try {
			return Long.parseLong(dataTracker.get(APAGANDO));
		} catch (NumberFormatException e) {
			return -1L;
		}
	}

	public boolean estaApagando() {
		return apagandoEn() >= 0L;
	}

	@Override
	public boolean isPushable() {
		return !estaApagando() && super.isPushable();
	}
}
