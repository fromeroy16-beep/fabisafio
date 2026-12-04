package fabisafio.economia.mesa;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

/** La partida de un jugador en una mesa (en la memoria del servidor; lo apostado queda anotado en Saldos). */
final class Sesion {
	final MinecraftServer server;
	final UUID jugador;
	final JuegoMesa juego;
	BlockPos pos;
	/** Paga con monedas en vez de con el saldo. */
	boolean fisico;
	long ultimo;
	/** Un mensaje corto para mostrar en la pantalla (se manda una sola vez). */
	String aviso = "";
	Partida partida;

	Sesion(MinecraftServer server, UUID jugador, JuegoMesa juego, BlockPos pos) {
		this.server = server;
		this.jugador = jugador;
		this.juego = juego;
		this.pos = pos;
	}
}
