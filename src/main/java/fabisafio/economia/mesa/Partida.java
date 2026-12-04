package fabisafio.economia.mesa;

import com.google.gson.JsonObject;
import net.minecraft.server.network.ServerPlayerEntity;

/** Lo que cada juego sabe hacer: recibir acciones, contar su estado y cerrarse solo si el jugador se va. */
abstract class Partida {
	protected final Sesion ses;

	Partida(Sesion ses) {
		this.ses = ses;
	}

	abstract void accion(ServerPlayerEntity p, String accion);

	/** Agrega al JSON lo propio del juego. */
	abstract void estado(JsonObject o, ServerPlayerEntity p);

	/** Hay plata apostada en una jugada que no terminó. */
	boolean enCurso() {
		return false;
	}

	/** El jugador se fue (o se quedó dormido): se resuelve lo que quedó a medias de la forma menos mala para él. */
	void abandonar() {
	}
}
