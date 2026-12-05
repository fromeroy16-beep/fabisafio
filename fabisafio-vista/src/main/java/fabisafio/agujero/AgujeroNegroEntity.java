package fabisafio.agujero;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/** El agujero en el cliente: solo existe para que el servidor pueda sincronizarlo; se dibuja con los datos de {@link AgujeroNet}. */
public class AgujeroNegroEntity extends Entity {
	private static final TrackedData<Float> RADIO = DataTracker.registerData(AgujeroNegroEntity.class, TrackedDataHandlerRegistry.FLOAT);

	public AgujeroNegroEntity(EntityType<?> tipo, World nivel) {
		super(tipo, nivel);
		this.noClip = true;
		this.setNoGravity(true);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(RADIO, 15.0F);
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound tag) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound tag) {
	}
}
