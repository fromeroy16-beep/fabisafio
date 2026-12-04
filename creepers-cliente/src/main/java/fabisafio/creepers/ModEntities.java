package fabisafio.creepers;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * Registra lo mismo que el servidor (mismos nombres, tamaños y huevos) para que el
 * cliente pueda entrar. Aquí no hay aparición ni lógica: eso vive en el servidor. Los huevos no se muestran en la pestaña
 * de creativo (así no se ve qué creepers existen); se obtienen con /give.
 */
public class ModEntities {
	public static final Identifier NUCLEAR_ID = Identifier.of("fabisafio_creepers", "nuclear_creeper");
	public static EntityType<NuclearCreeperEntity> NUCLEAR;
	public static Item NUCLEAR_HUEVO;
	public static final Identifier RAIZ_ID = Identifier.of("fabisafio_creepers", "root_creeper");
	public static EntityType<RootCreeperEntity> RAIZ;
	public static Item RAIZ_HUEVO;
	public static final Identifier PASTEL_ID = Identifier.of("fabisafio_creepers", "pastel_creeper");
	public static EntityType<PastelCreeperEntity> PASTEL;
	public static Item PASTEL_HUEVO;
	public static final Identifier MATRIOSKA_ID = Identifier.of("fabisafio_creepers", "matrioska_creeper");
	public static EntityType<MatrioskaCreeperEntity> MATRIOSKA;
	public static Item MATRIOSKA_HUEVO;
	public static final Identifier RESORTE_ID = Identifier.of("fabisafio_creepers", "resorte_creeper");
	public static EntityType<ResorteCreeperEntity> RESORTE;
	public static Item RESORTE_HUEVO;
	public static final Identifier DRON_ID = Identifier.of("fabisafio_creepers", "dron_creeper");
	public static EntityType<CreeperDronEntity> DRON;
	public static Item DRON_HUEVO;
	public static final Identifier TELARANA_ID = Identifier.of("fabisafio_creepers", "telarana_creeper");
	public static EntityType<TelaranaCreeperEntity> TELARANA;
	public static Item TELARANA_HUEVO;
	public static final Identifier RACIMO_ID = Identifier.of("fabisafio_creepers", "racimo_creeper");
	public static EntityType<RacimoCreeperEntity> RACIMO;
	public static Item RACIMO_HUEVO;

	private static Item huevo(String nombre, EntityType<? extends net.minecraft.entity.mob.MobEntity> tipo, int color1, int color2) {
		return Registry.register(
			Registries.ITEM,
			Identifier.of("fabisafio_creepers", nombre + "_spawn_egg"),
			new SpawnEggItem(tipo, color1, color2, new Item.Settings())
		);
	}

	/**
	 * Los huevos no salen en la pestaña de huevos de los jugadores (así no se ve qué criaturas existen); solo los ven los operadores
	 * (o quien tenga activada la pestaña de operador), para ponerlos sin escribir /give.
	 */
	private static void huevosParaOperadores() {
		net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(net.minecraft.item.ItemGroups.SPAWN_EGGS).register(entries -> {
			net.minecraft.client.network.ClientPlayerEntity jugador = net.minecraft.client.MinecraftClient.getInstance().player;
			if (!entries.shouldShowOpRestrictedItems() && (jugador == null || !jugador.hasPermissionLevel(2))) {
				return;
			}
			Item[] todos = {NUCLEAR_HUEVO, RAIZ_HUEVO, PASTEL_HUEVO, MATRIOSKA_HUEVO, RESORTE_HUEVO, DRON_HUEVO, TELARANA_HUEVO, RACIMO_HUEVO};
			for (Item h : todos) {
				if (h != null) {
					entries.add(h);
				}
			}
		});
	}

	public static void init() {
		NUCLEAR = Registry.register(Registries.ENTITY_TYPE, NUCLEAR_ID,
			EntityType.Builder.create(NuclearCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.9F, 1.5F).maxTrackingRange(10).build(NUCLEAR_ID.toString()));
		FabricDefaultAttributeRegistry.register(NUCLEAR, NuclearCreeperEntity.atributos());
		NUCLEAR_HUEVO = huevo("nuclear_creeper", NUCLEAR, 15912751, 11740714);

		RAIZ = Registry.register(Registries.ENTITY_TYPE, RAIZ_ID,
			EntityType.Builder.create(RootCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.55F, 0.8F).maxTrackingRange(8).build(RAIZ_ID.toString()));
		FabricDefaultAttributeRegistry.register(RAIZ, RootCreeperEntity.atributos());
		RAIZ_HUEVO = huevo("root_creeper", RAIZ, 6068790, 14970804);

		PASTEL = Registry.register(Registries.ENTITY_TYPE, PASTEL_ID,
			EntityType.Builder.create(PastelCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8).build(PASTEL_ID.toString()));
		FabricDefaultAttributeRegistry.register(PASTEL, PastelCreeperEntity.atributos());
		PASTEL_HUEVO = huevo("pastel_creeper", PASTEL, 16774886, 13702701);

		MATRIOSKA = Registry.register(Registries.ENTITY_TYPE, MATRIOSKA_ID,
			EntityType.Builder.create(MatrioskaCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8).build(MATRIOSKA_ID.toString()));
		FabricDefaultAttributeRegistry.register(MATRIOSKA, MatrioskaCreeperEntity.atributos());
		MATRIOSKA_HUEVO = huevo("matrioska_creeper", MATRIOSKA, 13115439, 15906891);

		RESORTE = Registry.register(Registries.ENTITY_TYPE, RESORTE_ID,
			EntityType.Builder.create(ResorteCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.65F).maxTrackingRange(8).build(RESORTE_ID.toString()));
		FabricDefaultAttributeRegistry.register(RESORTE, ResorteCreeperEntity.atributos());
		RESORTE_HUEVO = huevo("resorte_creeper", RESORTE, 4890686, 15909424);

		DRON = Registry.register(Registries.ENTITY_TYPE, DRON_ID,
			EntityType.Builder.create(CreeperDronEntity::new, SpawnGroup.MONSTER).dimensions(1.0F, 1.0F).maxTrackingRange(8).build(DRON_ID.toString()));
		FabricDefaultAttributeRegistry.register(DRON, CreeperDronEntity.atributos());
		DRON_HUEVO = huevo("dron_creeper", DRON, 4890686, 2369584);

		TELARANA = Registry.register(Registries.ENTITY_TYPE, TELARANA_ID,
			EntityType.Builder.create(TelaranaCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8).build(TELARANA_ID.toString()));
		FabricDefaultAttributeRegistry.register(TELARANA, TelaranaCreeperEntity.atributos());
		TELARANA_HUEVO = huevo("telarana_creeper", TELARANA, 11909567, 2500654);

		RACIMO = Registry.register(Registries.ENTITY_TYPE, RACIMO_ID,
			EntityType.Builder.create(RacimoCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8).build(RACIMO_ID.toString()));
		FabricDefaultAttributeRegistry.register(RACIMO, RacimoCreeperEntity.atributos());
		RACIMO_HUEVO = huevo("racimo_creeper", RACIMO, 6063158, 15764012);

		huevosParaOperadores();
	}
}
