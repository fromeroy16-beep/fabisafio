package fabisafio.criaturas;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/** Solo la parte visible (fase, variante y rastro del cuerpo). La lógica vive en el servidor. */
public class CiempiesEntity extends HostileEntity {
	public static final int VARIANTES = 4;
	public static final int TRAIL_MAX = 48;
	private static final float[][] OBJETIVO = new float[][]{
		{0.0F, 0.15F, 0.7F, 0.0F, 0.16F}, {7.0F, 0.75F, 0.45F, 0.0F, 0.2F}, {0.0F, 0.0F, 0.95F, 0.0F, 0.4F}, {0.0F, 0.0F, 0.95F, 1.0F, 0.24F}
	};
	private static final TrackedData<Integer> FASE = DataTracker.registerData(CiempiesEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> VARIANTE = DataTracker.registerData(CiempiesEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int faseTicks;
	private int ultimaFase;
	private float alz;
	private float abre;
	private float tip;
	private float enrosca;
	public final double[] trailX = new double[TRAIL_MAX];
	public final double[] trailZ = new double[TRAIL_MAX];
	public int trailN;

	public CiempiesEntity(EntityType<? extends CiempiesEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes();
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FASE, 0);
		builder.add(VARIANTE, 0);
	}

	public int getFase() {
		return this.dataTracker.get(FASE);
	}

	public int getVariante() {
		return this.dataTracker.get(VARIANTE);
	}

	public void setVariante(int v) {
		this.dataTracker.set(VARIANTE, Math.floorMod(v, VARIANTES));
	}

	public int getFaseTicks() {
		return this.faseTicks;
	}

	public float getAlz() {
		return this.alz;
	}

	public float getAbre() {
		return this.abre;
	}

	public float getTip() {
		return this.tip;
	}

	public float getEnrosca() {
		return this.enrosca;
	}

	@Override
	public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, EntityData entityData) {
		this.setVariante(world.getRandom().nextInt(VARIANTES));
		return super.initialize(world, difficulty, spawnReason, entityData);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putInt("Variante", this.getVariante());
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		if (nbt.contains("Variante")) {
			this.setVariante(nbt.getInt("Variante"));
		}
	}

	@Override
	public void tick() {
		super.tick();
		int f = this.getFase();
		if (f != this.ultimaFase) {
			this.ultimaFase = f;
			this.faseTicks = 0;
		} else {
			this.faseTicks++;
		}

		float[] o = OBJETIVO[Math.floorMod(f, OBJETIVO.length)];
		this.alz = this.alz + (o[0] - this.alz) * o[4];
		this.abre = this.abre + (o[1] - this.abre) * o[4];
		this.tip = this.tip + (o[2] - this.tip) * o[4];
		this.enrosca = this.enrosca + (o[3] - this.enrosca) * o[4];
		if (this.getWorld().isClient) {
			this.guardarRecorrido();
		}
	}

	private void guardarRecorrido() {
		double x = this.getX();
		double z = this.getZ();
		if (this.trailN > 0) {
			double dx = x - this.trailX[0];
			double dz = z - this.trailZ[0];
			double d2 = dx * dx + dz * dz;
			if (d2 > 9.0) {
				this.trailN = 0;
			} else if (d2 < 0.0625) {
				return;
			}
		}

		int n = Math.min(this.trailN, TRAIL_MAX - 1);
		System.arraycopy(this.trailX, 0, this.trailX, 1, n);
		System.arraycopy(this.trailZ, 0, this.trailZ, 1, n);
		this.trailX[0] = x;
		this.trailZ[0] = z;
		this.trailN = n + 1;
	}

	@Override
	public Box getVisibilityBoundingBox() {
		return this.getBoundingBox().expand(5.0, 0.5, 5.0);
	}
}
