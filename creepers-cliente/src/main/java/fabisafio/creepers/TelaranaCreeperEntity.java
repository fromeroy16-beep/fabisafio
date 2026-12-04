package fabisafio.creepers;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Solo la parte visible: contador de mecha. La lógica vive en el servidor. */
public class TelaranaCreeperEntity extends HostileEntity {
	private static final TrackedData<Integer> FUSE_DIR = DataTracker.registerData(TelaranaCreeperEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int lastFuse;
	private int fuse;

	public TelaranaCreeperEntity(EntityType<? extends TelaranaCreeperEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FUSE_DIR, -1);
	}

	public int getFuseDir() {
		return this.dataTracker.get(FUSE_DIR);
	}

	public float getClientFuseTime(float delta) {
		return MathHelper.lerp(delta, this.lastFuse, this.fuse) / 28.0F;
	}

	@Override
	public void tick() {
		if (this.isAlive()) {
			this.lastFuse = this.fuse;
			if (this.getFuseDir() > 0) {
				this.fuse++;
			} else if (this.fuse > 0) {
				this.fuse = 0;
				this.lastFuse = 0;
			}
		}
		super.tick();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_CREEPER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_CREEPER_DEATH;
	}
}
