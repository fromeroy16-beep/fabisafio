package fabisafio.creepers.metal;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Registra lo mismo que el servidor (mismo nombre, tamaño y huevo) para que el cliente pueda entrar. Sin lógica. */
public class CreeperMetalVista implements ModInitializer {
	public static final Identifier ID = Identifier.of("fabisafio_creepers", "metal_creeper");
	public static EntityType<MetalCreeperEntity> TIPO;
	public static Item HUEVO;

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(ArmaduraPayload.ID, ArmaduraPayload.CODEC);
		TIPO = Registry.register(Registries.ENTITY_TYPE, ID,
			EntityType.Builder.create(MetalCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8).build(ID.toString()));
		FabricDefaultAttributeRegistry.register(TIPO, MetalCreeperEntity.atributos());
		HUEVO = Registry.register(Registries.ITEM, Identifier.of("fabisafio_creepers", "metal_creeper_spawn_egg"),
			new SpawnEggItem(TIPO, 0x8D949B, 0xD8452C, new Item.Settings()));
		// el huevo solo lo ven los operadores en la pestaña de huevos
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> {
			ClientPlayerEntity jugador = MinecraftClient.getInstance().player;
			if (!entries.shouldShowOpRestrictedItems() && (jugador == null || !jugador.hasPermissionLevel(2))) {
				return;
			}
			entries.add(HUEVO);
		});
	}
}
