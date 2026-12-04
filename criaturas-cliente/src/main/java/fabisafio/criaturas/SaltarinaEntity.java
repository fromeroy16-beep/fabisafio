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
public class SaltarinaEntity extends HostileEntity {
	public static final int VARIANTES = 4;
	private static final TrackedData<Integer> FASE = DataTracker.registerData(SaltarinaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> VARIANTE = DataTracker.registerData(SaltarinaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Byte> TREPANDO = DataTracker.registerData(SaltarinaEntity.class, TrackedDataHandlerRegistry.BYTE);
	private int faseTicks;
	private int ultimaFase;

	public SaltarinaEntity(EntityType<? extends SaltarinaEntity> type, World world) {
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
		builder.add(TREPANDO, (byte)0);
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
	}

	@Override
	public boolean isClimbing() {
		return this.dataTracker.get(TREPANDO) != 0;
	}
}
