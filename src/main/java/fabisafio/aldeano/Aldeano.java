package fabisafio.aldeano;

import fabisafio.red.AldeanoDatosS2C;
import fabisafio.red.AldeanoGuardarC2S;
import fabisafio.red.AldeanoPedirC2S;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** El Aldeano Fabisafío: bloque dormido, Llave de Cobre, entidad que comercia con fabitas y los tratos que editan los operadores. */
public final class Aldeano {
	public static final Identifier ID = Identifier.of("fabisafio", "aldeano_fabisafio");
	public static final Identifier ID_LLAVE = Identifier.of("fabisafio", "llave_cobre");
	public static final AldeanoBloque BLOQUE = new AldeanoBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GRAY)
		.strength(1.5F, 3600000.0F)
		.sounds(BlockSoundGroup.METAL)
		.nonOpaque()
		.pistonBehavior(PistonBehavior.BLOCK));
	public static final Item ITEM = new BlockItem(BLOQUE, new Item.Settings());
	public static final Item LLAVE = new Item(new Item.Settings());
	public static BlockEntityType<AldeanoBE> BE;
	public static EntityType<AldeanoEntity> ENTIDAD;
	public static final SoundEvent SONIDO_ACTIVAR = SoundEvent.of(Identifier.of("fabisafio", "aldeano_fabisafio.activar"));
	public static final SoundEvent SONIDO_VOZ = SoundEvent.of(Identifier.of("fabisafio", "aldeano_fabisafio.voz"));

	private Aldeano() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		Registry.register(Registries.ITEM, ID_LLAVE, LLAVE);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID, BlockEntityType.Builder.create(AldeanoBE::new, BLOQUE).build(null));
		ENTIDAD = Registry.register(Registries.ENTITY_TYPE, ID,
			EntityType.Builder.<AldeanoEntity>create(AldeanoEntity::new, SpawnGroup.MISC).dimensions(0.7F, 1.75F).eyeHeight(1.45F).maxTrackingRange(10).build(ID.toString()));
		FabricDefaultAttributeRegistry.register(ENTIDAD, AldeanoEntity.atributos());
		Registry.register(Registries.SOUND_EVENT, SONIDO_ACTIVAR.getId(), SONIDO_ACTIVAR);
		Registry.register(Registries.SOUND_EVENT, SONIDO_VOZ.getId(), SONIDO_VOZ);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> {
			e.add(ITEM);
			e.add(LLAVE);
		});
		AldeanoRed.registrarTipos();
		ServerPlayNetworking.registerGlobalReceiver(AldeanoRed.AccionC2S.ID, (m, ctx) -> {
			ServerPlayerEntity p = ctx.player();
			Entity e = p.getServerWorld().getEntityById(m.entidad());
			if (e instanceof AldeanoEntity a) {
				a.accion(p, m.accion());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(AldeanoPedirC2S.ID, (m, ctx) -> enviarPanel(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(AldeanoGuardarC2S.ID, (m, ctx) -> guardarPanel(ctx.player(), m.json()));
	}

	/** Los tratos solo salen hacia operadores con el panel. */
	private static void enviarPanel(ServerPlayerEntity p) {
		if (p.hasPermissionLevel(2) && ServerPlayNetworking.canSend(p, AldeanoDatosS2C.ID)) {
			ServerPlayNetworking.send(p, new AldeanoDatosS2C(ArchivoAldeano.get().aJson()));
		}
	}

	private static void guardarPanel(ServerPlayerEntity p, String json) {
		if (!p.hasPermissionLevel(2)) {
			return;
		}
		ConfigAldeano c = ConfigAldeano.desdeJson(json);
		if (c != null) {
			ArchivoAldeano.guardar(c);
			enviarPanel(p);
		}
	}
}
