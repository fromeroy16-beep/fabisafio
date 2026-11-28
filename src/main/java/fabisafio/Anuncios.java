package fabisafio;

import fabisafio.red.AvisoS2C;
import fabisafio.red.RuletaS2C;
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

	private Anuncios() {
	}

	public static boolean ocupado() {
		return en >= 0L;
	}

	public static void lanzar(MinecraftServer server, Color c, String quienLanza, String tit, String txt, boolean mini, List<ServerPlayerEntity> destino,
		Runnable accion) {
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		RuletaS2C p = new RuletaS2C(c.ordinal(), rnd.nextFloat() * 360.0F, 0, (rnd.nextFloat() * 2.0F - 1.0F) * 15.0F, quienLanza, mini);
		color = c;
		titulo = tit;
		texto = txt;
		quien = quienLanza;
		para = destino == null ? null : destino.stream().map(ServerPlayerEntity::getUuid).toList();
		alAnunciar = accion;
		en = tick + TICKS_MENSAJE;
		enviar(server, p);
	}

	public static void parar(MinecraftServer server) {
		en = -1L;
		alAnunciar = null;
		enviar(server, new AvisoS2C(2, 0, "", "", ""));
		para = null;
	}

	public static void tick(MinecraftServer server) {
		tick++;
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
