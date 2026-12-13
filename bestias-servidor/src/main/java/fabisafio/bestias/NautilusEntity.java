package fabisafio.bestias;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.control.AquaticMoveControl;
import net.minecraft.entity.ai.control.YawAdjustingLookControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.SwimAroundGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SwimNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Nautilus volador: vive en el agua y te embiste como un zombie (3 de daño y un empujón). Con /bestias vuelo si puede salir del
 * agua y perseguirte por el aire.
 */
public class NautilusEntity extends WaterCreatureEntity {
	public static final TrackedData<Integer> ESTADO = DataTracker.registerData(NautilusEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int espera;

	public NautilusEntity(EntityType<? extends NautilusEntity> t, World w) {
		super(t, w);
		this.moveControl = new AquaticMoveControl(this, 85, 10, 0.12F, 0.5F, true);
		this.lookControl = new YawAdjustingLookControl(this, 10);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 14.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 1.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder b) {
		super.initDataTracker(b);
		b.add(ESTADO, 0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(4, new SwimAroundGoal(this, 1.0, 20));
		this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, p -> p.isTouchingWater() || Config.vuelo));
	}

	@Override
	protected EntityNavigation createNavigation(World w) {
		return new SwimNavigation(this, w);
	}

	private boolean volando() {
		return Config.vuelo && !isTouchingWater() && getTarget() != null;
	}

	@Override
	public void travel(Vec3d input) {
		if (canMoveVoluntarily() && (isTouchingWater() || volando())) {
			updateVelocity(getMovementSpeed() * 0.1F, input);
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
		setNoGravity(volando());
		if (espera > 0) {
			espera--;
		}
		LivingEntity t = getTarget();
		if (t == null || !t.isAlive() || squaredDistanceTo(t) > 256.0 || !(isTouchingWater() || Config.vuelo)) {
			return;
		}
		// embestida: va directo hacia ti
		Vec3d d = t.getPos().add(0, t.getHeight() * 0.5, 0).subtract(getPos()).normalize();
		setVelocity(getVelocity().multiply(0.85).add(d.multiply(0.07)));
		setYaw((float) (MathHelper.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F);
		bodyYaw = getYaw();
		if (espera == 0 && squaredDistanceTo(t) < 1.7) {
			espera = 30;
			if (t.damage(getDamageSources().mobAttack(this), (float) getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE))) {
				t.takeKnockback(0.6, -d.x, -d.z);
			}
			setVelocity(d.multiply(-0.3));
			getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_TURTLE_HURT, SoundCategory.HOSTILE, 0.8F, 1.4F);
		}
	}

	@Override
	protected void dropLoot(DamageSource s, boolean jugador) {
		Util.talVez(this, Items.NAUTILUS_SHELL, 0.35F);
	}
}
