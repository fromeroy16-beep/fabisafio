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
 * Corazón de absorción: cura 2 corazones y suma 2 corazones amarillos (hasta 6) que duran 2 minutos; se puede comer sin límite
 * y cada uno reinicia el tiempo. Con el cambio "Sin absorción" de Peñis solo cura.
 */
public class CorazonAbsorcionItem extends Item {
	static final int DURACION = 2 * 60 * 20;
	/** 6 corazones amarillos. */
	static final float TOPE = 12.0F;

	public CorazonAbsorcionItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity quien) {
		ItemStack r = super.finishUsing(stack, world, quien);
		if (!world.isClient() && quien instanceof ServerPlayerEntity p) {
			p.heal(4.0F);
			if (!Cambios.activo("sin-absorcion")) {
				float antes = p.getAbsorptionAmount();
				// el efecto lleva el tiempo (y se ve en el inventario); el modificador da espacio para los 6 amarillos
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, DURACION, 0));
				Corazones.espacioAmarillos(p);
				p.setAbsorptionAmount(Math.max(p.getAbsorptionAmount(), Math.min(antes + 4.0F, TOPE)));
			}
		}
		return r;
	}
}
