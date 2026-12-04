package fabisafio.momento;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Maldiciones como la de la Luna: duran hasta que el primer jugador hace lo prohibido. Ese muere (ni el tótem lo salva), la
 * maldición se acaba y sale la ruleta verde diciendo que ya es seguro.
 */
public final class Maldiciones {
	/** muerte = mensaje de muerte; hizo y seguro = la ruleta verde ("El jugador X hizo, ahora ya es seguro seguro."). */
	private record Maldicion(String id, String muerte, String hizo, String seguro) {
	}

	private static final List<Maldicion> TODAS = List.of(
		new Maldicion(Momentos.LUNA, " miró la Luna maldita de Peñis", "ha mirado la luna", "volver a mirar la luna"),
		new Maldicion(Momentos.CAMA, " se acostó en una cama maldita de Peñis", "se acostó en una cama", "volver a usar las camas"),
		new Maldicion(Momentos.CHAT, " escribió en el chat maldito de Peñis", "escribió en el chat", "volver a escribir en el chat"),
		new Maldicion(Momentos.PALABRA, " dijo la palabra prohibida de Peñis", "dijo la palabra prohibida", "volver a decirla"),
		new Maldicion(Momentos.DIAMANTE, " picó un diamante maldito de Peñis", "picó un diamante", "volver a picar diamantes"),
		new Maldicion(Momentos.BLOQUE, " rompió el bloque maldito de Peñis", "rompió el bloque maldito", "volver a romperlo"),
		new Maldicion(Momentos.VACA, " mató una vaca maldita de Peñis", "mató una vaca", "volver a matar vacas"),
		new Maldicion(Momentos.AGACHADO, " se agachó bajo la maldición de Peñis", "se agachó", "volver a agacharse"),
		new Maldicion(Momentos.ARMADURA, " se quitó la armadura maldita de Peñis", "se quitó la armadura", "volver a quitársela"),
		new Maldicion(Momentos.PUERTA, " abrió una puerta maldita de Peñis", "abrió una puerta", "volver a abrir puertas"));

	private static Block bloque;
	private static String palabra = "";
	/** Agachado: cómo estaba cada uno el tick anterior (solo cuenta agacharse, no estar ya agachado al empezar). */
	private static final Map<UUID, Boolean> agachados = new HashMap<>();
	/** Armadura rota (no quitada) en este tick. */
	private static final Map<UUID, Long> rotas = new HashMap<>();
	/** Puertas cerradas en las que alguien hizo clic: al final del tick se ve si se abrió. */
	private static final List<Object[]> puertas = new ArrayList<>();
	private static long tick;

	private Maldiciones() {
	}

	public static void registrar() {
		EntitySleepEvents.START_SLEEPING.register((e, pos) -> {
			if (e instanceof ServerPlayerEntity p) {
				caer(p, Momentos.CAMA);
			}
		});
		ServerMessageEvents.CHAT_MESSAGE.register((msg, p, params) -> {
			boolean dijo = !palabra.isEmpty() && MomentoPenis.activo(Momentos.PALABRA)
				&& normalizar(msg.getContent().getString()).contains(palabra);
			if (!dijo && !MomentoPenis.activo(Momentos.CHAT) || p.getServer() == null) {
				return;
			}
			// después de que se vea el mensaje
			p.getServer().execute(() -> caer(p, dijo ? Momentos.PALABRA : Momentos.CHAT));
		});
		PlayerBlockBreakEvents.AFTER.register((w, jugador, pos, estado, be) -> {
			if (!(jugador instanceof ServerPlayerEntity p)) {
				return;
			}
			if (estado.isOf(Blocks.DIAMOND_ORE) || estado.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) {
				caer(p, Momentos.DIAMANTE);
			}
			if (bloque != null && estado.isOf(bloque)) {
				caer(p, Momentos.BLOQUE);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((e, fuente) -> {
			if (e instanceof CowEntity && fuente.getAttacker() instanceof ServerPlayerEntity p) {
				caer(p, Momentos.VACA);
			}
		});
		ServerEntityEvents.EQUIPMENT_CHANGE.register((e, slot, antes, ahora) -> {
			if (e instanceof ServerPlayerEntity p && slot.isArmorSlot() && antes.getItem() instanceof ArmorItem
				&& ahora.isEmpty() && MomentoPenis.activo(Momentos.ARMADURA)) {
				Long r = rotas.get(p.getUuid());
				if (r == null || tick - r > 2) {
					caer(p, Momentos.ARMADURA);
				}
			}
		});
		UseBlockCallback.EVENT.register((jugador, w, mano, golpe) -> {
			if (!w.isClient() && mano == Hand.MAIN_HAND && jugador instanceof ServerPlayerEntity p) {
				BlockPos pos = golpe.getBlockPos();
				BlockState s = w.getBlockState(pos);
				if (MomentoPenis.activo(Momentos.PUERTA) && s.getBlock() instanceof DoorBlock d && d.getBlockSetType().canOpenByHand()
					&& !s.get(DoorBlock.OPEN)) {
					puertas.add(new Object[] {p, w, pos});
				}
				// la cama maldita cae también al intentar acostarse de día (en el Overworld la cama sí deja acostarse de noche)
				if (MomentoPenis.activo(Momentos.CAMA) && s.getBlock() instanceof BedBlock && w.getRegistryKey() == World.OVERWORLD
					&& (!p.shouldCancelInteraction() || p.getMainHandStack().isEmpty() && p.getOffHandStack().isEmpty())
					&& p.getServer() != null) {
					p.getServer().execute(() -> caer(p, Momentos.CAMA));
				}
			}
			return ActionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(Maldiciones::tick);
	}

	/** La armadura se rompió (no se la quitó). */
	public static void rota(ServerPlayerEntity p) {
		rotas.put(p.getUuid(), tick);
	}

	private static void tick(MinecraftServer server) {
		tick++;
		if (!puertas.isEmpty()) {
			for (Object[] x : new ArrayList<>(puertas)) {
				BlockState s = ((ServerWorld) x[1]).getBlockState((BlockPos) x[2]);
				if (s.getBlock() instanceof DoorBlock && s.get(DoorBlock.OPEN)) {
					caer((ServerPlayerEntity) x[0], Momentos.PUERTA);
				}
			}
			puertas.clear();
		}
		if (MomentoPenis.activo(Momentos.AGACHADO)) {
			for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
				boolean ahora = p.isSneaking();
				Boolean antes = agachados.put(p.getUuid(), ahora);
				if (antes != null && !antes && ahora) {
					caer(p, Momentos.AGACHADO);
				}
			}
		} else if (!agachados.isEmpty()) {
			agachados.clear();
		}
		if (!rotas.isEmpty() && tick % 200L == 0L) {
			rotas.clear();
		}
	}

	/** Al empezar: el bloque y la palabra elegidos. */
	static void alEmpezar(List<String> momentos, Map<String, String> extra) {
		if (momentos.contains(Momentos.BLOQUE)) {
			Identifier i = Identifier.tryParse(extra.getOrDefault("bloque", ""));
			bloque = i != null && Registries.BLOCK.containsId(i) ? Registries.BLOCK.get(i) : null;
		}
		if (momentos.contains(Momentos.PALABRA)) {
			palabra = normalizar(extra.getOrDefault("palabra", ""));
		}
		if (momentos.contains(Momentos.AGACHADO)) {
			agachados.clear();
		}
	}

	static void limpiar() {
		bloque = null;
		palabra = "";
		agachados.clear();
		puertas.clear();
	}

	/** Sin tildes ni mayúsculas ("Peñis" = "penis" = "PEÑIS"). */
	public static String normalizar(String s) {
		String t = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return t.toLowerCase(Locale.ROOT).trim();
	}

	private static boolean vivo(ServerPlayerEntity p) {
		return p.isAlive() && !p.isSpectator() && !p.isCreative() && !p.getCommandTags().contains("fantasma");
	}

	/** Alguien hizo lo prohibido: si la maldición sigue, muere, se acaba y sale la ruleta verde. */
	static void caer(ServerPlayerEntity p, String id) {
		if (!MomentoPenis.activo(id) || !vivo(p)) {
			return;
		}
		for (Maldicion m : TODAS) {
			if (m.id().equals(id)) {
				MomentoPenis.maldito(p, id, m.muerte(), "El jugador " + p.getGameProfile().getName() + " " + m.hizo() + ", ahora ya es seguro "
					+ m.seguro() + ".");
				return;
			}
		}
	}
}
