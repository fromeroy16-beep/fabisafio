package fabisafio.criaturas;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.world.World;

/** Solo la forma visible del hueso lanzado. El daño y el impacto los decide el servidor. */
public class HuesoEntity extends ThrownItemEntity {
	public HuesoEntity(EntityType<? extends HuesoEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected Item getDefaultItem() {
		return Items.BONE;
	}
}
