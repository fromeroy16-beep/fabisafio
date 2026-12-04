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

/** Solo la parte visible (fase, variante y pulso de la campana). La lógica vive en el servidor. */
public class MedusaEntity extends HostileEntity {
	public static final int VARIANTES = 4;
	public static final double BORDE_CAMPANA = 0.375;
	private static final float[][] OBJETIVO = new float[][]{
		{0.0F, -0.12F, 5.2F, 0.06F, 0.1F},
		{-0.28F, -0.65F, 3.2F, 0.06F, 0.18F},
		{-0.35F, 0.3F, 9.0F, 0.06F, 0.3F},
		{0.0F, -0.22F, 3.6F, 0.34F, 0.12F},
		{0.0F, -0.05F, 2.4F, 0.06F, 0.1F}
	};
	private static final TrackedData<Integer> FASE = DataTracker.registerData(MedusaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> VARIANTE = DataTracker.registerData(MedusaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private float tilt;
	private float splay;
	private float om;
	private float abre;
	private float pulso;

	public MedusaEntity(EntityType<? extends MedusaEntity> type, World world) {
		super(type, world);
		this.setNoGravity(true);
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

	public float getTilt() {
		return this.tilt;
	}

	public float getSplay() {
		return this.splay;
	}

	public float getAbre() {
		return this.abre;
	}

	public float getPulso() {
		return this.pulso;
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
	public Box getVisibilityBoundingBox() {
		return this.getBoundingBox().expand(1.5, 0.0, 1.5).stretch(0.0, -3.0, 0.0);
	}

	@Override
	public void tick() {
		super.tick();
		this.setNoGravity(true);
		float[] o = OBJETIVO[Math.floorMod(this.getFase(), OBJETIVO.length)];
		float k = o[4];
		this.tilt = this.tilt + (o[0] - this.tilt) * k;
		this.splay = this.splay + (o[1] - this.splay) * k;
		this.om = this.om + (o[2] - this.om) * k;
		this.abre = this.abre + (o[3] - this.abre) * k;
		this.pulso = this.pulso + this.om / 20.0F;
	}
}
