package fabisafio.criaturas;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;

/** Solo la forma visible (con el hueso en la mano). Lo que hace vive en el servidor. */
public class LanzahuesosEntity extends HostileEntity implements RangedAttackMob {
	public LanzahuesosEntity(EntityType<? extends LanzahuesosEntity> type, World world) {
		super(type, world);
		if (this.getMainHandStack().isEmpty()) {
			this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BONE));
			this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
		}
	}

	public static DefaultAttributeContainer.Builder atributos() {
		return HostileEntity.createHostileAttributes();
	}

	@Override
	public void shootAt(LivingEntity target, float pullProgress) {
	}
}
