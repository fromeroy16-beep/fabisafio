package fabisafio.economia;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.text.NumberFormat;
import java.util.Locale;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Arranque de la economía: monedas, cajero, saldo y comandos. */
public final class Economia {
	private Economia() {
	}

	public static String formato(long n) {
		return NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(n);
	}

	public static void registrar() {
		CajeroRed.registrarTipos();
		Fabitas.registrar();
		Cajero.registrar();
		Tragamonedas.registrar();
		fabisafio.economia.epica.Epica.registrar();
		fabisafio.decoracion.Galaxias.registrar();
		fabisafio.economia.mesa.Mesa.registrar();
		fabisafio.economia.mesa.Apuestas.registrar();
		ServerPlayNetworking.registerGlobalReceiver(fabisafio.red.ApuestasPedirC2S.ID, (m, ctx) -> apuestasEnviar(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(fabisafio.red.ApuestasGuardarC2S.ID, (m, ctx) -> apuestasGuardar(ctx.player(), m.json()));
		ServerPlayNetworking.registerGlobalReceiver(fabisafio.red.CasinoPedirC2S.ID, (m, ctx) -> casinoEnviar(ctx.player(), m.nivel()));
		ServerPlayNetworking.registerGlobalReceiver(fabisafio.red.CasinoGuardarC2S.ID, (m, ctx) -> casinoGuardar(ctx.player(), m.json()));
		ServerPlayNetworking.registerGlobalReceiver(CajeroRed.AccionC2S.ID, (m, ctx) -> CajeroServidor.accion(ctx.player(), m));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Cuenta.enviar(handler.player));
		ServerPlayerEvents.AFTER_RESPAWN.register((viejo, nuevo, vivo) -> Cuenta.enviar(nuevo));
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	/** La configuración del tragamonedas solo sale hacia operadores con el panel. */
	private static void casinoEnviar(ServerPlayerEntity p, int nivel) {
		if (p.hasPermissionLevel(2) && ServerPlayNetworking.canSend(p, fabisafio.red.CasinoDatosS2C.ID)) {
			ServerPlayNetworking.send(p, new fabisafio.red.CasinoDatosS2C(fabisafio.economia.casino.ArchivoCasino.get(nivel).aJsonCompacto()));
		}
	}

	/** Los límites y pagos de las mesas también solo salen hacia operadores con el panel. */
	private static void apuestasEnviar(ServerPlayerEntity p) {
		if (p.hasPermissionLevel(2) && ServerPlayNetworking.canSend(p, fabisafio.red.ApuestasDatosS2C.ID)) {
			ServerPlayNetworking.send(p, new fabisafio.red.ApuestasDatosS2C(fabisafio.economia.mesa.ArchivoApuestas.get().aJson()));
		}
	}

	private static void apuestasGuardar(ServerPlayerEntity p, String json) {
		if (!p.hasPermissionLevel(2)) {
			return;
		}
		fabisafio.economia.mesa.ConfigApuestas c = fabisafio.economia.mesa.ConfigApuestas.desdeJson(json);
		if (c != null) {
			fabisafio.economia.mesa.ArchivoApuestas.guardar(c);
			apuestasEnviar(p);
		}
	}

	private static void casinoGuardar(ServerPlayerEntity p, String json) {
		if (!p.hasPermissionLevel(2)) {
			return;
		}
		fabisafio.economia.casino.ConfigTragamonedas c = fabisafio.economia.casino.ConfigTragamonedas.desdeJson(json);
		if (c != null) {
			fabisafio.economia.casino.ArchivoCasino.guardar(c);
			casinoEnviar(p, c.nivel);
		}
	}

	private static Text fabitas(long n) {
		return Text.literal(formato(n) + (n == 1L ? " fabita" : " fabitas")).formatted(Formatting.GOLD);
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("fabitas")
			.executes(c -> {
				ServerPlayerEntity yo = c.getSource().getPlayerOrThrow();
				c.getSource().sendFeedback(() -> Text.literal("Tienes ").append(fabitas(Cuenta.saldo(yo))), false);
				return 1;
			})
			.then(CommandManager.literal("ver").requires(s -> s.hasPermissionLevel(2))
				.then(CommandManager.argument("jugador", EntityArgumentType.player()).executes(c -> {
					ServerPlayerEntity j = EntityArgumentType.getPlayer(c, "jugador");
					c.getSource().sendFeedback(() -> Text.literal(j.getName().getString() + " tiene ").append(fabitas(Cuenta.saldo(j))), false);
					return 1;
				})))
			.then(CommandManager.literal("dar").requires(s -> s.hasPermissionLevel(2))
				.then(CommandManager.argument("jugador", EntityArgumentType.player())
					.then(CommandManager.argument("cantidad", LongArgumentType.longArg(1L, Fabitas.MAXIMO)).executes(Economia::dar))))
			.then(CommandManager.literal("quitar").requires(s -> s.hasPermissionLevel(2))
				.then(CommandManager.argument("jugador", EntityArgumentType.player())
					.then(CommandManager.argument("cantidad", LongArgumentType.longArg(1L, Fabitas.MAXIMO)).executes(Economia::quitar)))));
		d.register(CommandManager.literal("pagar")
			.then(CommandManager.argument("jugador", EntityArgumentType.player())
				.then(CommandManager.argument("cantidad", LongArgumentType.longArg(1L, Fabitas.MAXIMO)).executes(Economia::pagar))));
	}

	private static int dar(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		ServerPlayerEntity j = EntityArgumentType.getPlayer(c, "jugador");
		long n = LongArgumentType.getLong(c, "cantidad");
		if (!Cuenta.sumar(j, n)) {
			c.getSource().sendError(Text.literal("El saldo de " + j.getName().getString() + " llegaría al tope"));
			return 0;
		}
		j.sendMessage(Text.literal("+").append(fabitas(n)), true);
		c.getSource().sendFeedback(() -> Text.literal("Diste ").append(fabitas(n)).append(" a " + j.getName().getString()), true);
		return 1;
	}

	private static int quitar(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		ServerPlayerEntity j = EntityArgumentType.getPlayer(c, "jugador");
		long n = Math.min(LongArgumentType.getLong(c, "cantidad"), Cuenta.saldo(j));
		Cuenta.restar(j, n);
		c.getSource().sendFeedback(() -> Text.literal("Quitaste ").append(fabitas(n)).append(" a " + j.getName().getString()), true);
		return 1;
	}

	private static int pagar(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
		ServerPlayerEntity yo = c.getSource().getPlayerOrThrow();
		ServerPlayerEntity otro = EntityArgumentType.getPlayer(c, "jugador");
		long n = LongArgumentType.getLong(c, "cantidad");
		if (otro.getUuid().equals(yo.getUuid())) {
			c.getSource().sendError(Text.literal("No puedes pagarte a ti"));
			return 0;
		}
		if (Cuenta.saldo(yo) < n) {
			c.getSource().sendError(Text.literal("Saldo insuficiente"));
			return 0;
		}
		// primero se comprueba que el otro puede recibir; recién ahí se cobra
		if (Cuenta.saldo(otro) + n > Fabitas.MAXIMO) {
			c.getSource().sendError(Text.literal("El saldo de " + otro.getName().getString() + " llegaría al tope"));
			return 0;
		}
		Cuenta.restar(yo, n);
		Cuenta.sumar(otro, n);
		c.getSource().sendFeedback(() -> Text.literal("Pagaste ").append(fabitas(n)).append(" a " + otro.getName().getString()), false);
		otro.sendMessage(Text.literal(yo.getName().getString() + " te pagó ").append(fabitas(n)), false);
		return 1;
	}
}
