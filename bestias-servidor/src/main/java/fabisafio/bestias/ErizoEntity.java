package fabisafio.bestias;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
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
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** Erizo: tranquilo, pero si lo tocas o lo golpeas te pincha (2 de daño y un empujón). Enrollado recibe la mitad de daño. */
public class ErizoEntity extends PathAwareEntity {
	public static final TrackedData<Integer> ESTADO = DataTracker.registerData(ErizoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int enrollado, espera;

	public ErizoEntity(EntityType<? extends ErizoEntity> t, World w) {
		super(t, w);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 8.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder b) {
		super.initDataTracker(b);
		b.add(ESTADO, 0);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
		this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
		this.goalSelector.add(7, new LookAroundGoal(this));
	}

	@Override
	public boolean damage(DamageSource s, float d) {
		if (!getWorld().isClient) {
			Entity a = s.getAttacker();
			if (a instanceof LivingEntity le && s.getSource() == a && squaredDistanceTo(a) < 16.0) {
				pinchar(le);
			}
			boolean ya = enrollado > 0;
			enrollar();
			return super.damage(s, ya ? d * 0.5F : d);
		}
		return super.damage(s, d);
	}

	private void enrollar() {
		enrollado = 80;
		this.dataTracker.set(ESTADO, 1);
		getNavigation().stop();
	}

	private void pinchar(LivingEntity le) {
		if (le.damage(getDamageSources().thorns(this), 2.0F)) {
			le.takeKnockback(0.5, getX() - le.getX(), getZ() - le.getZ());
		}
		getWorld().playSound(null, getBlockPos(), SoundEvents.ENCHANT_THORNS_HIT, SoundCategory.NEUTRAL, 0.8F, 1.3F);
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			return;
		}
		if (enrollado > 0) {
			getNavigation().stop();
			if (--enrollado == 0) {
				this.dataTracker.set(ESTADO, 0);
			}
		}
		if (espera > 0) {
			espera--;
		}
		if (espera == 0) {
			for (PlayerEntity p : getWorld().getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(0.15), p -> p.isAlive() && !p.isSpectator())) {
				pinchar(p);
				enrollar();
				espera = 20;
				break;
			}
		}
	}

	@Override
	protected void dropLoot(DamageSource s, boolean jugador) {
		Util.soltar(this, Bestias.PUA, 1, 2);
	}
}
