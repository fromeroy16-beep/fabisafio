package fabisafio.guia;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.SpecialRecipeSerializer;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** Igual que la del servidor, para que el cliente reconozca la receta comodín; aquí nunca fabrica nada. */
public class RecetaGuia extends SpecialCraftingRecipe {
	private static RecipeSerializer<RecetaGuia> serializador;

	public static void registrar() {
		serializador = Registry.register(Registries.RECIPE_SERIALIZER, Identifier.of("fabisafio", "receta_guia"),
			new SpecialRecipeSerializer<>(RecetaGuia::new));
	}

	public RecetaGuia(CraftingRecipeCategory categoria) {
		super(categoria);
	}

	@Override
	public boolean matches(CraftingRecipeInput mesa, World mundo) {
		return false;
	}

	@Override
	public ItemStack craft(CraftingRecipeInput mesa, RegistryWrapper.WrapperLookup registros) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean fits(int ancho, int alto) {
		return ancho >= 2 && alto >= 2;
	}

	@Override
	public RecipeSerializer<? extends Recipe<CraftingRecipeInput>> getSerializer() {
		return serializador;
	}
}
