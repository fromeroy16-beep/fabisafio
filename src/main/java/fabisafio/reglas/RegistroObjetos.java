package fabisafio.reglas;

import fabisafio.Fabisafio;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/**
 * Registro de objetos que sueltan y que recogen los jugadores que el dueño elige vigilar. Los eventos seguidos del mismo objeto
 * se juntan en una sola línea (picar un bloque no llena el registro). Se guarda en fabisafio_registro/objetos_AAAA-MM-DD.log,
 * se puede ver en el panel de reglas y, si está encendido "en vivo", le llega al dueño por el chat.
 */
public final class RegistroObjetos {
	private static final int GUARDADAS = 200;
	private static final int QUIETO = 20;
	private static final int MAXIMO_ESPERA = 100;
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final Map<String, Pendiente> PENDIENTES = new LinkedHashMap<>();
	private static final Deque<String> RECIENTES = new ArrayDeque<>();

	private static final class Pendiente {
		final String jugador;
		final String accion;
		final String id;
		final BlockPos pos;
		int cantidad;
		long primero;
		long ultimo;

		Pendiente(String jugador, String accion, String id, BlockPos pos, long ahora) {
			this.jugador = jugador;
			this.accion = accion;
			this.id = id;
			this.pos = pos;
			this.primero = ahora;
			this.ultimo = ahora;
		}
	}

	private RegistroObjetos() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(RegistroObjetos::tick);
	}

	/** Si se anota lo que hace este jugador. */
	public static boolean vigila(ServerPlayerEntity p) {
		for (String n : Reglas.datos().vigilados) {
			if (n.equalsIgnoreCase(p.getGameProfile().getName())) {
				return true;
			}
		}
		return false;
	}

	public static void solto(ServerPlayerEntity p, ItemStack pila) {
		anotar(p, p.isAlive() ? "soltó" : "dejó al morir", pila, pila.getCount());
	}

	public static void agarro(ServerPlayerEntity p, ItemStack pila, int cantidad) {
		anotar(p, "agarró", pila, cantidad);
	}

	private static void anotar(ServerPlayerEntity p, String accion, ItemStack pila, int cantidad) {
		if (pila.isEmpty() || cantidad <= 0 || !vigila(p)) {
			return;
		}
		String id = Registries.ITEM.getId(pila.getItem()).toString();
		String nombre = p.getGameProfile().getName();
		long ahora = p.getServer().getTicks();
		String clave = nombre + "|" + accion + "|" + id;
		Pendiente e = PENDIENTES.get(clave);
		if (e == null) {
			e = new Pendiente(nombre, accion, id, p.getBlockPos(), ahora);
			PENDIENTES.put(clave, e);
		}
		e.cantidad += cantidad;
		e.ultimo = ahora;
	}

	private static void tick(MinecraftServer s) {
		if ((s.getTicks() % 10) != 0 || PENDIENTES.isEmpty()) {
			return;
		}
		long ahora = s.getTicks();
		for (Iterator<Pendiente> it = PENDIENTES.values().iterator(); it.hasNext();) {
			Pendiente e = it.next();
			if (ahora - e.ultimo >= QUIETO || ahora - e.primero >= MAXIMO_ESPERA) {
				it.remove();
				escribir(s, e);
			}
		}
	}

	private static void escribir(MinecraftServer s, Pendiente e) {
		String linea = LocalTime.now().format(HORA) + " " + e.jugador + " " + e.accion + " " + e.cantidad + "× " + e.id
			+ " (" + e.pos.getX() + " " + e.pos.getY() + " " + e.pos.getZ() + ")";
		RECIENTES.addFirst(linea);
		while (RECIENTES.size() > GUARDADAS) {
			RECIENTES.removeLast();
		}
		try {
			Path carpeta = FabricLoader.getInstance().getGameDir().resolve("fabisafio_registro");
			Files.createDirectories(carpeta);
			Files.writeString(carpeta.resolve("objetos_" + LocalDate.now() + ".log"), linea + System.lineSeparator(), StandardCharsets.UTF_8,
				StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException ex) {
			Fabisafio.LOG.error("[registro] no se pudo guardar el registro de objetos", ex);
		}
		if (Reglas.datos().enVivo) {
			ServerPlayerEntity dueno = s.getPlayerManager().getPlayer(Reglas.datos().dueno);
			if (dueno != null) {
				dueno.sendMessage(Text.literal(linea).formatted(Formatting.GRAY), false);
			}
		}
	}

	/** Las últimas líneas, la más nueva primero (para la pantalla del panel). */
	public static List<String> recientes() {
		return new ArrayList<>(RECIENTES);
	}
}
