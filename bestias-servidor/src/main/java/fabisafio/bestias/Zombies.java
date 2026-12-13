package fabisafio.bestias;

import java.util.EnumSet;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.NoPenaltyTargeting;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.Potions;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Los zombies: hinchado (revienta y suelta 2 minizombies), mochilero (suelta su mochila), llorón y congelado. */
public final class Zombies {
	private Zombies() {
	}

	public static DefaultAttributeContainer.Builder atributos(double vida, double vel) {
		return ZombieEntity.createZombieAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, vida).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, vel);
	}

	/** Base: el zombie de Minecraft (sin bebés ni ahogarse en drowned) con un número de estado para el dibujo. */
	public abstract static class Base extends ZombieEntity {
		public static final TrackedData<Integer> ESTADO = DataTracker.registerData(Base.class, TrackedDataHandlerRegistry.INTEGER);

		protected Base(EntityType<? extends ZombieEntity> t, World w) {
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

		@Override
		public void setBaby(boolean b) {
			super.setBaby(false);
		}

		@Override
		protected boolean canConvertInWater() {
			return false;
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.ROTTEN_FLESH, 0, 2);
		}
	}

	/** Hinchado: al morir se hincha 1,5 s y revienta: Náusea 6 s a menos de 3 bloques, sin daño ni bloques rotos, y 2 minizombies. */
	public static class Hinchado extends Base {
		private int hincha;

		public Hinchado(EntityType<? extends ZombieEntity> t, World w) {
			super(t, w);
		}

		@Override
		public boolean damage(DamageSource s, float d) {
			if (getWorld().isClient) {
				return super.damage(s, d);
			}
			if (estado() == 1) {
				return false;
			}
			if (estado() == 0 && d >= getHealth() && !s.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				estado(1);
				hincha = 30;
				setHealth(1.0F);
				setAiDisabled(true);
				setVelocity(Vec3d.ZERO);
				playSound(SoundEvents.ENTITY_CREEPER_PRIMED, 1.0F, 0.6F);
				return true;
			}
			return super.damage(s, d);
		}

		@Override
		public void tick() {
			super.tick();
			if (getWorld().isClient || estado() != 1 || --hincha > 0) {
				return;
			}
			reventar();
		}

		private void reventar() {
			if (!(getWorld() instanceof ServerWorld sw)) {
				return;
			}
			estado(2);
			sw.spawnParticles(ParticleTypes.SNEEZE, getX(), getY() + 1.0, getZ(), 60, 1.2, 0.8, 1.2, 0.05);
			sw.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 2, 0.3, 0.3, 0.3, 0);
			playSound(SoundEvents.ENTITY_SLIME_SQUISH, 1.5F, 0.5F);
			playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.6F, 1.4F);
			for (PlayerEntity p : Util.jugadores(this, 3.0)) {
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120, 0));
			}
			for (int i = 0; i < 2; i++) {
				ZombieEntity z = EntityType.ZOMBIE.create(sw);
				if (z == null) {
					continue;
				}
				z.refreshPositionAndAngles(getX(), getY() + 0.3, getZ(), getYaw() + i * 180, 0);
				z.initialize(sw, sw.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null);
				z.setBaby(true);
				z.setVelocity((i == 0 ? 1 : -1) * 0.3, 0.35, 0.1);
				sw.spawnEntity(z);
			}
			setAiDisabled(false);
			damage(getDamageSources().generic(), Float.MAX_VALUE);
		}
	}

	/** Mochilero: al morir suelta su mochila (se abre con clic derecho y trae cosas al azar). */
	public static class Mochilero extends Base {
		public Mochilero(EntityType<? extends ZombieEntity> t, World w) {
			super(t, w);
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			super.dropLoot(s, jugador);
			dropStack(new ItemStack(Bestias.MOCHILA));
		}
	}

	/** Llorón: no ataca, te sigue llorando y da Lentitud I cerca. Si le pegas se enoja; si nadie le pega en 30 s, se va. */
	public static class Lloron extends Base {
		private static final Identifier ENOJO = Identifier.of(Bestias.NS, "lloron_enojo");
		private int sinGolpe, irse;

		public Lloron(EntityType<? extends ZombieEntity> t, World w) {
			super(t, w);
		}

		private boolean enojado() {
			return estado() == 1;
		}

		@Override
		protected void initCustomGoals() {
			this.goalSelector.add(2, new ZombieAttackGoal(this, 1.0, false) {
				@Override
				public boolean canStart() {
					return enojado() && super.canStart();
				}

				@Override
				public boolean shouldContinue() {
					return enojado() && super.shouldContinue();
				}
			});
			this.goalSelector.add(3, new Goal() {
				{
					setControls(EnumSet.of(Control.MOVE, Control.LOOK));
				}

				@Override
				public boolean canStart() {
					return estado() == 0;
				}

				@Override
				public void tick() {
					PlayerEntity p = getWorld().getClosestPlayer(Lloron.this, 16.0);
					if (p == null || p.isSpectator() || p.isCreative()) {
						return;
					}
					getLookControl().lookAt(p, 10.0F, 10.0F);
					if (age % 10 == 0) {
						if (squaredDistanceTo(p) > 6.0) {
							getNavigation().startMovingTo(p, 0.7);
						} else {
							getNavigation().stop();
						}
					}
				}
			});
			this.targetSelector.add(1, new RevengeGoal(this));
			this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true) {
				@Override
				public boolean canStart() {
					return enojado() && super.canStart();
				}
			});
		}

		@Override
		public boolean damage(DamageSource s, float d) {
			boolean r = super.damage(s, d);
			if (r && !getWorld().isClient && !enojado() && s.getAttacker() instanceof LivingEntity a) {
				estado(1);
				setTarget(a);
				EntityAttributeInstance v = getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
				if (v != null && !v.hasModifier(ENOJO)) {
					v.addTemporaryModifier(new EntityAttributeModifier(ENOJO, 0.08, EntityAttributeModifier.Operation.ADD_VALUE));
				}
			}
			if (r) {
				sinGolpe = 0;
			}
			return r;
		}

		@Override
		public void tick() {
			super.tick();
			if (!(getWorld() instanceof ServerWorld sw)) {
				return;
			}
			if (estado() == 0) {
				sinGolpe++;
				if (age % 20 == 0) {
					for (PlayerEntity p : Util.jugadores(this, 4.0)) {
						p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0, false, false, true));
					}
				}
				if (sinGolpe > 600) {
					estado(2);
					irse = 140;
				}
			}
			if (estado() != 1 && age % 6 == 0) {
				Vec3d f = getRotationVec(1.0F).multiply(0.3);
				sw.spawnParticles(ParticleTypes.FALLING_WATER, getX() + f.x, getEyeY() - 0.15, getZ() + f.z, 1, 0.12, 0.0, 0.12, 0.0);
			}
			if (estado() == 2) {
				PlayerEntity p = getWorld().getClosestPlayer(this, 24.0);
				if (age % 20 == 0 && p != null) {
					Vec3d lejos = NoPenaltyTargeting.findFrom(this, 14, 6, p.getPos());
					if (lejos != null) {
						getNavigation().startMovingTo(lejos.x, lejos.y, lejos.z, 0.8);
					}
				}
				if (--irse <= 0) {
					sw.spawnParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 20, 0.3, 0.6, 0.3, 0.02);
					discard();
				}
			}
		}

		@Override
		public void writeCustomDataToNbt(NbtCompound n) {
			super.writeCustomDataToNbt(n);
			n.putInt("Lloron", estado());
		}

		@Override
		public void readCustomDataFromNbt(NbtCompound n) {
			super.readCustomDataFromNbt(n);
			estado(n.getInt("Lloron"));
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			super.dropLoot(s, jugador);
			if (getRandom().nextFloat() < 0.2F) {
				dropStack(PotionContentsComponent.createStack(Items.POTION, Potions.WATER));
			}
		}
	}

	/** Congelado: su golpe da Lentitud II 4 s y la pantalla escarchada; deja nieve al caminar; no le afecta la nieve polvo. */
	public static class Congelado extends Base {
		public Congelado(EntityType<? extends ZombieEntity> t, World w) {
			super(t, w);
		}

		@Override
		public boolean tryAttack(Entity t) {
			boolean r = super.tryAttack(t);
			if (r && t instanceof LivingEntity le) {
				le.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1));
				le.setFrozenTicks(Math.max(le.getFrozenTicks(), 135));
				playSound(SoundEvents.BLOCK_POWDER_SNOW_STEP, 1.0F, 0.8F);
			}
			return r;
		}

		@Override
		public boolean canFreeze() {
			return false;
		}

		@Override
		public void tick() {
			super.tick();
			if (getWorld() instanceof ServerWorld sw && age % 10 == 0 && isOnGround() && getVelocity().horizontalLengthSquared() > 1.0E-4) {
				BlockPos p = getBlockPos();
				if (Blocks.SNOW.getDefaultState().canPlaceAt(sw, p)) {
					Huellas.poner(sw, p, Blocks.SNOW, 400);
				}
			}
		}

		@Override
		protected void dropLoot(DamageSource s, boolean jugador) {
			Util.soltar(this, Items.ROTTEN_FLESH, 0, 1);
			Util.soltar(this, Items.SNOWBALL, 1, 3);
			Util.talVez(this, Items.ICE, 0.15F);
		}
	}
}
