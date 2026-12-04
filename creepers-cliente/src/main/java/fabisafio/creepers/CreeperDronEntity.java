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

/** Solo la parte visible: fase, luz y hélices. La lógica vive en el servidor. */
public class CreeperDronEntity extends HostileEntity {
	private static final TrackedData<Integer> FASE = DataTracker.registerData(CreeperDronEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Boolean> LED = DataTracker.registerData(CreeperDronEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private float angHelice;
	private float prevAngHelice;
	private float rpm = 0.4F;
	private float prevRpm = 0.4F;
	private float yawAnterior;
	private boolean yawListo;

	public CreeperDronEntity(EntityType<? extends CreeperDronEntity> type, World world) {
		super(type, world);
		this.setNoGravity(true);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0)
			.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
			.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FASE, 0);
		builder.add(LED, false);
	}

	public int getFase() {
		return this.dataTracker.get(FASE);
	}

	public boolean armado() {
		int f = this.getFase();
		return this.isAlive() && (f == 2 || f == 5);
	}

	public boolean ledEncendido() {
		if (!this.isAlive()) {
			return false;
		}
		int f = this.getFase();
		if (f == 2) {
			return this.dataTracker.get(LED);
		}
		return f == 5 ? true : this.age % 24 < 3;
	}

	public boolean estaFlotando() {
		return this.isAlive() && this.getFase() != 5;
	}

	public float getAnguloHelice(float delta) {
		return MathHelper.lerp(delta, this.prevAngHelice, this.angHelice);
	}

	public float getRpm(float delta) {
		return MathHelper.lerp(delta, this.prevRpm, this.rpm);
	}

	private void animarCliente() {
		this.prevAngHelice = this.angHelice;
		this.prevRpm = this.rpm;
		float meta;
		if (!this.isAlive()) {
			meta = 0.1F;
		} else {
			int f = this.getFase();
			meta = f != 2 && f != 5 ? (f == 0 ? 0.4F : 0.6F) : 1.0F;
		}
		this.rpm = this.rpm + (meta - this.rpm) * 0.25F;
		this.angHelice = this.angHelice + (5.0F + 40.0F * this.rpm) / 20.0F;
		if (this.angHelice > 6283.185F) {
			this.angHelice -= 6283.185F;
			this.prevAngHelice -= 6283.185F;
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getWorld().isClient) {
			this.animarCliente();
			if (!this.yawListo) {
				this.yawAnterior = this.getYaw();
				this.yawListo = true;
			}
			this.prevBodyYaw = this.yawAnterior;
			this.bodyYaw = this.getYaw();
			this.yawAnterior = this.bodyYaw;
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_CREEPER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.DRON_DERRIBADO;
	}
}
