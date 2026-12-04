package fabisafio.criaturas;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.world.World;

/** Solo la parte visible (fase y golpe que manda el servidor). La lógica vive en el servidor. */
public class FantasmaEntity extends HostileEntity {
	private static final TrackedData<Integer> FASE = DataTracker.registerData(FantasmaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> GOLPE = DataTracker.registerData(FantasmaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> DURACION = DataTracker.registerData(FantasmaEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int animTicks;
	private int animFase = -1;
	private int animGolpe = -1;

	public FantasmaEntity(EntityType<? extends FantasmaEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes();
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(FASE, 0);
		builder.add(GOLPE, 0);
		builder.add(DURACION, 1);
	}

	public int getFase() {
		return this.dataTracker.get(FASE);
	}

	public int getGolpe() {
		return this.dataTracker.get(GOLPE);
	}

	public int getDuracion() {
		return this.dataTracker.get(DURACION);
	}

	public int getAnimTicks() {
		return this.animTicks;
	}

	@Override
	public void tick() {
		super.tick();
		int f = this.getFase();
		int g = this.getGolpe();
		if (f == this.animFase && g == this.animGolpe) {
			this.animTicks++;
		} else {
			this.animFase = f;
			this.animGolpe = g;
			this.animTicks = 0;
		}
	}
}
