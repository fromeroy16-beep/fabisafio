package fabisafio.supernova;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/** La estrella en el cliente: solo existe para que el servidor pueda sincronizarla; se dibuja con el estado de {@link SupernovaNet}. */
public class SupernovaEntity extends Entity {
	private static final TrackedData<Float> MAX_RADIUS = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Integer> BORN = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> DETONATED = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> HOLD = DataTracker.registerData(SupernovaEntity.class, TrackedDataHandlerRegistry.INTEGER);

	public SupernovaEntity(EntityType<? extends SupernovaEntity> tipo, World nivel) {
		super(tipo, nivel);
		this.noClip = true;
		this.setNoGravity(true);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(MAX_RADIUS, 250.0F);
		builder.add(BORN, 0);
		builder.add(DETONATED, -1);
		builder.add(HOLD, 0);
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound tag) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound tag) {
	}

	@Override
	public boolean shouldRender(double d) {
		return false;
	}

	@Override
	public boolean isOnFire() {
		return false;
	}

	@Override
	public boolean isPushedByFluids() {
		return false;
	}

	@Override
	public void addVelocity(double x, double y, double z) {
	}
}
