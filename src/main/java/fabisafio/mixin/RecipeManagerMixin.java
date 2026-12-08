package fabisafio.mixin;

import fabisafio.guia.Guia;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Las recetas del juego que maneja la guía (herramientas y armaduras): no se mandan a los clientes (así JEI, EMI y REI no las ven)
 * y no funcionan mientras su familia siga cerrada.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
	@Inject(method = {
		"getFirstMatch(Lnet/minecraft/recipe/RecipeType;Lnet/minecraft/recipe/input/RecipeInput;Lnet/minecraft/world/World;)Ljava/util/Optional;",
		"getFirstMatch(Lnet/minecraft/recipe/RecipeType;Lnet/minecraft/recipe/input/RecipeInput;Lnet/minecraft/world/World;Lnet/minecraft/util/Identifier;)Ljava/util/Optional;",
		"getFirstMatch(Lnet/minecraft/recipe/RecipeType;Lnet/minecraft/recipe/input/RecipeInput;Lnet/minecraft/world/World;Lnet/minecraft/recipe/RecipeEntry;)Ljava/util/Optional;"
	}, at = @At("RETURN"), cancellable = true)
	private void fabisafio$cerrado(CallbackInfoReturnable<Optional<RecipeEntry<?>>> cir) {
		Optional<RecipeEntry<?>> r = cir.getReturnValue();
		if (r != null && r.isPresent() && Guia.bloqueada(r.get().id())) {
			cir.setReturnValue(Optional.empty());
		}
	}

	@Inject(method = "getAllMatches(Lnet/minecraft/recipe/RecipeType;Lnet/minecraft/recipe/input/RecipeInput;Lnet/minecraft/world/World;)Ljava/util/List;",
		at = @At("RETURN"), cancellable = true)
	private void fabisafio$todasCerradas(CallbackInfoReturnable<List<RecipeEntry<?>>> cir) {
		List<RecipeEntry<?>> l = cir.getReturnValue();
		if (l != null && !l.isEmpty()) {
			cir.setReturnValue(l.stream().filter(e -> !Guia.bloqueada(e.id())).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new)));
		}
	}

	@Inject(method = "values()Ljava/util/Collection;", at = @At("RETURN"), cancellable = true)
	private void fabisafio$sinGuia(CallbackInfoReturnable<Collection<RecipeEntry<?>>> cir) {
		cir.setReturnValue(ocultar(cir.getReturnValue()));
	}

	@Inject(method = "sortedValues()Ljava/util/Collection;", at = @At("RETURN"), cancellable = true)
	private void fabisafio$sinGuiaOrdenadas(CallbackInfoReturnable<Collection<RecipeEntry<?>>> cir) {
		cir.setReturnValue(ocultar(cir.getReturnValue()));
	}

	private static Collection<RecipeEntry<?>> ocultar(Collection<RecipeEntry<?>> todas) {
		return todas == null ? null : todas.stream().filter(e -> !Guia.esVanillaOculta(e.id())).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
	}
}
