package fabisafio.mercado.vista;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Registra lo mismo que el servidor (mismos nombres y mismos tamaños de pila) para que el cliente pueda entrar; no hace nada más. */
public class MercadoVista implements ModInitializer {
	public static final String ID = "fabisafio_mercado";
	public static Block planta;

	/** nombre, tamaño de pila, tipo (L bebida, H hierba, A armado) */
	private static final Object[][] OBJETOS = {
		{"lata_gol", 1, 'L'}, {"lata_bufalo", 1, 'L'}, {"lata_bestia", 1, 'L'}, {"lata_trueno", 1, 'L'}, {"lata_colmillo", 1, 'L'},
		{"soda_negra", 16, 'L'}, {"soda_blanca", 16, 'L'},
		{"botella_ron", 16, 'L'}, {"botella_vodka", 16, 'L'}, {"botella_whisky", 16, 'L'}, {"botella_pisco", 16, 'L'},
		{"trago_piscola", 8, 'L'}, {"trago_pisco_sour", 8, 'L'}, {"trago_chilcano", 8, 'L'}, {"trago_terremoto", 8, 'L'},
		{"trago_cubata", 8, 'L'}, {"trago_mojito", 8, 'L'}, {"trago_pina_colada", 8, 'L'}, {"trago_daiquiri", 8, 'L'},
		{"trago_whisky_sour", 8, 'L'}, {"trago_old_fashioned", 8, 'L'}, {"trago_whisky_negro", 8, 'L'}, {"trago_mula", 8, 'L'},
		{"trago_bloody_mary", 8, 'L'}, {"trago_fantasma", 8, 'L'}, {"trago_amanecer", 8, 'L'}, {"trago_tormenta", 8, 'L'},
		{"trago_remedio", 8, 'L'},
		{"hierba", 16, 'H'}, {"armado", 16, 'A'}
	};

	@Override
	public void onInitialize() {
		planta = Registry.register(Registries.BLOCK, Identifier.of(ID, "planta_hierba"), new CultivoVista(AbstractBlock.Settings.copy(Blocks.WHEAT)));
		java.util.List<Item> todos = new java.util.ArrayList<>();
		for (Object[] o : OBJETOS) {
			Item.Settings s = new Item.Settings().maxCount((Integer) o[1]);
			char t = (Character) o[2];
			Item item;
			if (t == 'H') {
				s.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build());
				item = new HierbaVista(planta, s);
			} else if (t == 'A') {
				item = new ArmadoVista(s);
			} else {
				item = new BebidaVista(s);
			}
			todos.add(Registry.register(Registries.ITEM, Identifier.of(ID, (String) o[0]), item));
		}
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> todos.forEach(e::add));
	}
}
