package fabisafio.bestias;

import java.util.EnumSet;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** Hongo venenoso: camina a saltitos y, si te acercas, suelta una nube de esporas (Veneno I 5 s, no mata). */
public class HongoEntity extends HostileEntity {
	public static final TrackedData<Integer> ESTADO = DataTracker.registerData(HongoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int espera, soplando;

	public HongoEntity(EntityType<? extends HongoEntity> t, World w) {
		super(t, w);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder b) {
		super.initDataTracker(b);
		b.add(ESTADO, 0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(1, new SwimGoal(this));
		this.goalSelector.add(2, new Goal() {
			{
				setControls(EnumSet.of(Control.MOVE));
			}

			@Override
			public boolean canStart() {
				LivingEntity t = getTarget();
				return t != null && t.isAlive() && squaredDistanceTo(t) > 4.0;
			}

			@Override
			public void tick() {
				LivingEntity t = getTarget();
				if (t != null && age % 10 == 0) {
					getNavigation().startMovingTo(t, 1.0);
				}
			}
		});
		this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
		this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
		this.goalSelector.add(7, new LookAroundGoal(this));
		this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			return;
		}
		if (espera > 0) {
			espera--;
		}
		if (soplando > 0 && --soplando == 0) {
			this.dataTracker.set(ESTADO, 0);
		}
		// saltitos al caminar
		if (isOnGround() && getVelocity().horizontalLengthSquared() > 1.0E-4 && age % 12 == 0) {
			jump();
		}
		LivingEntity t = getTarget();
		if (espera == 0 && t != null && t.isAlive() && squaredDistanceTo(t) < 9.0) {
			esporas();
		}
	}

	private void esporas() {
		espera = 80;
		soplando = 20;
		this.dataTracker.set(ESTADO, 1);
		AreaEffectCloudEntity nube = new AreaEffectCloudEntity(getWorld(), getX(), getY() + 0.3, getZ());
		nube.setOwner(this);
		nube.setRadius(2.6F);
		nube.setRadiusOnUse(-0.2F);
		nube.setDuration(50);
		nube.setWaitTime(0);
		nube.setRadiusGrowth(-0.02F);
		nube.addEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0));
		getWorld().spawnEntity(nube);
		if (getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.8, getZ(), 30, 1.2, 0.6, 1.2, 0.01);
		}
		getWorld().playSound(null, getBlockPos(), SoundEvents.BLOCK_FUNGUS_BREAK, SoundCategory.HOSTILE, 1.0F, 0.6F);
	}

	@Override
	protected void dropLoot(DamageSource s, boolean jugador) {
		Util.soltar(this, getRandom().nextBoolean() ? Items.BROWN_MUSHROOM : Items.RED_MUSHROOM, 1, 2);
		Util.talVez(this, Items.SPORE_BLOSSOM, 0.1F);
	}
}
