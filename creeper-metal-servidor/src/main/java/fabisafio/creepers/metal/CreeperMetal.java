package fabisafio.creepers.metal;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

/** Creeper metálico: al explotar apaga tu armadura unos segundos y te frena. */
public class CreeperMetal implements ModInitializer {
	public static final Identifier ID = Identifier.of("fabisafio_creepers", "metal_creeper");
	public static EntityType<MetalCreeperEntity> TIPO;
	public static Item HUEVO;

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(ArmaduraPayload.ID, ArmaduraPayload.CODEC);
		TIPO = Registry.register(Registries.ENTITY_TYPE, ID,
			EntityType.Builder.create(MetalCreeperEntity::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8).build(ID.toString()));
		FabricDefaultAttributeRegistry.register(TIPO, MetalCreeperEntity.atributos());
		SpawnRestriction.register(TIPO, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
		BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, TIPO, 5, 1, 1);
		HUEVO = Registry.register(Registries.ITEM, Identifier.of("fabisafio_creepers", "metal_creeper_spawn_egg"),
			new SpawnEggItem(TIPO, 0x8D949B, 0xD8452C, new Item.Settings()));
		ArmaduraApagada.registrar();
	}
}
