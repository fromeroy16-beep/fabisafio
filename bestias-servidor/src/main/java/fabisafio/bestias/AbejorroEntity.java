package fabisafio.bestias;

import java.util.EnumSet;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.FlyGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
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
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Abejorro: vuela entre las flores y pica (2 de daño y Lentitud I 3 s); después se aleja un poco y vuelve. */
public class AbejorroEntity extends HostileEntity {
	public static final TrackedData<Integer> ESTADO = DataTracker.registerData(AbejorroEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int espera;

	public AbejorroEntity(EntityType<? extends AbejorroEntity> t, World w) {
		super(t, w);
		this.moveControl = new FlightMoveControl(this, 20, true);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0).add(EntityAttributes.GENERIC_FLYING_SPEED, 0.6)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 12.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder b) {
		super.initDataTracker(b);
		b.add(ESTADO, 0);
	}

	@Override
	protected EntityNavigation createNavigation(World w) {
		BirdNavigation n = new BirdNavigation(this, w);
		n.setCanPathThroughDoors(false);
		n.setCanSwim(true);
		n.setCanEnterOpenDoors(true);
		return n;
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new Goal() {
			{
				setControls(EnumSet.of(Control.MOVE, Control.LOOK));
			}

			@Override
			public boolean canStart() {
				LivingEntity t = getTarget();
				return t != null && t.isAlive();
			}

			@Override
			public void tick() {
				LivingEntity t = getTarget();
				if (t == null) {
					return;
				}
				getLookControl().lookAt(t, 30.0F, 30.0F);
				if (espera > 20) {
					// se aleja y sube después de picar
					moveControl.moveTo(t.getX() + (getX() - t.getX()) * 3, t.getY() + 3.0, t.getZ() + (getZ() - t.getZ()) * 3, 1.0);
					return;
				}
				moveControl.moveTo(t.getX(), t.getBodyY(0.6), t.getZ(), 1.3);
				if (espera == 0 && squaredDistanceTo(t) < 2.2) {
					espera = 50;
					if (t.damage(getDamageSources().mobAttack(AbejorroEntity.this), 2.0F)) {
						t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0));
					}
					getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_BEE_STING, SoundCategory.HOSTILE, 1.0F, 0.8F);
				}
			}
		});
		this.goalSelector.add(5, new FlyGoal(this, 1.0));
		this.goalSelector.add(6, new LookAroundGoal(this));
		this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && espera > 0) {
			espera--;
		}
	}

	@Override
	public boolean handleFallDamage(float d, float m, DamageSource s) {
		return false;
	}

	@Override
	protected void fall(double h, boolean suelo, net.minecraft.block.BlockState b, BlockPos p) {
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ENTITY_BEE_LOOP_AGGRESSIVE;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource s) {
		return SoundEvents.ENTITY_BEE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_BEE_DEATH;
	}

	@Override
	public float getSoundPitch() {
		return 0.7F;
	}

	@Override
	protected void dropLoot(DamageSource s, boolean jugador) {
		Util.talVez(this, Items.HONEY_BOTTLE, 0.2F);
	}
}
