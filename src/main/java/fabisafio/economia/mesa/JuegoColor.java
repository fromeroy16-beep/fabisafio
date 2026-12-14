package fabisafio.economia.mesa;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fabisafio.Color;
import fabisafio.economia.Cuenta;
import fabisafio.economia.Pago;
import fabisafio.economia.Economia;
import fabisafio.economia.Saldos;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Color de la próxima ruleta: se apuesta a un color y se espera. Las apuestas quedan guardadas en Saldos
 * hasta que se anuncia lo que salió. Los operadores no pueden apostar (ellos eligen el color).
 */
final class JuegoColor extends Partida {
	static final int MAX_APUESTAS = 16;

	JuegoColor(Sesion ses) {
		super(ses);
	}

	private List<Saldos.ApuestaColor> mias() {
		List<Saldos.ApuestaColor> l = new ArrayList<>();
		for (Saldos.ApuestaColor a : Saldos.get(ses.server).colores()) {
			if (a.jugador().equals(ses.jugador)) {
				l.add(a);
			}
		}
		return l;
	}

	@Override
	void accion(ServerPlayerEntity p, String accion) {
		String[] t = accion.split(":");
		Saldos saldos = Saldos.get(ses.server);
		if (t.length == 3 && t[0].equals("apostar")) {
			if (p.hasPermissionLevel(2)) {
				ses.aviso = "Los operadores no pueden apostar aquí";
				return;
			}
			if (fabisafio.Anuncios.girando()) {
				ses.aviso = "La ruleta está girando: espera a que termine";
				return;
			}
			long c = Apuestas.monto(t[1]);
			long monto = Apuestas.monto(t[2]);
			if (c < 0L || c >= 8L) {
				return;
			}
			List<Saldos.ApuestaColor> previas = mias();
			if (!previas.isEmpty() && previas.get(0).color() != (int) c) {
				ses.aviso = "Solo un color a la vez: retira tu apuesta para cambiar";
				return;
			}
			if (previas.size() >= MAX_APUESTAS) {
				ses.aviso = "Máximo " + MAX_APUESTAS + " apuestas a la vez";
				return;
			}
			if (!Apuestas.apostar(ses, p, monto)) {
				return;
			}
			// la apuesta se queda en la lista de colores (no en pendientes): dura hasta que gire la ruleta
			saldos.sumarPendiente(ses.jugador, -monto);
			saldos.agregarColor(new Saldos.ApuestaColor(ses.jugador, (int) c, monto));
		} else if (t.length == 2 && t[0].equals("retirar")) {
			if (fabisafio.Anuncios.girando()) {
				ses.aviso = "La ruleta está girando: ya no se puede retirar";
				return;
			}
			long n = Apuestas.monto(t[1]);
			List<Saldos.ApuestaColor> mias = mias();
			if (n < 0L || n >= mias.size()) {
				return;
			}
			Saldos.ApuestaColor a = mias.get((int) n);
			if (saldos.quitarColor(a)) {
				// el dinero vuelve en monedas
				ServerPlayerEntity yo = ses.server.getPlayerManager().getPlayer(ses.jugador);
				if (yo != null) {
					Pago.dar(yo, a.monto());
				} else {
					Cuenta.sumar(ses.server, ses.jugador, a.monto());
				}
			}
		}
	}

	@Override
	void estado(JsonObject o, ServerPlayerEntity p) {
		JsonArray lista = new JsonArray();
		for (Saldos.ApuestaColor a : mias()) {
			JsonObject e = new JsonObject();
			e.addProperty("color", a.color());
			e.addProperty("monto", a.monto());
			lista.add(e);
		}
		o.add("apuestas", lista);
		JsonArray pagos = new JsonArray();
		for (int v : ArchivoApuestas.get().color) {
			pagos.add(v);
		}
		o.add("pagos", pagos);
		o.addProperty("girando", fabisafio.Anuncios.girando());
	}

	/** La ruleta anunció su color: se pagan o se pierden todas las apuestas. */
	public static void resolver(MinecraftServer server, Color color) {
		Saldos saldos = Saldos.get(server);
		List<Saldos.ApuestaColor> todas = saldos.tomarColores();
		if (todas.isEmpty()) {
			return;
		}
		ConfigApuestas cfg = ArchivoApuestas.get();
		for (Saldos.ApuestaColor a : todas) {
			boolean gana = a.color() == color.ordinal();
			long recibido = gana ? ConfigApuestas.pago(a.monto(), cfg.color[a.color()]) : 0L;
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(a.jugador());
			// el premio llega en monedas; si no está conectado, queda guardado en su banco
			if (recibido > 0L && (p == null || p.isDisconnected())) {
				Cuenta.sumar(server, a.jugador(), recibido);
			} else if (recibido > 0L) {
				Pago.dar(p, recibido);
			}
			Registro.anotar(p != null ? p.getName().getString() : a.jugador().toString(), JuegoMesa.COLOR, a.monto(), recibido);
			if (p != null) {
				Text t = gana
					? Text.literal("Ganaste " + Economia.formato(recibido) + " fabitas: salió el " + color.id + ".").formatted(Formatting.GOLD)
					: Text.literal("Perdiste " + Economia.formato(a.monto()) + " fabitas: apostaste al " + Color.byIndex(a.color()).id + " y salió el " + color.id + ".")
						.formatted(Formatting.GRAY);
				p.sendMessage(t, false);
			}
		}
		Apuestas.refrescarColor(server);
	}
}
