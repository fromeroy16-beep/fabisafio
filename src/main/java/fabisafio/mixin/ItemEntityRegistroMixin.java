package fabisafio.mixin;

import fabisafio.reglas.RegistroObjetos;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registro de objetos: lo que agarra un jugador vigilado (se compara cuánto había antes y después de recogerlo). */
@Mixin(ItemEntity.class)
public abstract class ItemEntityRegistroMixin {
	@Unique
	private ItemStack fabisafio$antes = ItemStack.EMPTY;

	@Inject(method = "onPlayerCollision", at = @At("HEAD"), require = 0)
	private void fabisafio$antes(PlayerEntity jugador, CallbackInfo ci) {
		if (jugador instanceof ServerPlayerEntity sp && RegistroObjetos.vigila(sp)) {
			fabisafio$antes = ((ItemEntity) (Object) this).getStack().copy();
		}
	}

	@Inject(method = "onPlayerCollision", at = @At("RETURN"), require = 0)
	private void fabisafio$despues(PlayerEntity jugador, CallbackInfo ci) {
		if (fabisafio$antes.isEmpty()) {
			return;
		}
		ItemEntity yo = (ItemEntity) (Object) this;
		int cogidos = yo.isRemoved() ? fabisafio$antes.getCount() : fabisafio$antes.getCount() - yo.getStack().getCount();
		if (cogidos > 0 && jugador instanceof ServerPlayerEntity sp) {
			RegistroObjetos.agarro(sp, fabisafio$antes, cogidos);
		}
		fabisafio$antes = ItemStack.EMPTY;
	}
}
