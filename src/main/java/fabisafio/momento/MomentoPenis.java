package fabisafio.momento;

import fabisafio.Anuncios;
import fabisafio.Color;
import fabisafio.cambios.Cambios;
import fabisafio.cambios.Danos;
import fabisafio.red.PenisS2C;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import fabisafio.bunker.MomentoBunker;

/**
 * El Momento Peñis en el servidor: la secuencia (ruleta → animación → cielo rojo → anuncio), el contador y los momentos.
 * Tiempos y valores copiados del prototipo (Mensajes, MomentoReviil, MomentosReviil y Ajustes).
 */
public final class MomentoPenis {
	/** Lo que dura la animación de entrada antes de seguir (prototipo: TICKS_ANIMACION). */
	public static final int TICKS_ANIMACION = Cinematicas.TICKS_ANIMACION;
	/** La entrada dura 15,25 s: ahí empieza el tema. */
	public static final int TICKS_TEMA = 305;
	/** Desde que empieza el cielo hasta el anuncio (prototipo: 332,47864 + 5). */
	public static final int TICKS_CIELO = 337;
	/** Contador por defecto de los momentos con contador (prototipo: gas.contador y bunker.contador). */
	public static final int CONTADOR_DEFECTO = 300;
	/** Cuánto dura la puerta cerrada (prototipo: bunker.cerrado, 150 s). */
	private static final long TICKS_CERRADA = 150L * 20L;
	private static final float DANO_GAS = 2.0F;
	private static final int CAPA_ARRIBA = 250;
	private static final int CAPA_ABAJO = 0;
	/** Ceguera + creepers: ceguera de 3 a 7 s, y otra a los 2–8 s de quitarse. */
	private static final int CEGUERA_MIN = 3 * 20, CEGUERA_MAX = 7 * 20, CEGUERA_PAUSA_MIN = 2 * 20, CEGUERA_PAUSA_MAX = 8 * 20;
	private static final Map<java.util.UUID, Long> proximaCeguera = new HashMap<>();
	private static final int LUNA_RULETA = 280;
	/** El nombre del daño de las maldiciones (la Luna y las demás): ni el tótem ni la cinemática salvan de él. */
	public static final String FUENTE_MALDICION = "fabisafio.maldicion";
	/** Ruletas verdes pendientes tras una maldición: {tick, quien, texto}. */
	private static final List<Object[]> verdes = new ArrayList<>();

	private static long tick;
	private static long desde = -1L;
	private static long musicaDesde = -1L;
	private static long cieloDesde = -1L;
	/** Lo que muestra el contador (el del último lanzamiento con contador). */
	private static long finContador = -1L;
	private static final Set<String> activos = new LinkedHashSet<>();
	/** El mensaje con que salió cada momento (para la guía). */
	private static final Map<String, String> textos = new java.util.HashMap<>();
	/** Momentos sin contador propio: cuándo se acaban (-1 = hasta DETENER). */
	private static final Map<String, Long> fin = new HashMap<>();
	/** Momentos con contador (gas, búnker): desde cuándo empieza el peligro. */
	private static final Map<String, Long> peligroEn = new HashMap<>();
	/** Si se lanzó uno sin contador ni momentos: sigue hasta DETENER. */
	private static boolean sinFin;
	private static Boolean regeneracionAntes;

	private static long inmuneHasta = -1L;
	/** Se quitó la música desde el panel: el resto del momento sigue sin ella. */
	private static boolean sinMusica;

	private MomentoPenis() {
	}

	/** Marca de los creepers que caen en los Momentos Peñis (no sueltan loot). */
	public static final String TAG_CREEPER = LluviaCreepers.TAG;

	/** Mientras se ve la cinemática nadie recibe daño (solo ese rato). */
	/** Inmunidad para todos durante unos ticks (las cinemáticas desde afuera). */
	public static void inmunizar(int ticks) {
		inmuneHasta = Math.max(inmuneHasta, tick + ticks);
	}

	/** Que el momento no termine antes de dentro de tantos ticks (la bomba soltada a mano necesita su radiación entera). */
	public static void alargar(String id, long ticks) {
		Long f = fin.get(id);
		if (f != null && f >= 0L) {
			fin.put(id, Math.max(f, tick + ticks));
		}
	}

	public static boolean inmunes() {
		return inmuneHasta >= 0L && tick < inmuneHasta;
	}

	public static boolean enMarcha() {
		return desde >= 0L;
	}

	public static boolean activo(String id) {
		return activos.contains(id);
	}

	/** El mensaje con que salió un momento (o el de por defecto). */
	public static String texto(String id) {
		String t = textos.get(id);
		if (t != null) {
			return t;
		}
		Momentos.Momento m = Momentos.de(id);
		return m == null ? "" : m.texto();
	}

	public static List<String> activos() {
		return List.copyOf(activos);
	}

	/**
	 * Los videos de Peña y Peñis de la entrada del Momento Peñis quedan fuera del juego (la música, el temblor y el tinte de la
	 * entrada siguen). Todo su código y sus datos siguen aquí: con true vuelven tal cual.
	 */
	public static final boolean VIDEOS = false;

	public static boolean conCielo() {
		return cieloDesde >= 0L;
	}

	/**
	 * La parte tras la ruleta. Para un solo jugador no hay cielo ni momentos (como en el prototipo). Encima de otro Momento
	 * Peñis sale la cinemática pero la música y el cielo siguen como estaban.
	 */
	public static Runnable secuencia(MinecraftServer server, String tit, String txt, String quien, List<ServerPlayerEntity> destino,
		boolean animacion, boolean cielo, List<String> momentos, int contador, String cine, Map<String, String> extra) {
		boolean todos = destino == null;
		int ticksCine = Cinematicas.ticks(cine);
		Runnable anuncio = () -> {
			if (txt != null) {
				Anuncios.anunciar(server, Color.ROJO, tit, txt, quien, destino);
				if (todos) {
					for (String id : momentos) {
						textos.put(id, txt);
					}
				}
			}
			if (todos) {
				empezar(server, momentos, contador, extra);
			}
		};
		return () -> {
			boolean encima = todos && enMarcha();
			if (todos) {
				// también encima de otro: la canción vuelve a empezar y el cielo sigue como está
				sinMusica = false;
			}
			boolean cieloNuevo = todos && cielo && cieloDesde < 0L && !Momentos.sinCielo(momentos) && !activos.contains(Momentos.LUNA);
			int espera = 0;
			if (animacion) {
				enviar(server, destino, new PenisS2C("animacion", todos ? 1 : 0, cine));
				if (todos) {
					musicaDesde = tick + TICKS_TEMA;
				}
				inmuneHasta = tick + ticksCine;
				espera = ticksCine;
			} else if (encima) {
				// sin animación: la canción empieza de nuevo ya
				musicaDesde = tick;
				todos(server, new PenisS2C("tema", 1));
			}
			if (cieloNuevo) {
				// el cielo se empieza a poner rojo junto con la cinemática, no después
				empezarCielo(server);
				espera = Math.max(espera, TICKS_CIELO);
			}
			if (espera > 0) {
				Anuncios.despues(espera, anuncio);
			} else {
				anuncio.run();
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
		if (cieloDesde >= 0L) {
			return;
		}
		abrir(server);
		cieloDesde = tick;
		if (musicaDesde < 0L) {
			// sin animación la canción empieza con el cielo
			musicaDesde = tick;
			if (!sinMusica) {
				todos(server, new PenisS2C("tema", 1));
			}
		}
		todos(server, new PenisS2C("cielo", 0));
	}

	/**
	 * Empieza los momentos elegidos. Si ya hay un Momento Peñis en marcha, los nuevos se suman a los que están (igual que el
	 * prototipo); al lanzar ya se revisó que no se repitan ni se contradigan.
	 */
	private static void empezar(MinecraftServer server, List<String> momentos, int contador, Map<String, String> extra) {
		Maldiciones.alEmpezar(momentos, extra);
		abrir(server);
		if (musicaDesde < 0L) {
			musicaDesde = tick;
			if (!sinMusica) {
				todos(server, new PenisS2C("tema", 0));
			}
		}
		for (String nuevo : momentos) {
			for (String viejo : new ArrayList<>(activos)) {
				// por si cambió algo mientras giraba la ruleta
				if (Momentos.chocan(viejo, nuevo)) {
					quitar(server, viejo);
				}
			}
		}
		boolean reloj = Momentos.conReloj(momentos);
		int segundos = contador <= 0 && reloj ? CONTADOR_DEFECTO : contador;
		long hasta = segundos > 0 ? tick + segundos * 20L : -1L;
		for (String id : momentos) {
			activos.add(id);
			Momentos.Momento m = Momentos.de(id);
			if (m != null && m.reloj()) {
				peligroEn.put(id, hasta >= 0L ? hasta : tick);
				fin.remove(id);
				if (Momentos.delBunker(id)) {
					// el búnker: la puerta se abre ya, se cierra al acabar el contador y el momento termina tras el tiempo cerrada
					MomentoBunker.empezar(server, id, segundos);
					fin.put(id, (hasta >= 0L ? hasta : tick) + (Momentos.BUNKER_BOMBA.equals(id) ? fabisafio.bunker.BombaNuclear.TICKS_TOTAL : TICKS_CERRADA));
				}
			} else if (Momentos.esMaldicion(id)) {
				fin.remove(id);
			} else {
				// con momentos de contador en el mismo lanzamiento, lo demás se acaba cuando empieza el peligro
				fin.put(id, hasta);
			}
		}
		if (segundos > 0) {
			finContador = hasta;
			todos(server, new PenisS2C("contador", segundos));
		} else if (momentos.isEmpty()) {
			sinFin = true;
		}
		Desafios.alEmpezar(server, momentos, segundos);
		if (momentos.contains(Momentos.CEGUERA_CREEPERS)) {
			// la primera ceguera es al momento
			proximaCeguera.clear();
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
		if (Momentos.delBunker(id)) {
			MomentoBunker.terminar(server, id);
		}
		activos.remove(id);
		textos.remove(id);
		fin.remove(id);
		peligroEn.remove(id);
		LluviaCreepers.parar(hayElectricos(), activos.contains(Momentos.TODOS_CREEPERS), activos.contains(Momentos.CREEPERS_NORMALES));
		if (Momentos.CEGUERA_CREEPERS.equals(id)) {
			proximaCeguera.clear();
		}
		if (Momentos.SIN_REGENERACION.equals(id)) {
			devolverRegeneracion(server);
		}
		Desafios.alQuitar(server, id);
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
		for (String id : activos) {
			if (Momentos.delBunker(id)) {
				MomentoBunker.terminar(server, id);
			}
			Desafios.alQuitar(server, id);
		}
		desde = -1L;
		musicaDesde = -1L;
		sinMusica = false;
		cieloDesde = -1L;
		finContador = -1L;
		sinFin = false;
		activos.clear();
		textos.clear();
		fin.clear();
		peligroEn.clear();
		proximaCeguera.clear();
		LluviaCreepers.limpiar();
		Maldiciones.limpiar();
		devolverRegeneracion(server);
		todos(server, new PenisS2C("contador", -1));
		todos(server, new PenisS2C("momentos", 0, ""));
		todos(server, new PenisS2C("cielo", -1));
		todos(server, new PenisS2C("activo", 0));
	}

	/** Quitar música (panel): la música y los efectos de pantalla; el cielo, la lluvia, el contador y los momentos siguen. */
	public static void quitarMusica(MinecraftServer server) {
		sinMusica = true;
		todos(server, new PenisS2C("silencio", 0));
	}

	/**
	 * Terminar el Momento Peñis desde el panel: como el final normal, sin cortar en seco. El cielo se despeja en reversa y
	 * la música se apaga con él (como en el prototipo); la cinemática sí se quita.
	 */
	public static void acabar(MinecraftServer server) {
		verdes.clear();
		inmuneHasta = -1L;
		todos(server, new PenisS2C("acabar", 0));
		terminar(server);
	}

	/** DETENER RULETA: corta todo, también la música y la animación que estén sonando. */
	public static void parar(MinecraftServer server) {
		terminar(server);
		verdes.clear();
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
		fin.clear();
		peligroEn.clear();
		sinFin = false;
		proximaCeguera.clear();
		LluviaCreepers.limpiar();
		Maldiciones.limpiar();
		verdes.clear();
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
		fabisafio.meteoritos.Meteoritos.alEntrar(p);
		fabisafio.supernova.Supernova.alEntrar(p);
		if (sinMusica) {
			ServerPlayNetworking.send(p, new PenisS2C("silencio", 0));
		}
	}

	public static void tick(MinecraftServer server) {
		tick++;
		if (!verdes.isEmpty() && tick >= (Long) verdes.get(0)[0] && !Anuncios.ocupado()) {
			Object[] v = verdes.remove(0);
			Anuncios.lanzar(server, Color.VERDE, (String) v[1], null, (String) v[2], false, null, () -> {
				// si ya no queda nada en marcha, se termina (cielo y música incluidos)
				if (desde >= 0L && activos.isEmpty() && finContador < 0L && !sinFin) {
					terminar(server);
				}
			});
		}
		if (desde < 0L) {
			return;
		}
		boolean acaboContador = finContador >= 0L && tick >= finContador;
		if (acaboContador) {
			finContador = -1L;
		}
		boolean cambio = false;
		for (String id : new ArrayList<>(activos)) {
			Long f = fin.get(id);
			if (f != null && f >= 0L && tick >= f) {
				quitar(server, id);
				cambio = true;
			}
		}
		if (cambio) {
			sincronizar(server);
		}
		// cuando ya no queda nada (ni contador pendiente) se termina todo: cielo y música
		if ((acaboContador || cambio) && activos.isEmpty() && finContador < 0L && !sinFin) {
			terminar(server);
			return;
		}
		LluviaCreepers.tick();
		if (activos.isEmpty()) {
			return;
		}
		boolean electricos = hayElectricos(), fabisafio = activos.contains(Momentos.TODOS_CREEPERS), normales = activos.contains(Momentos.CREEPERS_NORMALES);
		boolean ceguera = activos.contains(Momentos.CEGUERA_CREEPERS);
		for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
			if (!p.isAlive() || p.isCreative() || p.isSpectator()) {
				continue;
			}
			if (electricos || fabisafio || normales) {
				LluviaCreepers.jugador(p, tick, electricos, fabisafio, normales);
			}
			if (ceguera) {
				ceguera(p);
			}
			if (tick % 20L == 0L) {
				gas(p);
			}
			if (tick % 5L == 0L && activos.contains(Momentos.LUNA)) {
				luna(server, p);
			}
			Desafios.jugador(p, tick, activos);
		}
	}

	private static boolean peligro(String id) {
		Long t = peligroEn.get(id);
		return t != null && tick >= t;
	}

	private static void gas(ServerPlayerEntity p) {
		double y = p.getY();
		if (peligro(Momentos.GAS_ARRIBA) && y < CAPA_ARRIBA || peligro(Momentos.GAS_ABAJO) && y >= CAPA_ABAJO) {
			p.timeUntilRegen = 0;
			p.damage(Danos.letal(p, "gas", " murió por el Gas Tóxico de Peñis"), DANO_GAS);
		}
	}

	private static boolean hayElectricos() {
		for (String id : activos) {
			if (Momentos.conCreepers(id)) {
				return true;
			}
		}
		return false;
	}

	/** Ceguera a ratos, seguido y al azar. */
	private static void ceguera(ServerPlayerEntity p) {
		Long en = proximaCeguera.get(p.getUuid());
		if (en != null && tick < en) {
			return;
		}
		int dura = CEGUERA_MIN + p.getRandom().nextInt(CEGUERA_MAX - CEGUERA_MIN + 1);
		p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, dura, 0, false, false, true));
		proximaCeguera.put(p.getUuid(), tick + dura + CEGUERA_PAUSA_MIN + p.getRandom().nextInt(CEGUERA_PAUSA_MAX - CEGUERA_PAUSA_MIN + 1));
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
			Maldiciones.caer(p, Momentos.LUNA);
		}
	}

	/** Alguien cayó en una maldición: se acaba, muere y en un rato sale la ruleta verde. */
	static void maldito(ServerPlayerEntity p, String id, String muerte, String verde) {
		MinecraftServer server = p.getServer();
		if (server == null) {
			return;
		}
		quitar(server, id);
		sincronizar(server);
		p.damage(Danos.letal(p, "maldicion", muerte), Float.MAX_VALUE);
		verdes.add(new Object[] {tick + LUNA_RULETA, p.getGameProfile().getName(), verde});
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
