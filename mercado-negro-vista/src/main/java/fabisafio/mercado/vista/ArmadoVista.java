package fabisafio.mercado.vista;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;

public class ArmadoVista extends Item {
	public ArmadoVista(Item.Settings s) {
		super(s);
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.TOOT_HORN;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 60;
	}
}
