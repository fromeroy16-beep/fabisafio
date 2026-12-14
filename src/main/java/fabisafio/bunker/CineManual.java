package fabisafio.bunker;

import com.mojang.brigadier.CommandDispatcher;
import fabisafio.momento.MomentoPenis;
import fabisafio.momento.Momentos;
import fabisafio.supernova.Supernova;
import fabisafio.supernova.SupernovaEntity;
import fabisafio.supernova.SupernovaState;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * Las cinemáticas desde afuera, a mano: /cine bomba suelta la bomba (cinemática, explosión y radiación), /cine supernova muestra la
 * explosión de la supernova más cercana (si no estaba detonando, empieza su cuenta atrás) y /cine agujeros muestra los agujeros negros.
 */
public final class CineManual {
	/** La cinemática de la supernova muestra la explosión a los 5,6 s de empezar. */
	private static final int ANTES_SUPERNOVA = 112;
	private static long tick;
	@Nullable
	private static UUID estrella;
	@Nullable
	private static String dimEstrella;
	private static long cineEn = -1L;
	private static double[] ancla;

	private CineManual() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(CineManual::alTick);
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> comandos(d));
	}

	private static void comandos(CommandDispatcher<ServerCommandSource> d) {
		d.register(CommandManager.literal("cine").requires(s -> s.hasPermissionLevel(2))
			.then(CommandManager.literal("bomba").executes(c -> bomba(c.getSource())))
			.then(CommandManager.literal("supernova").executes(c -> supernova(c.getSource())))
			.then(CommandManager.literal("agujeros").executes(c -> agujeros(c.getSource()))));
	}

	/** El búnker del momento en curso, o el más cercano a quien escribe el comando. */
	@Nullable
	private static Bunkers.Bunker bunker(ServerCommandSource s) {
		Bunkers.Bunker b = MomentoBunker.actual();
		if (b != null) {
			return b;
		}
		Vec3d p = s.getPosition();
		return Bunkers.masCercano(s.getServer(), s.getWorld().getRegistryKey().getValue().toString(), p.x, p.z);
	}

	/** Desde dónde se mira: el centro del búnker, o donde está quien escribe el comando si no hay búnker. */
	private static double[] ancla(ServerCommandSource s, @Nullable Bunkers.Bunker b) {
		if (b != null) {
			return new double[] {b.mx(), b.ey() + Bunkers.SY, b.mz()};
		}
		Vec3d p = s.getPosition();
		return new double[] {p.x, p.y, p.z};
	}

	private static int bomba(ServerCommandSource s) {
		Bunkers.Bunker b = bunker(s);
		if (b == null) {
			s.sendError(Text.literal("No hay ningún búnker. Constrúyelo con /bunker set y /bunker build."));
			return 0;
		}
		BombaNuclear.lanzar(s.getServer(), b);
		MomentoPenis.alargar(Momentos.BUNKER_BOMBA, BombaNuclear.TICKS_TOTAL);
		s.sendFeedback(() -> Text.literal("Bomba nuclear soltada sobre «" + b.nombre() + "»."), true);
		return 1;
	}

	private static int supernova(ServerCommandSource s) {
		ServerWorld nivel = s.getWorld();
		Vec3d p = s.getPosition();
		SupernovaEntity mejor = null;
		double d = Double.MAX_VALUE;
		for (SupernovaEntity n : nivel.getEntitiesByType(Supernova.SUPERNOVA, x -> x.isAlive())) {
			double k = n.squaredDistanceTo(p);
			if (k < d) {
				d = k;
				mejor = n;
			}
		}
		if (mejor == null) {
			s.sendError(Text.literal("No hay ninguna supernova en esta dimensión. Ponla con /supernova estrella."));
			return 0;
		}
		mejor.detonate();
		long quedan = SupernovaState.countdown() - (nivel.getTime() - mejor.detonatedTick());
		if (quedan < ANTES_SUPERNOVA - 20) {
			s.sendError(Text.literal("Esa supernova ya está explotando."));
			return 0;
		}
		estrella = mejor.getUuid();
		dimEstrella = nivel.getRegistryKey().getValue().toString();
		ancla = ancla(s, bunker(s));
		cineEn = tick + Math.max(0L, quedan - ANTES_SUPERNOVA);
		long seg = Math.max(0L, quedan - ANTES_SUPERNOVA) / 20L;
		s.sendFeedback(() -> Text.literal(seg > 0 ? "La cinemática de la supernova empieza en " + seg + " s." : "Cinemática de la supernova."), true);
		return 1;
	}

	private static int agujeros(ServerCommandSource s) {
		List<fabisafio.agujero.AgujeroNet.Agujero> l = fabisafio.agujero.Agujeros.existentes();
		if (l.isEmpty()) {
			s.sendError(Text.literal("No hay agujeros negros. Ponlos con /blackhole run."));
			return 0;
		}
		fabisafio.agujero.AgujeroNet.Agujero a = l.get(0), b = l.size() > 1 ? l.get(1) : l.get(0);
		double[] t = ancla(s, bunker(s));
		MomentoPenis.inmunizar(10 * 20 + 10);
		BombaNuclear.enviarCine(s.getServer(), s.getServer().getOverworld(), 2, String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f",
			t[0], t[1], t[2], a.pos().x, a.pos().y, a.pos().z, b.pos().x, b.pos().y, b.pos().z, (double) a.radio()));
		s.sendFeedback(() -> Text.literal("Cinemática de los agujeros negros."), true);
		return 1;
	}

	private static void alTick(MinecraftServer server) {
		tick++;
		if (cineEn < 0L || tick < cineEn) {
			return;
		}
		cineEn = -1L;
		for (ServerWorld w : server.getWorlds()) {
			if (!w.getRegistryKey().getValue().toString().equals(dimEstrella)) {
				continue;
			}
			Entity e = estrella == null ? null : w.getEntity(estrella);
			if (e != null) {
				MomentoPenis.inmunizar(10 * 20 + 10);
				BombaNuclear.enviarCine(server, w, 1, String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f",
					ancla[0], ancla[1], ancla[2], e.getX(), e.getY(), e.getZ()));
			}
		}
		estrella = null;
	}
}
