package fabisafio.bestias.cliente;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** Las bestias del lado del jugador: solo el cuerpo y el número de estado (mismos datos que el servidor), sin lógica. */
public final class Vistas {
	private Vistas() {
	}

	public interface ConEstado {
		int estado();
	}

	public static class Hostil extends HostileEntity implements ConEstado {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Hostil.class, TrackedDataHandlerRegistry.INTEGER);

		public Hostil(EntityType<? extends HostileEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initDataTracker(DataTracker.Builder b) {
			super.initDataTracker(b);
			b.add(ESTADO, 0);
		}

		@Override
		public int estado() {
			return this.dataTracker.get(ESTADO);
		}
	}

	public static class Acuatico extends WaterCreatureEntity implements ConEstado {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Acuatico.class, TrackedDataHandlerRegistry.INTEGER);

		public Acuatico(EntityType<? extends WaterCreatureEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initDataTracker(DataTracker.Builder b) {
			super.initDataTracker(b);
			b.add(ESTADO, 0);
		}

		@Override
		public int estado() {
			return this.dataTracker.get(ESTADO);
		}
	}

	public static class Erizo extends PathAwareEntity implements ConEstado {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Erizo.class, TrackedDataHandlerRegistry.INTEGER);

		public Erizo(EntityType<? extends PathAwareEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initDataTracker(DataTracker.Builder b) {
			super.initDataTracker(b);
			b.add(ESTADO, 0);
		}

		@Override
		public int estado() {
			return this.dataTracker.get(ESTADO);
		}
	}

	public static class Esqueleto extends AbstractSkeletonEntity implements ConEstado {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Esqueleto.class, TrackedDataHandlerRegistry.INTEGER);

		public Esqueleto(EntityType<? extends AbstractSkeletonEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initDataTracker(DataTracker.Builder b) {
			super.initDataTracker(b);
			b.add(ESTADO, 0);
		}

		@Override
		public int estado() {
			return this.dataTracker.get(ESTADO);
		}

		@Override
		protected SoundEvent getStepSound() {
			return SoundEvents.ENTITY_SKELETON_STEP;
		}
	}

	public static class Zombie extends ZombieEntity implements ConEstado {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Zombie.class, TrackedDataHandlerRegistry.INTEGER);

		public Zombie(EntityType<? extends ZombieEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initDataTracker(DataTracker.Builder b) {
			super.initDataTracker(b);
			b.add(ESTADO, 0);
		}

		@Override
		public int estado() {
			return this.dataTracker.get(ESTADO);
		}
	}

	public static class Bala extends ThrownItemEntity {
		public Bala(EntityType<? extends Bala> t, World w) {
			super(t, w);
		}

		@Override
		protected Item getDefaultItem() {
			return BestiasVista.BALA_ITEM;
		}
	}
}
