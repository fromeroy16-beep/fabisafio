package fabisafio.mixin;

import fabisafio.reglas.RegistroObjetos;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Registro de objetos: lo que suelta un jugador vigilado (también al morir). */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityRegistroMixin {
	@Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;", at = @At("HEAD"), require = 0)
	private void fabisafio$solto(ItemStack pila, boolean azar, boolean conservar, CallbackInfoReturnable<ItemEntity> cir) {
		if ((Object) this instanceof ServerPlayerEntity jugador) {
			RegistroObjetos.solto(jugador, pila);
		}
	}
}
