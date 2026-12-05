package fabisafio.meteoritos;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** El meteorito en el cliente: cae en línea recta dejando humo y fuego; lo demás lo decide el servidor. */
public class MeteoritoEntity extends Entity {
	private static final TrackedData<Float> TAMANO = DataTracker.registerData(MeteoritoEntity.class, TrackedDataHandlerRegistry.FLOAT);

	public MeteoritoEntity(EntityType<? extends MeteoritoEntity> tipo, World nivel) {
		super(tipo, nivel);
		this.noClip = true;
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(TAMANO, 1.0F);
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound t) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound t) {
	}

	@Override
	public boolean shouldRender(double d) {
		return true;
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

	public float tamano() {
		return this.dataTracker.get(TAMANO);
	}

	@Override
	public void tick() {
		super.tick();
		Vec3d v = this.getVelocity();
		Vec3d p = this.getPos();
		Vec3d sig = p.add(v);
		World nivel = this.getWorld();
		if (nivel.isClient) {
			for (int i = 0; i < 2; i++) {
				double k = this.random.nextDouble();
				nivel.addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, true,
					p.x - v.x * k + (this.random.nextDouble() - 0.5), p.y - v.y * k + (this.random.nextDouble() - 0.5),
					p.z - v.z * k + (this.random.nextDouble() - 0.5), -v.x * 0.05, -v.y * 0.05 + 0.02, -v.z * 0.05);
			}
		}
		this.setPosition(sig.x, sig.y, sig.z);
	}
}
