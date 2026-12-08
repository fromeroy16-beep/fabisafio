package fabisafio.hermandad;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import fabisafio.Fabisafio;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Las hermandades: crear, invitar, aceptar, salir, expulsar y disolver (por comandos; el menú del prototipo viene en otra etapa). */
public final class Hermandades {
	private static final long VIGENCIA_MS = 120_000L;

	private record Invitacion(UUID hermandad, String de, long hasta) {
	}

	private static final Map<UUID, Invitacion> INVITACIONES = new HashMap<>();

	private Hermandades() {
	}

	public static void registrar() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			HermandadDatos d = HermandadDatos.get(server);
			String n = handler.player.getGameProfile().getName();
			if (!n.equals(d.nombres.put(handler.player.getUuid(), n))) {
				d.markDirty();
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> INVITACIONES.remove(handler.player.getUuid()));
	}

	public static Hermandad de(MinecraftServer server, UUID jugador) {
		return HermandadDatos.get(server).de(jugador);
	}

	// ---------- avisos ----------

	private static void ok(ServerCommandSource s, String t) {
		s.sendFeedback(() -> Text.literal(t).formatted(Formatting.GREEN), false);
	}

	private static int mal(ServerCommandSource s, String t) {
		s.sendError(Text.literal(t));
		return 0;
	}

	private static void aMiembros(MinecraftServer server, Hermandad h, String t, Formatting color) {
		for (UUID m : h.miembros.keySet()) {
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(m);
			if (p != null) {
				p.sendMessage(Text.literal("[" + h.nombre + "] " + t).formatted(color), false);
			}
		}
	}

	private static String nombreDe(HermandadDatos d, UUID id) {
		String n = d.nombres.get(id);
		return n == null ? id.toString().substring(0, 8) : n;
	}

	private static boolean nombreValido(String n) {
		return n.length() >= 3 && n.length() <= 16 && n.matches("[\\p{L}\\p{N} _-]+");
	}

	// ---------- acciones ----------

	private static int crear(ServerCommandSource s, String nombre) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		nombre = nombre.strip();
		HermandadDatos d = HermandadDatos.get(s.getServer());
		if (d.de(p.getUuid()) != null) {
			return mal(s, "Ya estás en una hermandad.");
		}
		if (!nombreValido(nombre)) {
			return mal(s, "Nombre de 3 a 16 letras o números.");
		}
		if (d.porNombre(nombre) != null) {
			return mal(s, "Ya existe una hermandad con ese nombre.");
		}
		Hermandad h = new Hermandad(UUID.randomUUID(), nombre, p.getUuid());
		h.miembros.put(p.getUuid(), Rango.MAESTRO);
		d.lista.add(h);
		d.nombres.put(p.getUuid(), p.getGameProfile().getName());
		d.markDirty();
		s.getServer().getPlayerManager().broadcast(
			Text.literal("¡La hermandad " + nombre + " ha sido fundada por " + p.getGameProfile().getName() + "!").formatted(Formatting.YELLOW), false);
		return 1;
	}

	private static int invitar(ServerCommandSource s, ServerPlayerEntity objetivo) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.de(p.getUuid());
		if (h == null || !h.gestiona(p.getUuid())) {
			return mal(s, "Solo el maestro de una hermandad puede invitar.");
		}
		if (d.de(objetivo.getUuid()) != null) {
			return mal(s, objetivo.getGameProfile().getName() + " ya está en una hermandad.");
		}
		if (h.miembros.size() >= Hermandad.MAX_MIEMBROS) {
			return mal(s, "La hermandad está llena.");
		}
		INVITACIONES.put(objetivo.getUuid(), new Invitacion(h.id, p.getGameProfile().getName(), System.currentTimeMillis() + VIGENCIA_MS));
		ok(s, "Invitación enviada a " + objetivo.getGameProfile().getName() + ".");
		objetivo.sendMessage(Text.literal(p.getGameProfile().getName() + " te invita a la hermandad " + h.nombre + ". ")
			.formatted(Formatting.YELLOW).append(Text.literal("/hermandad aceptar").formatted(Formatting.GREEN)), false);
		return 1;
	}

	private static int aceptar(ServerCommandSource s) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		Invitacion inv = INVITACIONES.remove(p.getUuid());
		HermandadDatos d = HermandadDatos.get(s.getServer());
		if (inv == null || inv.hasta() < System.currentTimeMillis()) {
			return mal(s, "No tienes invitaciones.");
		}
		Hermandad h = d.lista.stream().filter(x -> x.id.equals(inv.hermandad())).findFirst().orElse(null);
		if (h == null) {
			return mal(s, "Esa hermandad ya no existe.");
		}
		if (d.de(p.getUuid()) != null) {
			return mal(s, "Ya estás en una hermandad.");
		}
		if (h.miembros.size() >= Hermandad.MAX_MIEMBROS) {
			return mal(s, "La hermandad está llena.");
		}
		h.miembros.put(p.getUuid(), Rango.MIEMBRO);
		d.nombres.put(p.getUuid(), p.getGameProfile().getName());
		d.markDirty();
		aMiembros(s.getServer(), h, p.getGameProfile().getName() + " se unió a la hermandad.", Formatting.GREEN);
		return 1;
	}

	private static int rechazar(ServerCommandSource s) {
		ServerPlayerEntity p = s.getPlayer();
		if (p != null && INVITACIONES.remove(p.getUuid()) != null) {
			ok(s, "Invitación rechazada.");
			return 1;
		}
		return mal(s, "No tienes invitaciones.");
	}

	private static int salir(ServerCommandSource s) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.de(p.getUuid());
		if (h == null) {
			return mal(s, "No estás en una hermandad.");
		}
		if (h.fundador.equals(p.getUuid())) {
			return mal(s, "Eres el fundador: usa /hermandad disolver.");
		}
		h.miembros.remove(p.getUuid());
		d.markDirty();
		ok(s, "Saliste de " + h.nombre + ".");
		aMiembros(s.getServer(), h, p.getGameProfile().getName() + " salió de la hermandad.", Formatting.GRAY);
		return 1;
	}

	private static int expulsar(ServerCommandSource s, String quien) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.de(p.getUuid());
		if (h == null || !h.gestiona(p.getUuid())) {
			return mal(s, "Solo el maestro de una hermandad puede expulsar.");
		}
		UUID id = d.idDe(quien);
		if (id == null || !h.esMiembro(id)) {
			return mal(s, "Ese jugador no está en tu hermandad.");
		}
		if (id.equals(h.fundador)) {
			return mal(s, "No puedes expulsar al fundador.");
		}
		h.miembros.remove(id);
		d.markDirty();
		aMiembros(s.getServer(), h, nombreDe(d, id) + " fue expulsado de la hermandad.", Formatting.RED);
		ServerPlayerEntity o = s.getServer().getPlayerManager().getPlayer(id);
		if (o != null) {
			o.sendMessage(Text.literal("Te expulsaron de la hermandad " + h.nombre + ".").formatted(Formatting.RED), false);
		}
		return 1;
	}

	private static int disolver(ServerCommandSource s) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.de(p.getUuid());
		if (h == null || !h.fundador.equals(p.getUuid())) {
			return mal(s, "Solo el fundador puede disolver la hermandad.");
		}
		return quitar(s.getServer(), d, h);
	}

	private static int quitar(MinecraftServer server, HermandadDatos d, Hermandad h) {
		aMiembros(server, h, "La hermandad fue disuelta.", Formatting.RED);
		d.lista.remove(h);
		d.markDirty();
		return 1;
	}

	private static int info(ServerCommandSource s) {
		ServerPlayerEntity p = s.getPlayer();
		if (p == null) {
			return 0;
		}
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.de(p.getUuid());
		if (h == null) {
			return mal(s, "No estás en una hermandad.");
		}
		List<String> l = new ArrayList<>();
		for (Map.Entry<UUID, Rango> e : h.miembros.entrySet()) {
			boolean on = s.getServer().getPlayerManager().getPlayer(e.getKey()) != null;
			l.add((e.getValue() == Rango.MAESTRO ? "★ " : "") + nombreDe(d, e.getKey()) + (on ? "" : " (desconectado)"));
		}
		ok(s, h.nombre + " (" + h.miembros.size() + "): " + String.join(", ", l));
		return h.miembros.size();
	}

	private static int adminAgregar(ServerCommandSource s, ServerPlayerEntity objetivo, String nombre) {
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.porNombre(nombre.strip());
		if (h == null) {
			return mal(s, "No existe esa hermandad.");
		}
		Hermandad antes = d.de(objetivo.getUuid());
		if (antes != null) {
			antes.miembros.remove(objetivo.getUuid());
		}
		h.miembros.put(objetivo.getUuid(), Rango.MIEMBRO);
		d.nombres.put(objetivo.getUuid(), objetivo.getGameProfile().getName());
		d.markDirty();
		ok(s, objetivo.getGameProfile().getName() + " ahora está en " + h.nombre + ".");
		return 1;
	}

	private static int adminDisolver(ServerCommandSource s, String nombre) {
		HermandadDatos d = HermandadDatos.get(s.getServer());
		Hermandad h = d.porNombre(nombre.strip());
		if (h == null) {
			return mal(s, "No existe esa hermandad.");
		}
		return quitar(s.getServer(), d, h);
	}

	private static int adminLista(ServerCommandSource s) {
		HermandadDatos d = HermandadDatos.get(s.getServer());
		List<String> l = new ArrayList<>();
		for (Hermandad h : d.lista) {
			l.add(h.nombre + " (" + h.miembros.size() + ")");
		}
		ok(s, l.isEmpty() ? "Sin hermandades." : String.join(", ", l));
		return l.size();
	}

	public static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("hermandad")
			.then(CommandManager.literal("crear").then(CommandManager.argument("nombre", StringArgumentType.greedyString())
				.executes(c -> crear(c.getSource(), StringArgumentType.getString(c, "nombre")))))
			.then(CommandManager.literal("invitar").then(CommandManager.argument("jugador", EntityArgumentType.player())
				.executes(c -> invitar(c.getSource(), EntityArgumentType.getPlayer(c, "jugador")))))
			.then(CommandManager.literal("aceptar").executes(c -> aceptar(c.getSource())))
			.then(CommandManager.literal("rechazar").executes(c -> rechazar(c.getSource())))
			.then(CommandManager.literal("salir").executes(c -> salir(c.getSource())))
			.then(CommandManager.literal("expulsar").then(CommandManager.argument("jugador", StringArgumentType.word())
				.suggests((c, b) -> {
					ServerPlayerEntity p = c.getSource().getPlayer();
					if (p != null) {
						HermandadDatos hd = HermandadDatos.get(c.getSource().getServer());
						Hermandad h = hd.de(p.getUuid());
						if (h != null) {
							h.miembros.keySet().forEach(id -> b.suggest(nombreDe(hd, id)));
						}
					}
					return b.buildFuture();
				})
				.executes(c -> expulsar(c.getSource(), StringArgumentType.getString(c, "jugador")))))
			.then(CommandManager.literal("disolver").executes(c -> disolver(c.getSource())))
			.then(CommandManager.literal("info").executes(c -> info(c.getSource())))
			.then(CommandManager.literal("admin").requires(s -> s.hasPermissionLevel(2))
				.then(CommandManager.literal("lista").executes(c -> adminLista(c.getSource())))
				.then(CommandManager.literal("agregar").then(CommandManager.argument("jugador", EntityArgumentType.player())
					.then(CommandManager.argument("nombre", StringArgumentType.greedyString())
						.executes(c -> adminAgregar(c.getSource(), EntityArgumentType.getPlayer(c, "jugador"), StringArgumentType.getString(c, "nombre"))))))
				.then(CommandManager.literal("disolver").then(CommandManager.argument("nombre", StringArgumentType.greedyString())
					.executes(c -> adminDisolver(c.getSource(), StringArgumentType.getString(c, "nombre")))))));
		Fabisafio.LOG.info("Hermandades: comandos listos");
	}
}
