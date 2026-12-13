package fabisafio.mobs;

import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.command.argument.RegistryEntryReferenceArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

/**
 * Apagar la aparición natural de un mob cualquiera (vanilla o de mods): /aparicion apagar zombie, /aparicion encender zombie,
 * /aparicion lista. Solo corta lo que nace solo (natural, al generar el mundo, estructuras, patrullas y refuerzos); los
 * spawners, huevos, /summon y lo que manda el panel siguen funcionando. Los que ya andan por el mundo se quedan.
 */
public final class SinAparicion extends PersistentState {
	private static final PersistentState.Type<SinAparicion> TIPO = new PersistentState.Type<>(SinAparicion::new, SinAparicion::leer, null);
	private static final Set<SpawnReason> NATURALES = Set.of(SpawnReason.NATURAL, SpawnReason.CHUNK_GENERATION, SpawnReason.STRUCTURE,
		SpawnReason.PATROL, SpawnReason.REINFORCEMENT, SpawnReason.JOCKEY);
	private static volatile Set<String> apagados = Set.of();

	private final Set<String> lista = new LinkedHashSet<>();

	public static void registrar() {
		ServerWorldEvents.LOAD.register((s, w) -> {
			if (w.getRegistryKey() == World.OVERWORLD) {
				cargar(s);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> apagados = Set.of());
		CommandRegistrationCallback.EVENT.register((d, acceso, entorno) -> d.register(CommandManager.literal("aparicion")
			.requires(f -> f.hasPermissionLevel(2))
			.then(CommandManager.literal("apagar")
				.then(CommandManager.argument("mob", RegistryEntryReferenceArgumentType.registryEntry(acceso, RegistryKeys.ENTITY_TYPE))
					.executes(c -> cambiar(c.getSource(), RegistryEntryReferenceArgumentType.getSummonableEntityType(c, "mob"), true))))
			.then(CommandManager.literal("encender")
				.then(CommandManager.argument("mob", RegistryEntryReferenceArgumentType.registryEntry(acceso, RegistryKeys.ENTITY_TYPE))
					.executes(c -> cambiar(c.getSource(), RegistryEntryReferenceArgumentType.getSummonableEntityType(c, "mob"), false))))
			.then(CommandManager.literal("lista").executes(c -> lista(c.getSource())))));
	}

	private static int cambiar(ServerCommandSource f, RegistryEntry.Reference<EntityType<?>> tipo, boolean apagar) {
		String id = tipo.registryKey().getValue().toString();
		SinAparicion d = get(f.getServer());
		boolean cambio = apagar ? d.lista.add(id) : d.lista.remove(id);
		if (cambio) {
			d.markDirty();
			apagados = Set.copyOf(d.lista);
		}
		Text nombre = tipo.value().getName();
		f.sendFeedback(() -> Text.empty().append(nombre).append(apagar ? ": aparición natural apagada" : ": aparición natural encendida"), false);
		return 1;
	}

	private static int lista(ServerCommandSource f) {
		if (apagados.isEmpty()) {
			f.sendFeedback(() -> Text.literal("Todos aparecen normal"), false);
			return 0;
		}
		f.sendFeedback(() -> Text.literal("Apagados: " + String.join(", ", apagados)), false);
		return apagados.size();
	}

	/** MobEntity.initialize: true si este mob nació solo y su aparición natural está apagada. */
	public static boolean bloquea(MobEntity m, SpawnReason motivo) {
		Set<String> a = apagados;
		return !a.isEmpty() && NATURALES.contains(motivo) && a.contains(Registries.ENTITY_TYPE.getId(m.getType()).toString());
	}

	private static SinAparicion get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(TIPO, "fabisafio_sin_aparicion");
	}

	private static void cargar(MinecraftServer server) {
		apagados = Set.copyOf(get(server).lista);
	}

	private static SinAparicion leer(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		SinAparicion s = new SinAparicion();
		NbtList a = nbt.getList("Apagados", NbtElement.STRING_TYPE);
		for (int i = 0; i < a.size(); i++) {
			s.lista.add(a.getString(i));
		}
		return s;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup l) {
		NbtList a = new NbtList();
		for (String id : lista) {
			a.add(NbtString.of(id));
		}
		nbt.put("Apagados", a);
		return nbt;
	}
}
