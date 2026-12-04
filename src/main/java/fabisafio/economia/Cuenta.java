package fabisafio.economia;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Todo lo que toca el saldo pasa por aquí: sumar, restar y avisar al jugador. */
public final class Cuenta {
	private Cuenta() {
	}

	public static long saldo(MinecraftServer server, UUID jugador) {
		return Saldos.get(server).saldo(jugador);
	}

	public static long saldo(ServerPlayerEntity jugador) {
		return saldo(jugador.getServer(), jugador.getUuid());
	}

	/** Suma al saldo. false (sin cambiar nada) si pasaría del máximo. */
	public static boolean sumar(ServerPlayerEntity jugador, long cantidad) {
		return sumar(jugador.getServer(), jugador.getUuid(), cantidad);
	}

	/** Igual, para quien puede estar desconectado (avisa si está en línea). */
	public static boolean sumar(MinecraftServer server, UUID id, long cantidad) {
		if (cantidad < 0L) {
			return false;
		}
		Saldos s = Saldos.get(server);
		long actual = s.saldo(id);
		if (actual + cantidad > Fabitas.MAXIMO) {
			return false;
		}
		s.poner(id, actual + cantidad);
		ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
		if (p != null) {
			enviar(p);
		}
		return true;
	}

	/** Resta del saldo. false (sin cambiar nada) si no alcanza. */
	public static boolean restar(ServerPlayerEntity jugador, long cantidad) {
		if (cantidad < 0L) {
			return false;
		}
		Saldos s = Saldos.get(jugador.getServer());
		long actual = s.saldo(jugador.getUuid());
		if (actual < cantidad) {
			return false;
		}
		s.poner(jugador.getUuid(), actual - cantidad);
		enviar(jugador);
		return true;
	}

	public static void enviar(ServerPlayerEntity jugador) {
		ServerPlayNetworking.send(jugador, new CajeroRed.SaldoS2C(saldo(jugador)));
	}
}
