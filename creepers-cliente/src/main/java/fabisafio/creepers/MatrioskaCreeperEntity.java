package fabisafio.creepers;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Solo la parte visible: mecha y apertura. La lógica vive en el servidor. */
public class MatrioskaCreeperEntity extends HostileEntity {
	private static final TrackedData<Integer> FUSE_DIR = DataTracker.registerData(MatrioskaCreeperEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> MECHA = DataTracker.registerData(MatrioskaCreeperEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Boolean> ABRIENDO = DataTracker.registerData(MatrioskaCreeperEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private int lastFuse;
	private int fuse;
	private int lastAbrir;
	private int abrir;

	public MatrioskaCreeperEntity(EntityType<? extends MatrioskaCreeperEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
			.add(EntityAttributes.GENERIC_SCALE, 1.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FUSE_DIR, -1);
		builder.add(MECHA, 30);
		builder.add(ABRIENDO, false);
	}

	public int getFuseDir() {
		return this.dataTracker.get(FUSE_DIR);
	}

	public int getMecha() {
		return Math.max(4, this.dataTracker.get(MECHA));
	}

	public boolean isAbriendo() {
		return this.dataTracker.get(ABRIENDO);
	}

	public float getClientFuseTime(float delta) {
		return MathHelper.lerp(delta, this.lastFuse, this.fuse) / (this.getMecha() - 2);
	}

	public float getClientAbrirSegundos(float delta) {
		return this.isAbriendo() ? MathHelper.lerp(delta, this.lastAbrir, this.abrir) / 20.0F : -1.0F;
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return this.isAbriendo() && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
	}

	@Override
	public void tick() {
		if (this.isAlive()) {
			this.lastFuse = this.fuse;
			this.lastAbrir = this.abrir;
			if (this.isAbriendo()) {
				this.abrir++;
			} else if (this.getFuseDir() > 0) {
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
