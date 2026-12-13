package fabisafio.casa;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Casa rodante de los roleplayers (una sola, compartida): rueda y vuela como la limusina, se camina en el techo y
 * la puerta lleva a un interior vacío (17x8x31) en una dimensión aparte. /casa la trae; /casa salir te saca del interior.
 */
public class CasaRodante implements ModInitializer {
	public static final String ID_MOD = "fabisafio_casa";

	public static final EntityType<CasaRodanteEntity> TIPO = Registry.register(Registries.ENTITY_TYPE,
		Identifier.of(ID_MOD, "casa_rodante"),
		EntityType.Builder.<CasaRodanteEntity>create(CasaRodanteEntity::new, SpawnGroup.MISC)
			.dimensions(3.0f, 3.45f).maxTrackingRange(10).trackingTickInterval(2).build("casa_rodante"));

	public static final Item ITEM = Registry.register(Registries.ITEM, Identifier.of(ID_MOD, "casa_rodante"),
		new CasaItem(new Item.Settings().maxCount(1)));

	@Override
	public void onInitialize() {
		Interior.registrar();
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> d.register(CommandManager.literal("casa")
			.requires(f -> f.getPlayer() != null && Permisos.puede(f.getPlayer()))
			.executes(c -> dar(c.getSource()))
			.then(CommandManager.literal("salir").executes(c -> salir(c.getSource())))));
	}

	/** Te da la casa rodante (una sola para todos, con el mismo interior). Si estaba puesta y vacía, se guarda. */
	private static int dar(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		if (p == null) {
			return 0;
		}
		CasasDatos d = CasasDatos.get(f.getServer());
		java.util.UUID id = d.casaDe(p.getUuid());
		CasaRodanteEntity puesta = Choques.buscar(f.getServer(), id);
		if (puesta != null) {
			if (puesta.hasPassengers()) {
				p.sendMessage(Text.literal("La casa rodante está en uso"), true);
				return 0;
			}
			puesta.discard();
		}
		ItemStack s = CasaItem.con(id);
		if (!p.giveItemStack(s)) {
			p.dropItem(s, false);
		}
		p.sendMessage(Text.literal("Casa rodante en tu inventario"), true);
		return 1;
	}

	private static int salir(ServerCommandSource f) {
		ServerPlayerEntity p = f.getPlayer();
		if (p == null || !p.getWorld().getRegistryKey().equals(Interior.MUNDO)) {
			return 0;
		}
		Interior.salir(p);
		return 1;
	}
}
