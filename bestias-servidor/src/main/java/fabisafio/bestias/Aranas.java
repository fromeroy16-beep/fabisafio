package fabisafio.bestias;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

/** Las arañas: acuática (camina sobre el agua), madre (al morir suelta 3 arañitas), cría y tejedora (viuda negra que deja telarañas). */
public final class Aranas {
	private Aranas() {
	}

	public static DefaultAttributeContainer.Builder atributos(double vida, double vel) {
		return SpiderEntity.createSpiderAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, vida).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, vel);
	}

	public static class Acuatica extends SpiderEntity {
		public Acuatica(EntityType<? extends SpiderEntity> t, World w) {
			super(t, w);
		}

		@Override
		public boolean canWalkOnFluid(FluidState f) {
			return f.isIn(FluidTags.WATER) || super.canWalkOnFluid(f);
		}

		@Override
		public boolean canBreatheInWater() {
			return true;
		}

		@Override
		public boolean isPushedByFluids() {
			return false;
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.STRING, 0, 2);
			if (jugador) {
				Util.talVez(this, Items.SPIDER_EYE, 0.3F);
			}
		}
	}

	public static class Madre extends SpiderEntity {
		public Madre(EntityType<? extends SpiderEntity> t, World w) {
			super(t, w);
		}

		@Override
		public void onDeath(DamageSource s) {
			super.onDeath(s);
			if (getWorld() instanceof ServerWorld sw && !isRemoved()) {
				for (int i = 0; i < 3; i++) {
					Cria c = Bestias.ARANA_CRIA.create(sw);
					if (c == null) {
						continue;
					}
					double a = i * Math.PI * 2 / 3;
					c.refreshPositionAndAngles(getX() + Math.cos(a) * 0.6, getY() + 0.2, getZ() + Math.sin(a) * 0.6, getRandom().nextFloat() * 360, 0);
					c.initialize(sw, sw.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null);
					c.setVelocity(Math.cos(a) * 0.25, 0.3, Math.sin(a) * 0.25);
					sw.spawnEntity(c);
				}
			}
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.STRING, 1, 3);
			Util.soltar(this, Items.SPIDER_EYE, 1, 1);
		}
	}

	public static class Cria extends SpiderEntity {
		public Cria(EntityType<? extends SpiderEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.STRING, 0, 1);
		}
	}

	public static class Tejedora extends SpiderEntity {
		private BlockPos antes;
		private int espera;
		private static final DustParticleEffect HILO = new DustParticleEffect(new Vector3f(0.95F, 0.95F, 0.95F), 0.7F);

		public Tejedora(EntityType<? extends SpiderEntity> t, World w) {
			super(t, w);
		}

		@Override
		public void tick() {
			super.tick();
			if (!(getWorld() instanceof ServerWorld sw)) {
				return;
			}
			// una telaraña cada pocos pasos, que dura 15 s
			if (age % 30 == 0 && isOnGround() && getVelocity().horizontalLengthSquared() > 1.0E-4) {
				if (antes != null && !antes.equals(getBlockPos()) && antes.getSquaredDistance(getBlockPos()) < 9) {
					Huellas.poner(sw, antes, Blocks.COBWEB, 300);
				}
				antes = getBlockPos();
			}
			if (espera > 0) {
				espera--;
			}
			LivingEntity t = getTarget();
			if (espera == 0 && t != null && t.isAlive() && squaredDistanceTo(t) < 100.0 && squaredDistanceTo(t) > 6.0 && canSee(t)) {
				espera = 80;
				t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1));
				Vec3d a = getPos().add(0, 0.5, 0), b = t.getPos().add(0, t.getHeight() * 0.5, 0);
				for (int i = 0; i <= 12; i++) {
					Vec3d q = a.lerp(b, i / 12.0);
					sw.spawnParticles(HILO, q.x, q.y, q.z, 1, 0, 0, 0, 0);
				}
				getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_SPIDER_AMBIENT, SoundCategory.HOSTILE, 1.0F, 1.5F);
			}
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.STRING, 2, 4);
			if (jugador) {
				Util.talVez(this, Items.SPIDER_EYE, 0.3F);
			}
		}
	}
}
