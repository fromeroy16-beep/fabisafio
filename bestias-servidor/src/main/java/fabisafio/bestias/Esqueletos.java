package fabisafio.bestias;

import java.util.EnumSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

/** Los esqueletos: pirata (bala de cañón), francotirador (de lejos y con aviso rojo), armado (se rearma una vez) y bailarín (esquiva). */
public final class Esqueletos {
	private Esqueletos() {
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return AbstractSkeletonEntity.createAbstractSkeletonAttributes();
	}

	public static DefaultAttributeContainer.Builder atributosFranco() {
		return AbstractSkeletonEntity.createAbstractSkeletonAttributes().add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
	}

	/** Base: el esqueleto de Minecraft (sin pasar a stray en la nieve polvo) con un número de estado para el dibujo. */
	public abstract static class Base extends SkeletonEntity {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Base.class, TrackedDataHandlerRegistry.INTEGER);

		protected Base(EntityType<? extends SkeletonEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initDataTracker(DataTracker.Builder b) {
			super.initDataTracker(b);
			b.add(ESTADO, 0);
		}

		public int estado() {
			return this.dataTracker.get(ESTADO);
		}

		protected void estado(int e) {
			this.dataTracker.set(ESTADO, e);
		}

		/** No se vuelven stray en la nieve polvo. */
		@Override
		protected void convertToStray() {
		}

		@Override
		protected SoundEvent getAmbientSound() {
			return SoundEvents.ENTITY_SKELETON_AMBIENT;
		}

		@Override
		protected SoundEvent getHurtSound(DamageSource s) {
			return SoundEvents.ENTITY_SKELETON_HURT;
		}

		@Override
		protected SoundEvent getDeathSound() {
			return SoundEvents.ENTITY_SKELETON_DEATH;
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.BONE, 0, 2);
			Util.soltar(this, Items.ARROW, 0, 2);
		}
	}

	/** Pirata: en vez de flechas, una bala de cañón chica cada 3 s (4 de daño y un empujón fuerte). */
	public static class Pirata extends Base {
		private int ultimo = -1000;

		public Pirata(EntityType<? extends SkeletonEntity> t, World w) {
			super(t, w);
		}

		@Override
		public void shootAt(LivingEntity t, float tiro) {
			if (age - ultimo < 60) {
				return;
			}
			ultimo = age;
			BalaCanon b = new BalaCanon(getWorld(), this);
			double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getBodyY(0.4) - b.getY();
			b.setVelocity(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 1.4F, 3.0F);
			getWorld().spawnEntity(b);
			getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 0.6F, 1.7F);
			if (getWorld() instanceof ServerWorld sw) {
				Vec3d v = getRotationVec(1.0F);
				sw.spawnParticles(ParticleTypes.LARGE_SMOKE, getX() + v.x, getEyeY() - 0.2, getZ() + v.z, 6, 0.1, 0.1, 0.1, 0.02);
			}
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.BONE, 0, 2);
			Util.talVez(this, Items.GUNPOWDER, 0.2F);
			Util.talVez(this, Items.GOLD_NUGGET, 0.15F);
		}
	}

	/** Francotirador: desde 32 bloques; antes de cada tiro marca 1 s con un punto rojo; flechas 1,5 veces más fuertes cada 4 s. */
	public static class Francotirador extends Base {
		private static final DustParticleEffect ROJO = new DustParticleEffect(new Vector3f(1.0F, 0.1F, 0.1F), 0.8F);
		private static final DustParticleEffect PUNTO = new DustParticleEffect(new Vector3f(1.0F, 0.0F, 0.0F), 1.6F);
		private int apunta, espera;

		public Francotirador(EntityType<? extends SkeletonEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void initGoals() {
			super.initGoals();
			this.goalSelector.add(2, new Goal() {
				{
					setControls(EnumSet.of(Control.MOVE, Control.LOOK));
				}

				@Override
				public boolean canStart() {
					LivingEntity t = getTarget();
					return t != null && t.isAlive() && squaredDistanceTo(t) <= 32.0 * 32.0 && canSee(t) && isHolding(Items.BOW);
				}

				@Override
				public void stop() {
					apunta = 0;
					estado(0);
				}

				@Override
				public boolean shouldRunEveryTick() {
					return true;
				}

				@Override
				public void tick() {
					LivingEntity t = getTarget();
					if (t == null) {
						return;
					}
					getNavigation().stop();
					getLookControl().lookAt(t, 30.0F, 30.0F);
					if (espera > 0) {
						espera--;
						return;
					}
					if (apunta == 0) {
						estado(1);
					}
					apunta++;
					if (apunta % 2 == 0 && getWorld() instanceof ServerWorld sw) {
						Vec3d a = getEyePos(), b = t.getEyePos().add(0, -0.2, 0);
						for (int i = 1; i <= 16; i++) {
							Vec3d q = a.lerp(b, i / 16.0);
							sw.spawnParticles(ROJO, q.x, q.y, q.z, 1, 0, 0, 0, 0);
						}
						sw.spawnParticles(PUNTO, b.x, b.y, b.z, 2, 0.05, 0.05, 0.05, 0);
					}
					if (apunta >= 20) {
						disparar(t);
						apunta = 0;
						espera = 60;
						estado(0);
					}
				}
			});
		}

		private void disparar(LivingEntity t) {
			ItemStack arco = getStackInHand(ProjectileUtil.getHandPossiblyHolding(this, Items.BOW));
			ItemStack flecha = getProjectileType(arco);
			PersistentProjectileEntity p = createArrowProjectile(flecha, 1.0F, arco);
			double dx = t.getX() - getX(), dy = t.getBodyY(0.333) - p.getY(), dz = t.getZ() - getZ();
			p.setVelocity(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.04, dz, 3.2F, 0.0F);
			p.setDamage(p.getDamage() * 1.5);
			getWorld().spawnEntity(p);
			playSound(SoundEvents.ENTITY_SKELETON_SHOOT, 1.0F, 0.7F);
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			super.dropLoot(s, jugador);
			Util.talVez(this, Items.OAK_LEAVES, 0.3F);
		}
	}

	/** Armado: al morir queda como montón de huesos 3 s y se arma de nuevo con 10 de vida (una vez). Golpear el montón lo mata. */
	public static class Armado extends Base {
		private int monton;

		public Armado(EntityType<? extends SkeletonEntity> t, World w) {
			super(t, w);
		}

		@Override
		public boolean damage(DamageSource s, float d) {
			if (getWorld().isClient) {
				return super.damage(s, d);
			}
			if (estado() == 1) {
				if (s.getAttacker() instanceof PlayerEntity || s.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
					estado(3);
					setAiDisabled(false);
					return super.damage(s, Float.MAX_VALUE);
				}
				return false;
			}
			if (estado() == 0 && d >= getHealth() && !s.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				desarmar();
				return true;
			}
			return super.damage(s, d);
		}

		private void desarmar() {
			setHealth(1.0F);
			estado(1);
			monton = 60;
			setAiDisabled(true);
			setVelocity(Vec3d.ZERO);
			setTarget(null);
			playSound(SoundEvents.ENTITY_SKELETON_DEATH, 1.0F, 1.0F);
			if (getWorld() instanceof ServerWorld sw) {
				sw.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.BONE)), getX(), getY() + 0.8, getZ(), 18, 0.4, 0.5, 0.4, 0.1);
			}
		}

		@Override
		public void tick() {
			super.tick();
			if (getWorld().isClient || estado() != 1) {
				return;
			}
			monton--;
			if (monton < 18 && getWorld() instanceof ServerWorld sw && monton % 3 == 0) {
				sw.spawnParticles(ParticleTypes.SOUL, getX(), getY() + 0.3, getZ(), 3, 0.5, 0.2, 0.5, 0.02);
			}
			if (monton <= 0) {
				estado(2);
				setAiDisabled(false);
				setHealth(10.0F);
				playSound(SoundEvents.BLOCK_BONE_BLOCK_PLACE, 1.2F, 0.7F);
			}
		}

		@Override
		public void writeCustomDataToNbt(NbtCompound n) {
			super.writeCustomDataToNbt(n);
			n.putInt("Armado", estado() == 1 ? 2 : estado());
		}

		@Override
		public void readCustomDataFromNbt(NbtCompound n) {
			super.readCustomDataFromNbt(n);
			estado(Math.min(2, n.getInt("Armado")));
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.BONE, 0, 4);
			Util.soltar(this, Items.ARROW, 0, 2);
		}
	}

	/** Bailarín: esquiva la mitad de las flechas y tridentes saltando 2 bloques hacia un lado. */
	public static class Bailarin extends Base {
		public Bailarin(EntityType<? extends SkeletonEntity> t, World w) {
			super(t, w);
		}

		@Override
		public boolean damage(DamageSource s, float d) {
			if (!getWorld().isClient && s.isIn(DamageTypeTags.IS_PROJECTILE) && getRandom().nextBoolean()) {
				Entity p = s.getSource();
				Vec3d v = p != null ? p.getVelocity() : getRotationVec(1.0F);
				Vec3d lado = new Vec3d(-v.z, 0, v.x);
				lado = lado.lengthSquared() < 1.0E-6 ? new Vec3d(1, 0, 0) : lado.normalize();
				if (getRandom().nextBoolean()) {
					lado = lado.multiply(-1);
				}
				setVelocity(lado.multiply(0.85).add(0, 0.35, 0));
				velocityModified = true;
				playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8F, 1.6F);
				if (getWorld() instanceof ServerWorld sw) {
					sw.spawnParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 6, 0.3, 0.1, 0.3, 0.02);
				}
				return false;
			}
			return super.damage(s, d);
		}
	}
}
