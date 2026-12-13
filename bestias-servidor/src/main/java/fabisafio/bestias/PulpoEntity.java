package fabisafio.bestias;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.control.AquaticMoveControl;
import net.minecraft.entity.ai.control.YawAdjustingLookControl;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimAroundGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SwimNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Pulpo de río: nada tranquilo y, si te acercas, te tira un chorro de tinta (Ceguera 3 s, sin daño). */
public class PulpoEntity extends WaterCreatureEntity {
	public static final TrackedData<Integer> ESTADO = DataTracker.registerData(PulpoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int espera;

	public PulpoEntity(EntityType<? extends PulpoEntity> t, World w) {
		super(t, w);
		this.moveControl = new AquaticMoveControl(this, 85, 10, 0.1F, 0.5F, true);
		this.lookControl = new YawAdjustingLookControl(this, 10);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 12.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.9);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder b) {
		super.initDataTracker(b);
		b.add(ESTADO, 0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(1, new SwimAroundGoal(this, 1.0, 20));
		this.goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
	}

	@Override
	protected EntityNavigation createNavigation(World w) {
		return new SwimNavigation(this, w);
	}

	@Override
	public void travel(Vec3d input) {
		if (canMoveVoluntarily() && isTouchingWater()) {
			updateVelocity(getMovementSpeed(), input);
			move(MovementType.SELF, getVelocity());
			setVelocity(getVelocity().multiply(0.9));
		} else {
			super.travel(input);
		}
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
		if (espera == 0 && age % 10 == 0) {
			for (PlayerEntity p : Util.jugadores(this, 6.0)) {
				if (canSee(p)) {
					tinta(p);
					break;
				}
			}
		}
		if (espera < 100 && this.dataTracker.get(ESTADO) != 0) {
			this.dataTracker.set(ESTADO, 0);
		}
	}

	private void tinta(PlayerEntity p) {
		espera = 120;
		this.dataTracker.set(ESTADO, 1);
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
		if (getWorld() instanceof ServerWorld sw) {
			Vec3d d = p.getEyePos().subtract(getPos()).normalize();
			for (int i = 1; i <= 8; i++) {
				Vec3d q = getPos().add(d.multiply(i * 0.6));
				sw.spawnParticles(ParticleTypes.SQUID_INK, q.x, q.y + 0.4, q.z, 3, 0.15, 0.15, 0.15, 0.01);
			}
		}
		getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_SQUID_SQUIRT, SoundCategory.NEUTRAL, 1.0F, 1.2F);
	}

	@Override
	protected void dropLoot(DamageSource s, boolean jugador) {
		Util.soltar(this, Items.INK_SAC, 1, 2);
		Util.talVez(this, Items.COD, 0.25F);
	}
}
