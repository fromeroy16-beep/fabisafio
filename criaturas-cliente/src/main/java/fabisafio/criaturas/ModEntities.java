package fabisafio.criaturas;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * Registra lo mismo que el servidor (mismos nombres, tamaños y huevos) para que el cliente pueda entrar.
 * Aquí no hay aparición ni lógica: eso vive en el servidor. Los huevos no se muestran en la pestaña de creativo
 * (así no se ve qué criaturas existen); se obtienen con /give.
 */
public class ModEntities {
	public static final Identifier SALTARINA_ID = Identifier.of("fabisafio_criaturas", "saltarina");
	public static EntityType<SaltarinaEntity> SALTARINA;
	public static Item SALTARINA_HUEVO;
	public static final Identifier ESCORPION_ID = Identifier.of("fabisafio_criaturas", "escorpion");
	public static EntityType<EscorpionEntity> ESCORPION;
	public static Item ESCORPION_HUEVO;
	public static final Identifier ESCARABAJO_ID = Identifier.of("fabisafio_criaturas", "escarabajo");
	public static EntityType<EscarabajoEntity> ESCARABAJO;
	public static Item ESCARABAJO_HUEVO;
	public static final Identifier CIEMPIES_ID = Identifier.of("fabisafio_criaturas", "ciempies");
	public static EntityType<CiempiesEntity> CIEMPIES;
	public static Item CIEMPIES_HUEVO;
	public static final Identifier MEDUSA_ID = Identifier.of("fabisafio_criaturas", "medusa");
	public static EntityType<MedusaEntity> MEDUSA;
	public static Item MEDUSA_HUEVO;
	public static final Identifier LANZAHUESOS_ID = Identifier.of("fabisafio_criaturas", "lanzahuesos");
	public static EntityType<LanzahuesosEntity> LANZAHUESOS;
	public static Item LANZAHUESOS_HUEVO;
	public static final Identifier HUESO_ID = Identifier.of("fabisafio_criaturas", "hueso");
	public static EntityType<HuesoEntity> HUESO;
	public static final Identifier FANTASMA_ID = Identifier.of("fabisafio_criaturas", "fantasma");
	public static EntityType<FantasmaEntity> FANTASMA;
	public static Item FANTASMA_HUEVO;
	public static final Identifier FLASHBANG_ID = Identifier.of("fabisafio_criaturas", "flashbang");
	public static EntityType<FlashbangEntity> FLASHBANG;
	public static Item FLASHBANG_HUEVO;
	public static final Identifier ENCADENADO_ID = Identifier.of("fabisafio_criaturas", "encadenado");
	public static EntityType<EncadenadoEntity> ENCADENADO;
	public static Item ENCADENADO_HUEVO;

	private static Item huevo(String nombre, EntityType<? extends net.minecraft.entity.mob.MobEntity> tipo, int color1, int color2) {
		return Registry.register(
			Registries.ITEM,
			Identifier.of("fabisafio_criaturas", nombre + "_spawn_egg"),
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
			Item[] todos = {SALTARINA_HUEVO, ESCORPION_HUEVO, ESCARABAJO_HUEVO, CIEMPIES_HUEVO, MEDUSA_HUEVO, LANZAHUESOS_HUEVO, FANTASMA_HUEVO, FLASHBANG_HUEVO, ENCADENADO_HUEVO};
			for (Item h : todos) {
				if (h != null) {
					entries.add(h);
				}
			}
		});
	}

	public static void init() {
		SALTARINA = Registry.register(Registries.ENTITY_TYPE, SALTARINA_ID,
			EntityType.Builder.create(SaltarinaEntity::new, SpawnGroup.MONSTER).dimensions(0.7F, 0.45F).maxTrackingRange(8).build(SALTARINA_ID.toString()));
		FabricDefaultAttributeRegistry.register(SALTARINA, SaltarinaEntity.atributos());
		SALTARINA_HUEVO = huevo("saltarina", SALTARINA, 7031344, 15259310);

		ESCORPION = Registry.register(Registries.ENTITY_TYPE, ESCORPION_ID,
			EntityType.Builder.create(EscorpionEntity::new, SpawnGroup.MONSTER).dimensions(0.9F, 0.6F).maxTrackingRange(8).build(ESCORPION_ID.toString()));
		FabricDefaultAttributeRegistry.register(ESCORPION, EscorpionEntity.atributos());
		ESCORPION_HUEVO = huevo("escorpion", ESCORPION, 13214824, 9062948);

		ESCARABAJO = Registry.register(Registries.ENTITY_TYPE, ESCARABAJO_ID,
			EntityType.Builder.create(EscarabajoEntity::new, SpawnGroup.MONSTER).dimensions(0.7F, 0.5F).maxTrackingRange(8).build(ESCARABAJO_ID.toString()));
		FabricDefaultAttributeRegistry.register(ESCARABAJO, EscarabajoEntity.atributos());
		ESCARABAJO_HUEVO = huevo("escarabajo", ESCARABAJO, 7354912, 12482118);

		CIEMPIES = Registry.register(Registries.ENTITY_TYPE, CIEMPIES_ID,
			EntityType.Builder.create(CiempiesEntity::new, SpawnGroup.MONSTER).dimensions(1.8F, 0.7F).maxTrackingRange(10).build(CIEMPIES_ID.toString()));
		FabricDefaultAttributeRegistry.register(CIEMPIES, CiempiesEntity.atributos());
		CIEMPIES_HUEVO = huevo("ciempies", CIEMPIES, 9057314, 14721088);

		MEDUSA = Registry.register(Registries.ENTITY_TYPE, MEDUSA_ID,
			EntityType.Builder.create(MedusaEntity::new, SpawnGroup.MONSTER).dimensions(1.5F, 1.0F).passengerAttachments(-0.925F).maxTrackingRange(10).build(MEDUSA_ID.toString()));
		FabricDefaultAttributeRegistry.register(MEDUSA, MedusaEntity.atributos());
		MEDUSA_HUEVO = huevo("medusa", MEDUSA, 8377584, 15771768);

		LANZAHUESOS = Registry.register(Registries.ENTITY_TYPE, LANZAHUESOS_ID,
			EntityType.Builder.create(LanzahuesosEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.99F).maxTrackingRange(8).build(LANZAHUESOS_ID.toString()));
		FabricDefaultAttributeRegistry.register(LANZAHUESOS, LanzahuesosEntity.atributos());
		LANZAHUESOS_HUEVO = huevo("lanzahuesos", LANZAHUESOS, 15261638, 8016432);

		HUESO = Registry.register(Registries.ENTITY_TYPE, HUESO_ID,
			EntityType.Builder.create(HuesoEntity::new, SpawnGroup.MISC).dimensions(0.25F, 0.25F).maxTrackingRange(4).trackingTickInterval(10).build(HUESO_ID.toString()));

		FANTASMA = Registry.register(Registries.ENTITY_TYPE, FANTASMA_ID,
			EntityType.Builder.create(FantasmaEntity::new, SpawnGroup.MONSTER).dimensions(1.0F, 2.5F).maxTrackingRange(10).build(FANTASMA_ID.toString()));
		FabricDefaultAttributeRegistry.register(FANTASMA, FantasmaEntity.atributos());
		FANTASMA_HUEVO = huevo("fantasma", FANTASMA, 14558256, 1180682);

		FLASHBANG = Registry.register(Registries.ENTITY_TYPE, FLASHBANG_ID,
			EntityType.Builder.create(FlashbangEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 2.45F).maxTrackingRange(10).build(FLASHBANG_ID.toString()));
		FabricDefaultAttributeRegistry.register(FLASHBANG, FlashbangEntity.atributos());
		FLASHBANG_HUEVO = huevo("flashbang", FLASHBANG, 1381647, 15658734);

		ENCADENADO = Registry.register(Registries.ENTITY_TYPE, ENCADENADO_ID,
			EntityType.Builder.create(EncadenadoEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 2.0F).maxTrackingRange(10).build(ENCADENADO_ID.toString()));
		FabricDefaultAttributeRegistry.register(ENCADENADO, EncadenadoEntity.atributos());
		ENCADENADO_HUEVO = huevo("encadenado", ENCADENADO, 9081502, 8006190);

		huevosParaOperadores();
	}
}
