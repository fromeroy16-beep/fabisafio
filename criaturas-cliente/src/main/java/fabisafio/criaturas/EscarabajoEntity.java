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
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/** Solo la parte visible (fase y variante que manda el servidor). La lógica vive en el servidor. */
public class EscarabajoEntity extends HostileEntity {
	public static final int VARIANTES = 4;
	private static final float[][] OBJETIVO = new float[][]{
		{0.0F, 0.0F, 0.0F, 0.0F, 0.12F},
		{0.3F, 0.5F, 1.0F, 0.35F, 0.1F},
		{1.0F, 0.25F, 0.0F, 0.0F, 0.4F},
		{1.0F, 0.35F, 0.9F, 0.08F, 0.25F},
		{0.0F, 0.0F, 0.0F, 0.0F, 0.12F}
	};
	private static final TrackedData<Integer> FASE = DataTracker.registerData(EscarabajoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> VARIANTE = DataTracker.registerData(EscarabajoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int faseTicks;
	private int ultimaFase;
	private float ely;
	private float cab;
	private float agacha;
	private float tembl;

	public EscarabajoEntity(EntityType<? extends EscarabajoEntity> type, World world) {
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

	public float getEly() {
		return this.ely;
	}

	public float getCab() {
		return this.cab;
	}

	public float getAgacha() {
		return this.agacha;
	}

	public float getTembl() {
		return this.tembl;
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
		this.ely = this.ely + (o[0] - this.ely) * o[4];
		this.cab = this.cab + (o[1] - this.cab) * o[4];
		this.agacha = this.agacha + (o[2] - this.agacha) * o[4];
		this.tembl = this.tembl + (o[3] - this.tembl) * o[4];
	}
}
