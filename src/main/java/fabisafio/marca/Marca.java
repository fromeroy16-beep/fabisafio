package fabisafio.marca;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fabisafio.red.PenisS2C;
import java.util.Collection;
import java.util.Locale;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.Heightmap;

/**
 * La marca de destino ("checkpoint"): un punto del mundo con nombre que todos ven en pantalla con la distancia, p. ej.
 * "Búnker · 200 m", que baja al acercarse y sube al alejarse. La ponen los anuncios (verde y azul) desde el panel, los momentos
 * del búnker (sola) y el comando /marca. Viaja en PenisS2C("marca"): valor 1 = poner (texto nombre␟dim␟x␟y␟z), 0 = quitar.
 */
public final class Marca {
	public static final String SEP = "\u001f";
	private static String nombre;
	private static String dim;
	private static double x, y, z;
	/** La puso un momento del búnker: se quita sola cuando el momento termina. */
	private static boolean delBunker;

	private Marca() {
	}

	public static void registrar() {
		ServerPlayConnectionEvents.JOIN.register((h, s, server) -> {
			if (nombre != null) {
				ServerPlayNetworking.send(h.player, paquete());
			}
		});
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("marca")
			.requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("quitar").executes(c -> {
				quitar(c.getSource().getServer());
				return 1;
			}))
			.then(CommandManager.literal("aqui").then(CommandManager.argument("nombre", StringArgumentType.greedyString())
				.executes(c -> {
					ServerCommandSource f = c.getSource();
					poner(f.getServer(), StringArgumentType.getString(c, "nombre"), f.getWorld(), f.getPosition().x, f.getPosition().y, f.getPosition().z);
					return 1;
				})))
			.then(CommandManager.argument("x", DoubleArgumentType.doubleArg())
				.then(CommandManager.argument("y", DoubleArgumentType.doubleArg())
					.then(CommandManager.argument("z", DoubleArgumentType.doubleArg())
						.then(CommandManager.argument("nombre", StringArgumentType.greedyString())
							.executes(c -> {
								ServerCommandSource f = c.getSource();
								poner(f.getServer(), StringArgumentType.getString(c, "nombre"), f.getWorld(),
									DoubleArgumentType.getDouble(c, "x"), DoubleArgumentType.getDouble(c, "y"), DoubleArgumentType.getDouble(c, "z"));
								return 1;
							})))))));
	}

	public static void poner(MinecraftServer server, String n, ServerWorld w, double px, double py, double pz) {
		nombre = n == null || n.isBlank() ? "Destino" : n.trim();
		dim = w.getRegistryKey().getValue().toString();
		x = px;
		y = py;
		z = pz;
		delBunker = false;
		enviar(server.getPlayerManager().getPlayerList());
	}

	/** El búnker de un Momento Peñis: la marca va en su centro, a la altura del suelo. */
	public static void ponerBunker(MinecraftServer server, double mx, double mz) {
		ServerWorld w = server.getOverworld();
		int top = w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(mx), (int) Math.floor(mz));
		poner(server, "Búnker", w, mx, top, mz);
		delBunker = true;
	}

	public static void quitarBunker(MinecraftServer server) {
		if (delBunker) {
			quitar(server);
		}
	}

	public static void quitar(MinecraftServer server) {
		nombre = null;
		delBunker = false;
		PenisS2C p = new PenisS2C("marca", 0, "");
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, p);
		}
	}

	private static PenisS2C paquete() {
		return new PenisS2C("marca", 1, nombre + SEP + dim + SEP + fmt(x) + SEP + fmt(y) + SEP + fmt(z));
	}

	private static String fmt(double v) {
		return String.format(Locale.ROOT, "%.2f", v);
	}

	private static void enviar(Collection<ServerPlayerEntity> a) {
		PenisS2C p = paquete();
		for (ServerPlayerEntity j : a) {
			ServerPlayNetworking.send(j, p);
		}
	}

	public static Text descripcion() {
		return nombre == null ? Text.literal("Sin marca") : Text.literal(nombre + " · " + (int) Math.floor(x) + " " + (int) Math.floor(y) + " " + (int) Math.floor(z));
	}
}
