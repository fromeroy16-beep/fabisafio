package fabisafio.corazones;

import fabisafio.cambios.Cambios;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

/**
 * Corazón de absorción: cura 2 corazones y da 2 corazones amarillos por 2 minutos (como la manzana dorada, sin regeneración).
 * Comer otro rellena los amarillos y reinicia el tiempo. Con el cambio "Sin absorción" de Peñis solo cura.
 */
public class CorazonAbsorcionItem extends Item {
	static final int DURACION = 2 * 60 * 20;

	public CorazonAbsorcionItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		ItemStack r = super.finishUsing(stack, world, quien);
		if (!world.isClient() && quien instanceof ServerPlayerEntity p) {
			p.heal(4.0F);
			if (!Cambios.activo("sin-absorcion")) {
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, DURACION, 0));
				p.setAbsorptionAmount(Math.max(p.getAbsorptionAmount(), 4.0F));
			}
		}
		return r;
	}
}
