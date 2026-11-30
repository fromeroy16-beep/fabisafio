package fabisafio.corazones;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

/** Corazón Ecuador: cura 6 corazones y da Fuerza I por 1 minuto; sin límite de uso, comer otro reinicia el minuto. Se apila hasta 16. */
public class CorazonEcuadorItem extends Item {
	static final int DURACION = 60 * 20;

	public CorazonEcuadorItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		ItemStack r = super.finishUsing(stack, world, quien);
		if (!world.isClient() && quien instanceof ServerPlayerEntity p) {
			p.heal(12.0F);
			p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, DURACION, 0));
		}
		return r;
	}
}
