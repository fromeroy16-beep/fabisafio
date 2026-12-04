package fabisafio.criaturas;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.world.World;

/** Solo la forma visible. Lo que hace vive en el servidor. */
public class FlashbangEntity extends HostileEntity {
	public FlashbangEntity(EntityType<? extends FlashbangEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes();
	}
}
