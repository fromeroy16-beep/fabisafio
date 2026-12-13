package fabisafio.mixin;

import fabisafio.cambios.Cambios;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cambio "Sin encantamientos": los aldeanos dejan agotados los tratos que dan algo encantado (libros encantados, armas y armaduras
 * encantadas). Al reabastecerse con el cambio apagado vuelven a estar disponibles. El Aldeano Fabisafío no se toca.
 */
@Mixin(MerchantEntity.class)
public abstract class MerchantEntityMixin {
	@Inject(method = "getOffers", at = @At("RETURN"))
	private void fabisafio$sinEncantamientos(CallbackInfoReturnable<TradeOfferList> cir) {
		MerchantEntity m = (MerchantEntity) (Object) this;
		if (m.getWorld().isClient() || !Cambios.activo("sin-encantamientos") || cir.getReturnValue() == null
			|| Registries.ENTITY_TYPE.getId(m.getType()).getNamespace().startsWith("fabisafio")) {
			return;
		}
		for (TradeOffer o : cir.getReturnValue()) {
			ItemStack s = o.getSellItem();
			if (!o.isDisabled() && (!s.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT).isEmpty()
				|| !s.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT).isEmpty())) {
				o.disable();
			}
		}
	}
}
