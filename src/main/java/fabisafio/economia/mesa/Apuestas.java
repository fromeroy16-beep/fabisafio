package fabisafio.economia.mesa;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import fabisafio.economia.Cuenta;
import fabisafio.economia.Pago;
import fabisafio.economia.Saldos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Las mesas de apuestas: sesiones, cobro y pago. Todo se decide aquí; la pantalla del jugador solo dibuja
 * lo que llega y pide acciones.
 */
public final class Apuestas {
	/** Sin hacer nada tanto tiempo (3 min) con plata en juego, se resuelve sola. */
	private static final long OCIO = 3600L;
	private static final double DISTANCIA2 = 64.0;
	private static final Gson GSON = new Gson();
	private static final Map<UUID, Sesion> SESIONES = new HashMap<>();
	private static long reloj;
	/** Mensajes que salen cuando termina algo que el jugador estaba mirando (el resultado de un giro). */
	private static final List<Aviso> AVISOS = new ArrayList<>();

	private record Aviso(long cuando, UUID jugador, String texto, boolean bueno) {
	}

	/** Cuántas partidas lleva un jugador en un juego y, si llegó al máximo, hasta cuándo espera (en ticks del reloj de las mesas). */
	private static final class Cupo {
		int jugadas;
		long hasta;
	}

	private static final Map<UUID, Map<JuegoMesa, Cupo>> CUPOS = new HashMap<>();

	private Apuestas() {
	}

	public static void registrar() {
		MesaRed.registrarTipos();
		ServerPlayNetworking.registerGlobalReceiver(MesaRed.AccionC2S.ID, (m, ctx) -> accion(ctx.player(), m));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			SESIONES.clear();
			AVISOS.clear();
			CUPOS.clear();
			JuegoRuletaRusa.reiniciar();
			Saldos.get(s).devolverPendientes();
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> cerrar(h.player.getUuid()));
		ServerTickEvents.END_SERVER_TICK.register(Apuestas::tick);
	}

	/** La ruleta anunció su color: se pagan o se pierden las apuestas al color. */
	public static void resolverColor(MinecraftServer server, fabisafio.Color color) {
		JuegoColor.resolver(server, color);
	}

	// ---- abrir y recibir acciones ----

	public static void abrir(ServerPlayerEntity p, net.minecraft.util.math.BlockPos pos, JuegoMesa juego) {
		if (!juego.disponible) {
			p.sendMessage(net.minecraft.text.Text.literal(juego.nombre + ": esta mesa abre pronto").formatted(net.minecraft.util.Formatting.GOLD), true);
			return;
		}
		Sesion s = SESIONES.get(p.getUuid());
		if (s != null && s.juego != juego) {
			// se fue a otra mesa con una jugada a medias: se cierra la anterior
			cerrar(p.getUuid());
			s = null;
		}
		if (s == null) {
			s = new Sesion(p.getServer(), p.getUuid(), juego, pos);
			s.partida = nueva(s);
			s.fisico = Pago.monedaEnMano(p);
			SESIONES.put(p.getUuid(), s);
		} else {
			s.pos = pos;
			if (!s.partida.enCurso()) {
				s.fisico = Pago.monedaEnMano(p);
			}
		}
		s.ultimo = reloj;
		enviar(p, s, true);
	}

	private static Partida nueva(Sesion s) {
		return switch (s.juego) {
			case MONEDA -> new JuegoMoneda(s);
			case DADOS -> new JuegoDados(s);
			case COLOR -> new JuegoColor(s);
			case BLACKJACK -> new JuegoBlackjack(s);
			case RULETA -> new JuegoRuleta(s);
			case RULETA_RUSA -> new JuegoRuletaRusa(s);
			default -> throw new IllegalStateException("juego sin abrir: " + s.juego);
		};
	}

	private static void accion(ServerPlayerEntity p, MesaRed.AccionC2S m) {
		Sesion s = SESIONES.get(p.getUuid());
		if (s == null) {
			// la sesión se limpió por inactividad pero la pantalla seguía abierta: se vuelve a abrir si sigue frente a la mesa
			if (!(p.getServerWorld().getBlockState(m.pos()).getBlock() instanceof MesaBloque b) || !b.juego.disponible
				|| p.squaredDistanceTo(Vec3d.ofCenter(m.pos())) > DISTANCIA2) {
				return;
			}
			s = new Sesion(p.getServer(), p.getUuid(), b.juego, m.pos());
			s.partida = nueva(s);
			s.fisico = Pago.monedaEnMano(p);
			SESIONES.put(p.getUuid(), s);
		} else if (!s.pos.equals(m.pos())) {
			return;
		}
		if (!valida(p, s)) {
			cerrar(p.getUuid());
			return;
		}
		s.ultimo = reloj;
		s.aviso = "";
		String a = m.accion() == null ? "" : m.accion().trim();
		if (a.equals("modo")) {
			// cambia entre pagar con saldo o con monedas (no se puede con una jugada a medias)
			if (s.partida.enCurso()) {
				s.aviso = "Termina la jugada primero";
			} else {
				s.fisico = !s.fisico;
			}
		} else {
			s.partida.accion(p, a);
		}
		enviar(p, s, false);
	}

	/** El jugador sigue cerca de una mesa de ese juego. */
	private static boolean valida(ServerPlayerEntity p, Sesion s) {
		return !p.isDisconnected() && p.squaredDistanceTo(Vec3d.ofCenter(s.pos)) <= DISTANCIA2
			&& p.getServerWorld().getBlockState(s.pos).getBlock() instanceof MesaBloque b && b.juego == s.juego;
	}

	// ---- estado hacia la pantalla ----

	static void enviar(ServerPlayerEntity p, Sesion s, boolean abrir) {
		ConfigApuestas cfg = ArchivoApuestas.get();
		ConfigApuestas.Limites l = cfg.de(s.juego);
		JsonObject o = new JsonObject();
		o.addProperty("saldo", Cuenta.saldo(p));
		o.addProperty("monedas", Pago.enInventario(p));
		o.addProperty("fisico", s.fisico);
		o.addProperty("min", l.min);
		o.addProperty("max", l.max);
		o.addProperty("op", p.hasPermissionLevel(2));
		o.addProperty("aviso", s.aviso);
		s.aviso = "";
		s.partida.estado(o, p);
		ServerPlayNetworking.send(p, new MesaRed.EstadoS2C(s.pos, s.juego.id, abrir, GSON.toJson(o)));
	}

	/** Refresca la pantalla abierta de todos los que apuestan al color (cuando la ruleta ya pagó). */
	static void refrescarColor(MinecraftServer server) {
		for (Sesion s : new ArrayList<>(SESIONES.values())) {
			if (s.juego == JuegoMesa.COLOR) {
				ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.jugador);
				if (p != null) {
					enviar(p, s, false);
				}
			}
		}
	}

	// ---- plata ----

	static long disponible(ServerPlayerEntity p, Sesion s) {
		return s.fisico ? Pago.enInventario(p) : Cuenta.saldo(p);
	}

	/** Revisa los límites de la mesa; devuelve el mensaje si no pasa o null. */
	static String revisar(Sesion s, long monto) {
		ConfigApuestas.Limites l = ArchivoApuestas.get().de(s.juego);
		if (monto < l.min) {
			return "Apuesta mínima: " + l.min;
		}
		if (monto > l.max) {
			return "Apuesta máxima: " + l.max;
		}
		return null;
	}

	/** Cobra lo apostado (queda anotado como pendiente hasta que se cierre la jugada). false si no alcanza. */
	static boolean cobrar(Sesion s, ServerPlayerEntity p, long monto) {
		if (monto <= 0L) {
			return false;
		}
		if (disponible(p, s) < monto) {
			s.aviso = s.fisico ? "No te alcanzan las monedas" : "Saldo insuficiente";
			return false;
		}
		boolean ok = s.fisico ? Pago.cobrar(p, monto) : Cuenta.restar(p, monto);
		if (!ok) {
			s.aviso = s.fisico ? "No te alcanzan las monedas" : "Saldo insuficiente";
			return false;
		}
		Saldos.get(s.server).sumarPendiente(s.jugador, monto);
		return true;
	}

	/** Revisa límites y cobra una apuesta simple; cuenta como una partida del juego. */
	static boolean apostar(Sesion s, ServerPlayerEntity p, long monto) {
		String error = revisar(s, monto);
		if (error != null) {
			s.aviso = error;
			return false;
		}
		return cobrarPartida(s, p, monto);
	}

	/** Cobra el inicio de una partida (cuenta una de las permitidas por tanda); false si debe esperar o no alcanza. */
	static boolean cobrarPartida(Sesion s, ServerPlayerEntity p, long monto) {
		Cupo cupo = CUPOS.computeIfAbsent(s.jugador, k -> new HashMap<>()).computeIfAbsent(s.juego, k -> new Cupo());
		ConfigApuestas cfg = ArchivoApuestas.get();
		if (cupo.jugadas >= cfg.partidasMax) {
			if (reloj < cupo.hasta) {
				long seg = (cupo.hasta - reloj + 19L) / 20L;
				s.aviso = "Espera " + seg / 60L + ":" + String.format("%02d", seg % 60L) + " para volver a jugar";
				return false;
			}
			cupo.jugadas = 0;
		}
		if (!cobrar(s, p, monto)) {
			return false;
		}
		cupo.jugadas++;
		if (cupo.jugadas >= cfg.partidasMax) {
			cupo.hasta = reloj + cfg.esperaMin * 1200L;
		}
		return true;
	}

	/** Cierra la parte apostada de una jugada y paga lo que le toca (p puede ser null si ya no está). */
	static void liquidar(Sesion s, ServerPlayerEntity p, long apostado, long recibido) {
		Saldos.get(s.server).sumarPendiente(s.jugador, -apostado);
		pagar(s, p, recibido);
		String nombre = p != null ? p.getName().getString() : s.jugador.toString();
		Registro.anotar(nombre, s.juego, apostado, recibido);
	}

	static void pagar(Sesion s, ServerPlayerEntity p, long monto) {
		if (monto <= 0L) {
			return;
		}
		if (s.fisico && p != null && !p.isDisconnected()) {
			Pago.dar(p, monto);
		} else {
			Cuenta.sumar(s.server, s.jugador, monto);
		}
	}

	static long monto(String s) {
		if (s == null || s.isEmpty() || s.length() > 12) {
			return -1L;
		}
		for (int i = 0; i < s.length(); i++) {
			if (s.charAt(i) < '0' || s.charAt(i) > '9') {
				return -1L;
			}
		}
		return Long.parseLong(s);
	}

	// ---- cerrar sesiones ----

	private static void cerrar(UUID id) {
		Sesion s = SESIONES.remove(id);
		if (s != null && s.partida.enCurso()) {
			s.partida.abandonar();
		}
	}

	/** Dentro de {@code ticks} le llega al jugador este mensaje sobre la barra de objetos. */
	static void avisarDespues(UUID jugador, int ticks, String texto, boolean bueno) {
		AVISOS.add(new Aviso(reloj + ticks, jugador, texto, bueno));
	}

	private static void tick(MinecraftServer server) {
		reloj++;
		if (!AVISOS.isEmpty()) {
			for (Iterator<Aviso> it = AVISOS.iterator(); it.hasNext();) {
				Aviso a = it.next();
				if (a.cuando() <= reloj) {
					it.remove();
					ServerPlayerEntity p = server.getPlayerManager().getPlayer(a.jugador());
					if (p != null) {
						p.sendMessage(net.minecraft.text.Text.literal(a.texto()).formatted(a.bueno() ? net.minecraft.util.Formatting.GREEN : net.minecraft.util.Formatting.RED), true);
					}
				}
			}
		}
		if (reloj % 20L != 0L || SESIONES.isEmpty()) {
			return;
		}
		List<UUID> cerrar = new ArrayList<>();
		for (Iterator<Sesion> it = SESIONES.values().iterator(); it.hasNext();) {
			Sesion s = it.next();
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.jugador);
			boolean lejos = p == null || p.squaredDistanceTo(Vec3d.ofCenter(s.pos)) > DISTANCIA2 * 2.0 || !valida(p, s);
			boolean dormido = reloj - s.ultimo > OCIO;
			if (lejos || dormido) {
				cerrar.add(s.jugador);
			}
		}
		for (UUID id : cerrar) {
			cerrar(id);
		}
	}
}
