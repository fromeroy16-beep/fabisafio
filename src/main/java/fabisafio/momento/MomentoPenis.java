package fabisafio.momento;

import fabisafio.Anuncios;
import fabisafio.Color;
import fabisafio.cambios.Cambios;
import fabisafio.cambios.Danos;
import fabisafio.red.PenisS2C;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * El Momento Peñis en el servidor: la secuencia (ruleta → animación → cielo rojo → anuncio), el contador y los momentos.
 * Tiempos y valores copiados del prototipo (Mensajes, MomentoReviil, MomentosReviil y Ajustes).
 */
public final class MomentoPenis {
	/** Lo que dura la animación de entrada antes de seguir (prototipo: TICKS_ANIMACION). */
	public static final int TICKS_ANIMACION = 316;
	/** La entrada dura 15,25 s: ahí empieza el tema. */
	public static final int TICKS_TEMA = 305;
	/** Desde que empieza el cielo hasta el anuncio (prototipo: 332,47864 + 5). */
	public static final int TICKS_CIELO = 337;
	/** Contador por defecto de los momentos con contador (prototipo: gas.contador y bunker.contador). */
	public static final int CONTADOR_DEFECTO = 300;
	private static final float DANO_GAS = 2.0F;
	private static final int CAPA_ARRIBA = 250;
	private static final int CAPA_ABAJO = 0;
	private static final int CREEPER_CADA = 75;
	private static final int CEGUERA = 15 * 20;
	private static final int LUNA_RULETA = 280;

	private static long tick;
	private static long desde = -1L;
	private static long musicaDesde = -1L;
	private static long cieloDesde = -1L;
	private static long finContador = -1L;
	private static boolean conReloj;
	private static final Set<String> activos = new LinkedHashSet<>();
	private static Boolean regeneracionAntes;
	private static long lunaEn = -1L;
	private static String lunaQuien;

	private static long inmuneHasta = -1L;
	/** Se quitó la música desde el panel: el resto del momento sigue sin ella. */
	private static boolean sinMusica;

	private MomentoPenis() {
	}

	/** Mientras se ve la cinemática nadie recibe daño (solo ese rato). */
	public static boolean inmunes() {
		return inmuneHasta >= 0L && tick < inmuneHasta;
	}

	public static boolean enMarcha() {
		return desde >= 0L;
	}

	public static boolean activo(String id) {
		return activos.contains(id);
	}

	/** La parte tras la ruleta. Para un solo jugador no hay cielo ni momentos (como en el prototipo). */
	public static Runnable secuencia(MinecraftServer server, String tit, String txt, String quien, List<ServerPlayerEntity> destino,
		boolean animacion, boolean cielo, List<String> momentos, int contador, String cine) {
		boolean todos = destino == null;
		int ticksCine = Cinematicas.ticks(cine);
		boolean conCielo = todos && cielo && !Momentos.sinCielo(momentos);
		sinMusica = false;
		Runnable anuncio = () -> {
			if (txt != null) {
				Anuncios.anunciar(server, Color.ROJO, tit, txt, quien, destino);
			}
			if (todos) {
				empezar(server, momentos, contador);
			}
		};
		Runnable trasAnimacion = () -> {
			if (conCielo) {
				empezarCielo(server);
				Anuncios.despues(TICKS_CIELO, anuncio);
			} else {
				anuncio.run();
			}
		};
		return () -> {
			if (animacion) {
				enviar(server, destino, new PenisS2C("animacion", todos ? 1 : 0, cine));
				if (todos) {
					musicaDesde = tick + TICKS_TEMA;
				}
				inmuneHasta = tick + ticksCine;
				if (conCielo) {
					// el cielo se empieza a poner rojo junto con la cinemática, no después
					empezarCielo(server);
					Anuncios.despues(Math.max(ticksCine, TICKS_CIELO), anuncio);
				} else {
					Anuncios.despues(ticksCine, trasAnimacion);
				}
			} else {
				trasAnimacion.run();
			}
		};
	}

	private static void abrir(MinecraftServer server) {
		if (desde < 0L) {
			desde = tick;
			todos(server, new PenisS2C("activo", 1));
		}
	}

	private static void empezarCielo(MinecraftServer server) {
		abrir(server);
		cieloDesde = tick;
		if (musicaDesde < 0L) {
			musicaDesde = tick;
		}
		todos(server, new PenisS2C("cielo", 0));
	}

	private static void empezar(MinecraftServer server, List<String> momentos, int contador) {
		abrir(server);
		if (musicaDesde < 0L) {
			musicaDesde = tick;
			if (!sinMusica) {
				todos(server, new PenisS2C("tema", 0));
			}
		}
		activos.clear();
		activos.addAll(momentos);
		conReloj = Momentos.conReloj(momentos);
		int segundos = contador <= 0 && conReloj ? CONTADOR_DEFECTO : contador;
		finContador = segundos > 0 ? tick + segundos * 20L : -1L;
		if (segundos > 0) {
			todos(server, new PenisS2C("contador", segundos));
		}
		if (activos.contains(Momentos.CEGUERA_CREEPERS)) {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, CEGUERA, 0, false, false, true));
			}
		}
		if (activos.contains(Momentos.SIN_REGENERACION)) {
			GameRules.BooleanRule regla = server.getGameRules().get(GameRules.NATURAL_REGENERATION);
			if (regeneracionAntes == null) {
				regeneracionAntes = regla.get();
			}
			regla.set(false, server);
		}
		sincronizar(server);
	}

	private static void quitar(MinecraftServer server, String id) {
		activos.remove(id);
		if (Momentos.SIN_REGENERACION.equals(id)) {
			devolverRegeneracion(server);
		}
	}

	private static void devolverRegeneracion(MinecraftServer server) {
		if (regeneracionAntes != null) {
			// si el cambio naranja "Sin regeneración" sigue activo, la regla se queda apagada
			boolean volver = regeneracionAntes && !Cambios.activo("sin-regeneracion");
			server.getGameRules().get(GameRules.NATURAL_REGENERATION).set(volver, server);
			regeneracionAntes = null;
		}
	}

	public static void terminar(MinecraftServer server) {
		if (desde < 0L && activos.isEmpty()) {
			return;
		}
		desde = -1L;
		musicaDesde = -1L;
		sinMusica = false;
		cieloDesde = -1L;
		finContador = -1L;
		conReloj = false;
		activos.clear();
		devolverRegeneracion(server);
		todos(server, new PenisS2C("contador", -1));
		todos(server, new PenisS2C("momentos", 0, ""));
		todos(server, new PenisS2C("cielo", -1));
		todos(server, new PenisS2C("activo", 0));
	}

	/** Quitar música (panel): solo la música; el cielo, la lluvia, los efectos y los momentos siguen. */
	public static void quitarMusica(MinecraftServer server) {
		sinMusica = true;
		todos(server, new PenisS2C("silencio", 0));
	}

	/** DETENER RULETA: corta todo, también la música y la animación que estén sonando. */
	public static void parar(MinecraftServer server) {
		terminar(server);
		lunaEn = -1L;
		inmuneHasta = -1L;
		todos(server, new PenisS2C("parar", 0));
	}

	public static void alApagar(MinecraftServer server) {
		devolverRegeneracion(server);
		desde = -1L;
		inmuneHasta = -1L;
		musicaDesde = -1L;
		sinMusica = false;
		cieloDesde = -1L;
		finContador = -1L;
		activos.clear();
		lunaEn = -1L;
	}

	public static void alEntrar(ServerPlayerEntity p) {
		if (desde < 0L) {
			return;
		}
		ServerPlayNetworking.send(p, new PenisS2C("activo", 1));
		if (cieloDesde >= 0L) {
			ServerPlayNetworking.send(p, new PenisS2C("cielo", (int) ((tick - cieloDesde) / 20L)));
		}
		if (!sinMusica && musicaDesde >= 0L && tick >= musicaDesde) {
			ServerPlayNetworking.send(p, new PenisS2C("musica", (int) ((tick - musicaDesde) / 20L)));
		}
		if (finContador > tick) {
			ServerPlayNetworking.send(p, new PenisS2C("contador", (int) ((finContador - tick + 19L) / 20L)));
		}
		ServerPlayNetworking.send(p, momentos());
	}

	public static void tick(MinecraftServer server) {
		tick++;
		if (lunaEn >= 0L && tick >= lunaEn && !Anuncios.ocupado()) {
			lunaEn = -1L;
			String nombre = lunaQuien;
			Anuncios.lanzar(server, Color.VERDE, nombre, null,
				"El jugador " + nombre + " ha mirado la luna, ahora ya es seguro volver a mirar la luna.", false, null, () -> {
					if (desde >= 0L && cieloDesde < 0L && activos.isEmpty()) {
						terminar(server);
					}
				});
		}
		if (desde < 0L) {
			return;
		}
		if (finContador >= 0L && tick >= finContador) {
			finContador = -1L;
			alAcabarContador(server);
			if (desde < 0L) {
				return;
			}
		}
		if (activos.isEmpty()) {
			return;
		}
		for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
			if (!p.isAlive() || p.isCreative() || p.isSpectator()) {
				continue;
			}
			if (tick % 20L == 0L) {
				gas(p);
				creepers(p);
			}
			if (tick % 5L == 0L && activos.contains(Momentos.LUNA)) {
				luna(server, p);
			}
		}
	}

	/** Sin momentos con contador, el contador es lo que dura todo. Con ellos, ahí empieza el peligro y lo demás se acaba. */
	private static void alAcabarContador(MinecraftServer server) {
		if (!conReloj) {
			if (activos.contains(Momentos.LUNA)) {
				for (String id : new ArrayList<>(activos)) {
					if (!Momentos.LUNA.equals(id)) {
						quitar(server, id);
					}
				}
				sincronizar(server);
			} else {
				terminar(server);
			}
			return;
		}
		for (String id : new ArrayList<>(activos)) {
			Momentos.Momento m = Momentos.de(id);
			if (m != null && !m.reloj() && !Momentos.LUNA.equals(id)) {
				quitar(server, id);
			}
		}
		sincronizar(server);
	}

	private static boolean peligro() {
		return conReloj && finContador < 0L;
	}

	private static void gas(ServerPlayerEntity p) {
		if (!peligro()) {
			return;
		}
		double y = p.getY();
		if (activos.contains(Momentos.GAS_ARRIBA) && y < CAPA_ARRIBA || activos.contains(Momentos.GAS_ABAJO) && y >= CAPA_ABAJO) {
			p.timeUntilRegen = 0;
			p.damage(Danos.letal(p, "gas", " murió por el Gas Tóxico de Peñis"), DANO_GAS);
		}
	}

	private static void creepers(ServerPlayerEntity p) {
		boolean hay = false;
		for (String id : activos) {
			if (Momentos.conCreepers(id)) {
				hay = true;
				break;
			}
		}
		ServerWorld w = p.getServerWorld();
		if (!hay || w.getDifficulty() == Difficulty.PEACEFUL || p.getRandom().nextInt(CREEPER_CADA) != 0) {
			return;
		}
		CreeperEntity c = EntityType.CREEPER.create(w);
		if (c == null) {
			return;
		}
		c.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), 0.0F);
		c.initialize(w, w.getLocalDifficulty(p.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
		NbtCompound t = new NbtCompound();
		c.writeCustomDataToNbt(t);
		t.putBoolean("powered", true);
		c.readCustomDataFromNbt(t);
		c.setHealth(1.0F);
		w.spawnEntity(c);
	}

	private static void luna(MinecraftServer server, ServerPlayerEntity p) {
		ServerWorld w = p.getServerWorld();
		if (w.getRegistryKey() != World.OVERWORLD || p.hasStatusEffect(StatusEffects.BLINDNESS)) {
			return;
		}
		float angulo = w.getSkyAngle(1.0F) * MathHelper.TAU;
		Vec3d luna = new Vec3d(MathHelper.sin(angulo), -MathHelper.cos(angulo), 0.0);
		if (luna.y < 0.05 || p.getRotationVec(1.0F).dotProduct(luna) < 0.985) {
			return;
		}
		Vec3d ojos = p.getEyePos();
		HitResult golpe = w.raycast(new RaycastContext(ojos, ojos.add(luna.multiply(128.0)), RaycastContext.ShapeType.VISUAL,
			RaycastContext.FluidHandling.NONE, p));
		if (golpe.getType() == HitResult.Type.MISS) {
			p.damage(Danos.letal(p, "luna", " miró la Luna maldita de Peñis"), Float.MAX_VALUE);
			quitar(server, Momentos.LUNA);
			sincronizar(server);
			lunaQuien = p.getGameProfile().getName();
			lunaEn = tick + LUNA_RULETA;
		}
	}

	private static PenisS2C momentos() {
		return new PenisS2C("momentos", 0, String.join(",", activos));
	}

	private static void sincronizar(MinecraftServer server) {
		todos(server, momentos());
	}

	private static void todos(MinecraftServer server, PenisS2C p) {
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, p);
		}
	}

	private static void enviar(MinecraftServer server, List<ServerPlayerEntity> destino, PenisS2C p) {
		for (ServerPlayerEntity j : destino == null ? server.getPlayerManager().getPlayerList() : destino) {
			if (!j.isDisconnected()) {
				ServerPlayNetworking.send(j, p);
			}
		}
	}
}
