package fabisafio.criaturas;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** Solo la parte visible (fase que manda el servidor y paso al caminar). La lógica vive en el servidor. */
public class EncadenadoEntity extends HostileEntity {
	private static final TrackedData<Integer> FASE = DataTracker.registerData(EncadenadoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> DURACION = DataTracker.registerData(EncadenadoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int faseTicks;
	private int ultimaFase;
	private float caminaK;
	private float caminaKPrev;

	public EncadenadoEntity(EntityType<? extends EncadenadoEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes();
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FASE, 0);
		builder.add(DURACION, 0);
	}

	public int getFase() {
		return this.dataTracker.get(FASE);
	}

	public int getDuracion() {
		return Math.max(1, this.dataTracker.get(DURACION));
	}

	public int getFaseTicks() {
		return this.faseTicks;
	}

	public float getCaminaK(float delta) {
		return MathHelper.lerp(delta, this.caminaKPrev, this.caminaK);
	}

	@Override
	public Box getVisibilityBoundingBox() {
		return this.getBoundingBox().expand(2.4, 0.5, 2.4);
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

		double dx = this.getX() - this.prevX;
		double dz = this.getZ() - this.prevZ;
		this.caminaKPrev = this.caminaK;
		this.caminaK = this.caminaK + ((f == 0 && dx * dx + dz * dz > 4.0E-4 ? 1.0F : 0.0F) - this.caminaK) * 0.2F;
	}
}
