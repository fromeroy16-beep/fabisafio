package fabisafio.pool;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** La mesa de pool: bloque de 4x2, ítem, sonidos y los paquetes que recibe el servidor. */
public final class Pool {
	public static final Identifier ID = Identifier.of("fabisafio", "pool_mesa");
	public static final PoolBloque BLOQUE = new PoolBloque(AbstractBlock.Settings.create()
		.mapColor(MapColor.GREEN)
		.strength(-1.0F, 3600000.0F)
		.sounds(BlockSoundGroup.WOOD)
		.nonOpaque()
		.pistonBehavior(PistonBehavior.BLOCK));
	public static final Item ITEM = new PoolItem(BLOQUE, new Item.Settings());
	public static BlockEntityType<PoolBE> BE;
	public static final SoundEvent SONIDO_BOLA = SoundEvent.of(Identifier.of("fabisafio", "pool.bola"));
	public static final SoundEvent SONIDO_BANDA = SoundEvent.of(Identifier.of("fabisafio", "pool.banda"));
	public static final SoundEvent SONIDO_TRONERA = SoundEvent.of(Identifier.of("fabisafio", "pool.tronera"));
	public static final SoundEvent SONIDO_TACO = SoundEvent.of(Identifier.of("fabisafio", "pool.taco"));

	private Pool() {
	}

	public static void registrar() {
		Registry.register(Registries.BLOCK, ID, BLOQUE);
		Registry.register(Registries.ITEM, ID, ITEM);
		BE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID, BlockEntityType.Builder.create(PoolBE::new, BLOQUE).build(null));
		for (SoundEvent s : new SoundEvent[] {SONIDO_BOLA, SONIDO_BANDA, SONIDO_TRONERA, SONIDO_TACO}) {
			Registry.register(Registries.SOUND_EVENT, s.getId(), s);
		}
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(ITEM));
		PoolRed.registrarTipos();
		ServerPlayNetworking.registerGlobalReceiver(PoolRed.AccionC2S.ID, (m, ctx) -> {
			ServerPlayerEntity p = ctx.player();
			if (p.getServerWorld().getBlockEntity(m.pos()) instanceof PoolBE be) {
				be.accion(p, m.accion());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(PoolRed.TiroC2S.ID, (m, ctx) -> {
			ServerPlayerEntity p = ctx.player();
			if (p.getServerWorld().getBlockEntity(m.pos()) instanceof PoolBE be) {
				be.tiro(p, m.aim(), m.fuerza());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> PoolBE.alDesconectar(h.player.getUuid()));
	}
}
