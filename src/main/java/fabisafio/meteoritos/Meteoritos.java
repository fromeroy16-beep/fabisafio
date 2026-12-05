package fabisafio.meteoritos;

import com.mojang.brigadier.CommandDispatcher;
import fabisafio.bunker.MomentoBunker;
import fabisafio.red.PenisS2C;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Rarity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Los Meteoritos del Momento Peñis: el cielo se pone rojo y los roleplayers hacen caer meteoritos a mano con el
 * Palo de los meteoritos (clic derecho, cae donde miran). No hay caídas programadas.
 */
public final class Meteoritos {
	public static final Identifier ID = Identifier.of("fabisafio", "meteorito");
	public static EntityType<MeteoritoEntity> METEORITO;
	public static final Identifier ID_PALO = Identifier.of("fabisafio", "palo_meteorito");
	public static Item PALO;

	private static boolean cielo;
	private static long tick;
	private static long desde;

	private Meteoritos() {
	}

	public static void registrar() {
		METEORITO = Registry.register(Registries.ENTITY_TYPE, ID, FabricEntityTypeBuilder.<MeteoritoEntity>create(SpawnGroup.MISC, MeteoritoEntity::new)
			.dimensions(EntityDimensions.fixed(2.0F, 2.0F)).trackRangeChunks(28).trackedUpdateRate(1).forceTrackedVelocityUpdates(true)
			.fireImmune().disableSaving().build());
		PALO = Registry.register(Registries.ITEM, ID_PALO, new PaloMeteorito(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof()));
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(e -> e.add(PALO));
	}

	/** Lo que solo hace falta en el servidor: el tiempo, los cráteres y el comando. */
	public static void iniciar() {
		ServerTickEvents.END_SERVER_TICK.register(Meteoritos::alTick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> alApagar());
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	public static boolean enMarcha() {
		return cielo;
	}

	/** El cielo rojo para todos. */
	public static void empezar(MinecraftServer server) {
		if (!cielo) {
			cielo = true;
			desde = tick;
			todos(server, new PenisS2C("meteoritos", 0));
		}
	}

	public static void terminar(MinecraftServer server) {
		for (ServerWorld n : server.getWorlds()) {
			List<Entity> lista = new ArrayList<>();
			for (Entity e : n.iterateEntities()) {
				if (e instanceof MeteoritoEntity) {
					lista.add(e);
				}
			}
			for (Entity e : lista) {
				e.discard();
			}
		}
		if (cielo) {
			cielo = false;
			todos(server, new PenisS2C("meteoritos", -1));
		}
		Crater.limpiar();
	}

	public static void alEntrar(ServerPlayerEntity p) {
		if (cielo) {
			ServerPlayNetworking.send(p, new PenisS2C("meteoritos", (int) Math.max(0L, (tick - desde) / 20L)));
		}
	}

	private static void alApagar() {
		cielo = false;
		Crater.limpiar();
	}

	private static void todos(MinecraftServer server, PenisS2C p) {
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, p);
		}
	}

	private static void alTick(MinecraftServer server) {
		tick++;
		Crater.avanzar();
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("meteoritos").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("palo").executes(ctx -> {
				ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
				ItemStack palo = new ItemStack(PALO);
				if (!p.getInventory().insertStack(palo)) {
					p.dropItem(palo, false);
				}
				ctx.getSource().sendFeedback(() -> Text.literal("Palo de los meteoritos: clic derecho para hacer caer un meteorito donde miras."), false);
				return 1;
			}))
			.then(CommandManager.literal("meteorito").executes(ctx -> {
				ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
				MeteoritoEntity.lanzar(p.getServerWorld(), MeteoritoEntity.dondeMira(p), p.getRandom(), p.getPos());
				ctx.getSource().sendFeedback(() -> Text.literal("Cae un meteorito donde miras."), false);
				return 1;
			}))
			.then(CommandManager.literal("detener").executes(ctx -> {
				terminar(ctx.getSource().getServer());
				ctx.getSource().sendFeedback(() -> Text.literal("Meteoritos detenidos."), true);
				return 1;
			})));
	}
}
