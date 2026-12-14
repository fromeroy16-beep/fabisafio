package fabisafio.economia;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Ingresar y sacar monedas: lo decide el servidor, la pantalla solo pide. */
public final class CajeroServidor {
	public static final int MAX_POR_MONEDA = 99;

	private CajeroServidor() {
	}

	private static void responder(ServerPlayerEntity jugador, boolean ok, String clave) {
		ServerPlayNetworking.send(jugador, new CajeroRed.RespuestaS2C(ok, clave));
	}

	public static void accion(ServerPlayerEntity jugador, CajeroRed.AccionC2S m) {
		BlockPos pos = m.pos();
		if (jugador.squaredDistanceTo(Vec3d.ofCenter(pos)) > 100.0
			|| !jugador.getServerWorld().canSetBlock(pos)
			|| !(jugador.getServerWorld().getBlockState(pos).getBlock() instanceof CajeroBloque)) {
			responder(jugador, false, "lejos");
			return;
		}
		int[] cant = {MathHelper.clamp(m.de100(), 0, MAX_POR_MONEDA), MathHelper.clamp(m.de10(), 0, MAX_POR_MONEDA), MathHelper.clamp(m.de1(), 0, MAX_POR_MONEDA)};
		long valor = 0L;
		for (int i = 0; i < 3; i++) {
			valor += cant[i] * Fabitas.VALOR[i];
		}
		if (valor <= 0L) {
			responder(jugador, false, "vacio");
			return;
		}
		Item[] fichas = Fabitas.fichas();
		if (m.ingresar()) {
			for (int i = 0; i < 3; i++) {
				if (contar(jugador, fichas[i]) < cant[i]) {
					responder(jugador, false, "fichas");
					return;
				}
			}
			// primero se comprueba que el saldo aguanta; solo entonces se quitan las monedas
			if (Cuenta.saldo(jugador) + valor > Fabitas.MAXIMO) {
				responder(jugador, false, "lleno");
				return;
			}
			for (int i = 0; i < 3; i++) {
				quitar(jugador, fichas[i], cant[i]);
			}
			Cuenta.sumar(jugador, valor);
			jugador.currentScreenHandler.sendContentUpdates();
			responder(jugador, true, "ingresado");
		} else {
			for (int i = 0; i < 3; i++) {
				if (cant[i] > 0 && !Pago.circula(i)) {
					responder(jugador, false, "Esas fabitas aún no circulan");
					return;
				}
			}
			if (!Cuenta.restar(jugador, valor)) {
				responder(jugador, false, "saldo");
				return;
			}
			for (int i = 0; i < 3; i++) {
				dar(jugador, fichas[i], cant[i]);
			}
			jugador.currentScreenHandler.sendContentUpdates();
			responder(jugador, true, "retirado");
		}
	}

	public static int contar(ServerPlayerEntity jugador, Item item) {
		PlayerInventory inv = jugador.getInventory();
		int n = 0;
		for (ItemStack s : inv.main) {
			if (s.isOf(item)) {
				n += s.getCount();
			}
		}
		for (ItemStack s : inv.offHand) {
			if (s.isOf(item)) {
				n += s.getCount();
			}
		}
		return n;
	}

	public static void quitar(ServerPlayerEntity jugador, Item item, int cantidad) {
		int falta = cantidad;
		PlayerInventory inv = jugador.getInventory();
		for (ItemStack s : inv.main) {
			if (falta <= 0) {
				return;
			}
			if (s.isOf(item)) {
				int t = Math.min(falta, s.getCount());
				s.decrement(t);
				falta -= t;
			}
		}
		for (ItemStack s : inv.offHand) {
			if (falta <= 0) {
				return;
			}
			if (s.isOf(item)) {
				int t = Math.min(falta, s.getCount());
				s.decrement(t);
				falta -= t;
			}
		}
	}

	/** Entrega las monedas; lo que no cabe en el inventario cae al suelo. */
	public static void dar(ServerPlayerEntity jugador, Item item, int cantidad) {
		int resto = cantidad;
		while (resto > 0) {
			int c = Math.min(resto, 64);
			ItemStack pila = new ItemStack(item, c);
			jugador.getInventory().insertStack(pila);
			if (!pila.isEmpty()) {
				jugador.dropItem(pila, false);
			}
			resto -= c;
		}
	}
}
