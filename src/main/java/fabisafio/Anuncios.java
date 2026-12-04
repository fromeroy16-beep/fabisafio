package fabisafio;

import fabisafio.red.AvisoS2C;
import fabisafio.red.RuletaS2C;
import fabisafio.red.BaileS2C;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Gira la ruleta y, cuando termina, saca el anuncio en el chat y en el aviso de pantalla. */
public final class Anuncios {
	/** Ticks entre el inicio de la ruleta y el anuncio (lo que dura la animación + 1 s). */
	public static final int TICKS_MENSAJE = 280;

	private static long tick;
	private static long en = -1L;
	private static Color color;
	private static String titulo;
	private static String texto;
	private static String quien = "";
	private static List<UUID> para;
	private static Runnable alAnunciar;
	/** Cosas que pasan más tarde (el mensaje y la misión después del baile). */
	private static final List<Object[]> despues = new ArrayList<>();
	/** Ticks entre el baile Chamis y el mensaje (igual que el prototipo). */
	public static final int TICKS_BAILE = 370;

	private Anuncios() {
	}

	/** La ruleta está girando: todavía no se anuncia lo que salió. */
	public static boolean girando() {
		return en >= 0L;
	}

	public static boolean ocupado() {
		return en >= 0L || !despues.isEmpty();
	}

	public static void despues(int ticks, Runnable r) {
		despues.add(new Object[] {tick + ticks, r});
	}

	/** Manda el baile a todos: quien lanza abre y los demás (hasta 16, repitiendo si hay pocos) van barajados. */
	public static void baile(MinecraftServer server, String abre) {
		List<String> conectados = new ArrayList<>();
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			conectados.add(p.getGameProfile().getName());
		}
		if (conectados.isEmpty()) {
			conectados.add(abre);
		}
		List<String> nombres = new ArrayList<>();
		while (nombres.size() < 16) {
			List<String> tanda = new ArrayList<>(conectados);
			Collections.shuffle(tanda);
			for (String n : tanda) {
				if (nombres.size() < 16) {
					nombres.add(n);
				}
			}
		}
		BaileS2C p = new BaileS2C(abre, nombres);
		for (ServerPlayerEntity j : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(j, p);
		}
	}

	/** Mensaje en el chat y en el aviso de pantalla para todos. */
	public static void anunciar(MinecraftServer server, Color c, String tit, String txt, String quienLanza) {
		anunciar(server, c, tit, txt, quienLanza, null);
	}

	/** Igual, solo para los de la lista (null = todos). */
	public static void anunciar(MinecraftServer server, Color c, String tit, String txt, String quienLanza, List<ServerPlayerEntity> destino) {
		if (txt == null || txt.isBlank()) {
			return;
		}
		AvisoS2C aviso = new AvisoS2C(0, c.ordinal(), tit == null ? "" : tit, txt, quienLanza);
		Text m = Mensajes.anuncio(c, tit, txt, quienLanza);
		for (ServerPlayerEntity p : destino == null ? server.getPlayerManager().getPlayerList() : destino) {
			if (p.isDisconnected()) {
				continue;
			}
			ServerPlayNetworking.send(p, aviso);
			p.sendMessage(m);
		}
	}

	public static void lanzar(MinecraftServer server, Color c, String quienLanza, String tit, String txt, boolean mini, List<ServerPlayerEntity> destino,
		Runnable accion) {
		lanzar(server, c, quienLanza, tit, txt, mini, destino, accion, 0, "");
	}

	public static void lanzar(MinecraftServer server, Color c, String quienLanza, String tit, String txt, boolean mini, List<ServerPlayerEntity> destino,
		Runnable accion, int secuencia, String cine) {
		// al anunciarse lo que salió, se pagan las apuestas al color (la ruleta chica no cuenta)
		Runnable accionFinal = mini ? accion : () -> {
			fabisafio.economia.mesa.Apuestas.resolverColor(server, c);
			if (accion != null) {
				accion.run();
			}
		};
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		RuletaS2C p = new RuletaS2C(c.ordinal(), rnd.nextFloat() * 360.0F, 0, (rnd.nextFloat() * 2.0F - 1.0F) * 15.0F, quienLanza, mini,
			secuencia, cine == null ? "" : cine);
		color = c;
		titulo = tit;
		texto = txt;
		quien = quienLanza;
		para = destino == null ? null : destino.stream().map(ServerPlayerEntity::getUuid).toList();
		alAnunciar = accionFinal;
		en = tick + TICKS_MENSAJE;
		enviar(server, p);
	}

	/** La última ruleta lanzada fue la roja y todavía queda algo de ella por pasar. */
	public static boolean esRojo() {
		return color == Color.ROJO && ocupado();
	}

	public static void parar(MinecraftServer server) {
		en = -1L;
		alAnunciar = null;
		despues.clear();
		enviar(server, new AvisoS2C(2, 0, "", "", ""));
		para = null;
	}

	public static void tick(MinecraftServer server) {
		tick++;
		if (!despues.isEmpty()) {
			List<Runnable> listos = new ArrayList<>();
			for (Iterator<Object[]> it = despues.iterator(); it.hasNext();) {
				Object[] d = it.next();
				if (tick >= (Long) d[0]) {
					it.remove();
					listos.add((Runnable) d[1]);
				}
			}
			listos.forEach(Runnable::run);
		}
		if (en >= 0L && tick >= en) {
			en = -1L;
			Runnable accion = alAnunciar;
			alAnunciar = null;
			if (texto != null && !texto.isBlank()) {
				enviar(server, new AvisoS2C(0, color.ordinal(), titulo == null ? "" : titulo, texto, quien));
				Text m = Mensajes.anuncio(color, titulo, texto, quien);
				for (ServerPlayerEntity p : destinos(server)) {
					p.sendMessage(m);
				}
			}
			if (accion != null) {
				accion.run();
			}
		}
	}

	private static List<ServerPlayerEntity> destinos(MinecraftServer server) {
		if (para == null) {
			return server.getPlayerManager().getPlayerList();
		}
		return para.stream().map(id -> server.getPlayerManager().getPlayer(id)).filter(p -> p != null).toList();
	}

	private static void enviar(MinecraftServer server, CustomPayload p) {
		for (ServerPlayerEntity j : destinos(server)) {
			ServerPlayNetworking.send(j, p);
		}
	}
}
