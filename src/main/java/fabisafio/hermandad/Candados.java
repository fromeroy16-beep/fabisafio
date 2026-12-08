package fabisafio.hermandad;

import fabisafio.cambios.Cambios;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Candados de hermandad: el que coloca una mesa de crafteo, un horno o un cofre es su dueño y decide quién lo puede usar:
 * cualquiera, su hermandad o solo él. Los operadores pasan siempre. Un bloque cerrado tampoco se rompe, explota ni deja que
 * lo vacíen o llenen los embudos.
 */
public final class Candados {
	private Candados() {
	}

	public static void registrar() {
		CandadoRed.registrarTipos();
		ServerPlayNetworking.registerGlobalReceiver(CandadoRed.ModoC2S.ID, (m, ctx) -> cambiarModo(ctx.player(), m.pos(), m.modo()));
		UseBlockCallback.EVENT.register((jugador, mundo, mano, golpe) -> {
			if (mundo.isClient || !(jugador instanceof ServerPlayerEntity p) || !(mundo instanceof ServerWorld sw)) {
				return ActionResult.PASS;
			}
			BlockPos pos = golpe.getBlockPos();
			if (!esBloqueable(sw.getBlockState(pos))) {
				return ActionResult.PASS;
			}
			if (p.isSneaking() && mano == Hand.MAIN_HAND && p.getMainHandStack().isEmpty()) {
				return menu(sw, p, pos);
			}
			if (!puedeUsar(sw, pos, p)) {
				aviso(p, "Cerrado por " + duenoDe(sw, pos));
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((mundo, jugador, pos, estado, be) -> {
			if (!(mundo instanceof ServerWorld sw) || !(jugador instanceof ServerPlayerEntity p) || !esBloqueable(estado)) {
				return true;
			}
			CandadosDatos.Entrada e = CandadosDatos.get(sw.getServer()).obtener(sw, pos);
			if (e == null || e.modo == CandadosDatos.TODOS || p.hasPermissionLevel(2) || e.dueno.equals(p.getUuid())) {
				return true;
			}
			aviso(p, "Cerrado por " + e.nombre);
			return false;
		});
		PlayerBlockBreakEvents.AFTER.register((mundo, jugador, pos, estado, be) -> {
			if (mundo instanceof ServerWorld sw && esBloqueable(estado)) {
				CandadosDatos.get(sw.getServer()).quitar(sw, pos);
			}
		});
	}

	public static boolean esBloqueable(BlockState e) {
		return e.isOf(Blocks.CRAFTING_TABLE) || e.isOf(Blocks.FURNACE) || e.isOf(Blocks.BLAST_FURNACE) || e.isOf(Blocks.SMOKER)
			|| e.isOf(Blocks.CHEST) || e.isOf(Blocks.TRAPPED_CHEST) || e.isOf(Blocks.BARREL);
	}

	/** La otra mitad de un cofre doble, o null. */
	private static BlockPos pareja(World w, BlockPos pos) {
		BlockState e = w.getBlockState(pos);
		if ((e.isOf(Blocks.CHEST) || e.isOf(Blocks.TRAPPED_CHEST)) && e.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
			return pos.offset(ChestBlock.getFacing(e));
		}
		return null;
	}

	private static void aviso(ServerPlayerEntity p, String t) {
		p.sendMessage(Text.literal(t).formatted(Formatting.RED), true);
	}

	private static int modoInicial() {
		return Cambios.activo("candados-cerrados") ? CandadosDatos.YO : Cambios.activo("candados-hermandad") ? CandadosDatos.HERMANDAD : CandadosDatos.TODOS;
	}

	/** Lo llama el mixin de BlockItem justo después de colocar un bloque. */
	public static void alColocar(ServerWorld mundo, BlockPos pos, ServerPlayerEntity p) {
		if (esBloqueable(mundo.getBlockState(pos))) {
			CandadosDatos.get(mundo.getServer()).poner(mundo, pos, p.getUuid(), p.getGameProfile().getName(), modoInicial());
		}
	}

	private static String duenoDe(ServerWorld w, BlockPos pos) {
		CandadosDatos d = CandadosDatos.get(w.getServer());
		CandadosDatos.Entrada e = d.obtener(w, pos);
		BlockPos otra = pareja(w, pos);
		CandadosDatos.Entrada f = otra == null ? null : d.obtener(w, otra);
		if (e != null && e.modo != CandadosDatos.TODOS && !e.dueno.equals(f == null ? null : f.dueno)) {
			return e.nombre;
		}
		return f != null ? f.nombre : e != null ? e.nombre : "";
	}

	private static boolean permiso(ServerWorld w, BlockPos pos, ServerPlayerEntity p) {
		CandadosDatos.Entrada e = CandadosDatos.get(w.getServer()).obtener(w, pos);
		if (e == null || e.modo == CandadosDatos.TODOS || p.hasPermissionLevel(2) || e.dueno.equals(p.getUuid())) {
			return true;
		}
		if (e.modo == CandadosDatos.HERMANDAD) {
			Hermandad h = Hermandades.de(w.getServer(), e.dueno);
			return h != null && h.esMiembro(p.getUuid());
		}
		return false;
	}

	/** Un cofre doble se abre solo si ambas mitades lo permiten. */
	public static boolean puedeUsar(ServerWorld w, BlockPos pos, ServerPlayerEntity p) {
		BlockPos otra = pareja(w, pos);
		return permiso(w, pos, p) && (otra == null || permiso(w, otra, p));
	}

	/** Para explosiones y embudos: ¿este bloque está cerrado (modo distinto de cualquiera)? */
	public static boolean cerrado(World w, BlockPos pos) {
		if (!(w instanceof ServerWorld sw) || !esBloqueable(w.getBlockState(pos))) {
			return false;
		}
		CandadosDatos d = CandadosDatos.get(sw.getServer());
		CandadosDatos.Entrada e = d.obtener(w, pos);
		if (e != null && e.modo != CandadosDatos.TODOS) {
			return true;
		}
		BlockPos otra = pareja(w, pos);
		CandadosDatos.Entrada f = otra == null ? null : d.obtener(w, otra);
		return f != null && f.modo != CandadosDatos.TODOS;
	}

	private static ActionResult menu(ServerWorld w, ServerPlayerEntity p, BlockPos pos) {
		CandadosDatos d = CandadosDatos.get(w.getServer());
		CandadosDatos.Entrada e = d.obtener(w, pos);
		BlockPos otra = pareja(w, pos);
		if (e == null && otra != null) {
			e = d.obtener(w, otra);
		}
		if (e == null) {
			return ActionResult.PASS;
		}
		if (!e.dueno.equals(p.getUuid()) && !p.hasPermissionLevel(2)) {
			aviso(p, "Es de " + e.nombre);
			return ActionResult.SUCCESS;
		}
		Hermandad h = Hermandades.de(w.getServer(), e.dueno);
		ServerPlayNetworking.send(p, new CandadoRed.AbrirS2C(pos, e.modo, e.nombre, h == null ? "" : h.nombre));
		return ActionResult.SUCCESS;
	}

	private static void cambiarModo(ServerPlayerEntity p, BlockPos pos, int modo) {
		if (!(p.getWorld() instanceof ServerWorld w) || modo < 0 || modo > 2 || p.squaredDistanceTo(pos.toCenterPos()) > 64.0
			|| !esBloqueable(w.getBlockState(pos))) {
			return;
		}
		CandadosDatos d = CandadosDatos.get(w.getServer());
		CandadosDatos.Entrada e = d.obtener(w, pos);
		BlockPos otra = pareja(w, pos);
		CandadosDatos.Entrada f = otra == null ? null : d.obtener(w, otra);
		if (e == null && f != null) {
			e = f;
			f = null;
		}
		if (e == null || !(e.dueno.equals(p.getUuid()) || p.hasPermissionLevel(2))) {
			return;
		}
		e.modo = modo;
		if (f != null && f.dueno.equals(e.dueno)) {
			f.modo = modo;
		}
		d.markDirty();
		String t = modo == CandadosDatos.TODOS ? "Cualquiera" : modo == CandadosDatos.HERMANDAD ? "Hermandad" : "Solo propietario";
		p.sendMessage(Text.literal(t).formatted(Formatting.GREEN), true);
	}
}
