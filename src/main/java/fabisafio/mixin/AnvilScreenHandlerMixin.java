package fabisafio.mixin;

import fabisafio.cambios.Cambios;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cambio "Sin encantamientos": el yunque no pasa encantamientos (libros ni objetos encantados). Reparar y renombrar sí. */
@Mixin(AnvilScreenHandler.class)
public abstract class AnvilScreenHandlerMixin extends ForgingScreenHandler {
	@Shadow
	@Final
	private Property levelCost;

	protected AnvilScreenHandlerMixin(ScreenHandlerType<?> tipo, int id, PlayerInventory inv, ScreenHandlerContext ctx) {
		super(tipo, id, inv, ctx);
	}

	@Inject(method = "updateResult", at = @At("TAIL"))
	private void fabisafio$sinEncantamientos(CallbackInfo ci) {
		if (this.player.getWorld().isClient() || !Cambios.activo("sin-encantamientos")) {
			return;
		}
		ItemStack b = this.input.getStack(1);
		if (encantado(b)) {
			this.output.setStack(0, ItemStack.EMPTY);
			this.levelCost.set(0);
			this.sendContentUpdates();
		}
	}

	private static boolean encantado(ItemStack s) {
		return !s.isEmpty() && (!s.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT).isEmpty()
			|| !s.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT).isEmpty());
	}
}
