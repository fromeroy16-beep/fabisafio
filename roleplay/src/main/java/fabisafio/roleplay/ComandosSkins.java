package fabisafio.roleplay;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.GameProfileArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * /skin (roleplayers): abre el panel de skins.
 * /roleplay skin ... (operadores): lista, recargar, dar, quitar, dar_todos, quitar_todos, poner.
 */
final class ComandosSkins {
	private ComandosSkins() {
	}

	static void registrar(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("skin").executes(c -> {
			ServerPlayerEntity p = c.getSource().getPlayer();
			if (p == null) {
				c.getSource().sendError(Text.literal("Solo un jugador puede abrir el panel."));
				return 0;
			}
			Skins.abrirPanel(p);
			return 1;
		}));

		d.register(CommandManager.literal("roleplay").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("skin")
				.then(CommandManager.literal("lista").executes(ComandosSkins::lista))
				.then(CommandManager.literal("recargar").executes(c -> {
					int n = Skins.recargar();
					Skins.alRecargar(c.getSource().getServer());
					c.getSource().sendFeedback(() -> ok(n + " skin(s) cargadas desde config/fabisafio_roleplay/skins."), true);
					return n;
				}))
				.then(CommandManager.literal("dar").then(CommandManager.argument("jugador", GameProfileArgumentType.gameProfile())
					.then(CommandManager.argument("skin", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(Skins.ids(), b))
						.executes(c -> dar(c, true)))))
				.then(CommandManager.literal("quitar").then(CommandManager.argument("jugador", GameProfileArgumentType.gameProfile())
					.then(CommandManager.argument("skin", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(Skins.ids(), b))
						.executes(c -> dar(c, false)))))
				.then(CommandManager.literal("dar_todos").then(CommandManager.argument("skin", StringArgumentType.word())
					.suggests((c, b) -> CommandSource.suggestMatching(Skins.ids(), b)).executes(c -> todos(c, true))))
				.then(CommandManager.literal("quitar_todos").then(CommandManager.argument("skin", StringArgumentType.word())
					.suggests((c, b) -> CommandSource.suggestMatching(Skins.ids(), b)).executes(c -> todos(c, false))))
				.then(CommandManager.literal("poner").then(CommandManager.argument("jugador", GameProfileArgumentType.gameProfile())
					.then(CommandManager.argument("skin", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(Skins.ids(), b))
						.executes(ComandosSkins::poner))))));
	}

	private static Text ok(String s) {
		return Text.literal(s).formatted(Formatting.GREEN);
	}

	private static int lista(CommandContext<ServerCommandSource> c) {
		java.util.List<String> ids = Skins.ids();
		if (ids.isEmpty()) {
			c.getSource().sendFeedback(() -> Text.literal("No hay skins. Pon PNG de 64 x 64 en config/fabisafio_roleplay/skins y usa /roleplay skin recargar."), false);
			return 0;
		}
		StringBuilder sb = new StringBuilder("Skins: ");
		for (String id : ids) {
			sb.append(id).append(Roleplay.datos.skinsGlobales.contains(id) ? " (todos)" : "").append(", ");
		}
		String t = sb.substring(0, sb.length() - 2);
		c.getSource().sendFeedback(() -> Text.literal(t), false);
		return ids.size();
	}

	private static int dar(CommandContext<ServerCommandSource> c, boolean dar) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		String skin = StringArgumentType.getString(c, "skin");
		if (!Skins.existe(skin)) {
			c.getSource().sendError(Text.literal("No existe esa skin (mira /roleplay skin lista)."));
			return 0;
		}
		Collection<GameProfile> perfiles = GameProfileArgumentType.getProfileArgument(c, "jugador");
		int n = 0;
		for (GameProfile gp : perfiles) {
			UUID id = gp.getId();
			if (dar) {
				Skins.dar(id, skin);
			} else {
				Skins.quitar(c.getSource().getServer(), id, skin);
			}
			n++;
		}
		int total = n;
		c.getSource().sendFeedback(() -> ok((dar ? "Skin dada a " : "Skin quitada a ") + total + " jugador(es)."), true);
		return n;
	}

	private static int todos(CommandContext<ServerCommandSource> c, boolean dar) {
		String skin = StringArgumentType.getString(c, "skin");
		if (dar && !Skins.existe(skin)) {
			c.getSource().sendError(Text.literal("No existe esa skin (mira /roleplay skin lista)."));
			return 0;
		}
		Skins.darATodos(c.getSource().getServer(), skin, dar);
		c.getSource().sendFeedback(() -> ok(dar ? "Ahora todos los roleplayers pueden elegir " + skin + "." : "Ya no pueden elegir " + skin + " por ser de todos."), true);
		return 1;
	}

	private static int poner(CommandContext<ServerCommandSource> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		String skin = StringArgumentType.getString(c, "skin");
		boolean ninguna = skin.equals("ninguna");
		if (!ninguna && !Skins.existe(skin)) {
			c.getSource().sendError(Text.literal("No existe esa skin (usa \"ninguna\" para devolver la de siempre)."));
			return 0;
		}
		int n = 0;
		for (GameProfile gp : GameProfileArgumentType.getProfileArgument(c, "jugador")) {
			Skins.poner(c.getSource().getServer(), gp.getId(), ninguna ? "" : skin);
			if (!ninguna) {
				Skins.dar(gp.getId(), skin);
				Skins.enviarTexturaATodos(c.getSource().getServer(), skin);
			}
			n++;
		}
		int total = n;
		c.getSource().sendFeedback(() -> ok("Skin puesta a " + total + " jugador(es)."), true);
		return n;
	}
}
