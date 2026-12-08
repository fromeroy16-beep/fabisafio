package fabisafio.mercado;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mercado negro de Fabisafío: latas, bebidas, tragos, hierba cultivable y su traficante. Todo apagado hasta usar /mercado. */
public class Mercado implements ModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("fabisafio_mercado");
	public static final String ID = "fabisafio_mercado";
	public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
	public static Block PLANTA;

	@Override
	public void onInitialize() {
		Config.cargar();
		PLANTA = Registry.register(Registries.BLOCK, Identifier.of(ID, "planta_hierba"), new HierbaCultivo(AbstractBlock.Settings.copy(Blocks.WHEAT)));
		for (Catalogo.Def d : Catalogo.LISTA) {
			Item.Settings s = new Item.Settings().maxCount(d.apila());
			Item item;
			switch (d.tipo()) {
				case HIERBA -> {
					s.food(new FoodComponent.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build());
					item = new HierbaItem(PLANTA, s, d);
				}
				case ARMADO -> item = new ArmadoItem(s, d);
				default -> item = new BebidaItem(s, d);
			}
			ITEMS.put(d.id(), Registry.register(Registries.ITEM, Identifier.of(ID, d.id()), item));
		}
		ServerTickEvents.END_SERVER_TICK.register(Alcohol::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((e, fuente) -> {
			if (e instanceof ServerPlayerEntity p) {
				Alcohol.olvidar(p);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> Alcohol.alSalir(h.player));
		Traficante.registrar();
		Comandos.registrar();
		LOG.info("Mercado negro cargado: bebidas {}, hierba {}. Usa /mercado para encenderlos.", Config.bebidas ? "encendidas" : "apagadas", Config.hierba ? "encendida" : "apagada");
	}
}
