package fabisafio.casa;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Los interiores viven en la dimensión fabisafio_casa:interior (vacía). Cada casa tiene su hueco: un cuarto de
 * 17x8x31 de aire con piso de madera, paredes blancas y luces en el techo, rodeado de barrera. La puerta de hierro
 * del fondo devuelve afuera, junto a la casa, esté donde esté.
 */
public final class Interior {
	public static final RegistryKey<World> MUNDO = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(CasaRodante.ID_MOD, "interior"));
	/** Separación entre huecos (en x). */
	static final int SEP = 64;
	/** Piso visible; el aire va de PISO+1 a PISO+8. */
	static final int PISO = 64;
	/** Medidas de la caja completa (barrera incluida): x 0..20, y PISO-1..PISO+10, z 0..34. */
	private static final int X1 = 20, Z1 = 34, ALTO = 8;
	private static final int PUERTA_X = 10, PUERTA_Z = Z1 - 1;

	private Interior() {
	}

	static void registrar() {
		PlayerBlockBreakEvents.BEFORE.register((mundo, jugador, pos, estado, be) ->
			!(mundo.getRegistryKey().equals(MUNDO) && (estado.isOf(Blocks.BARRIER) || esPuerta(pos))));
		UseBlockCallback.EVENT.register((jugador, mundo, mano, golpe) -> {
			if (!mundo.getRegistryKey().equals(MUNDO) || !esPuerta(golpe.getBlockPos())) {
				return ActionResult.PASS;
			}
			if (!mundo.isClient && jugador instanceof ServerPlayerEntity sp) {
				salir(sp);
			}
			return ActionResult.SUCCESS;
		});
	}

	private static int hueco(double x) {
		return Math.floorDiv((int) Math.floor(x), SEP);
	}

	static boolean esPuerta(BlockPos p) {
		return Math.floorMod(p.getX(), SEP) == PUERTA_X && p.getZ() == PUERTA_Z && (p.getY() == PISO + 1 || p.getY() == PISO + 2);
	}

	static void entrar(ServerPlayerEntity p, CasaRodanteEntity casa) {
		MinecraftServer server = p.getServer();
		ServerWorld w = server.getWorld(MUNDO);
		if (w == null) {
			p.sendMessage(Text.literal("Interior no disponible"), true);
			return;
		}
		CasasDatos d = CasasDatos.get(server);
		int h = d.hueco(casa.casa());
		if (!d.construido(h)) {
			construir(w, h);
			d.marcarConstruido(h);
		}
		Vec3d s = casa.aMundo(-2.4, 0, -1.0);
		d.ponerSalida(h, new CasasDatos.Salida(casa.getWorld().getRegistryKey().getValue().toString(), s.x, s.y, s.z, casa.getYaw()));
		int ox = h * SEP;
		p.teleport(w, ox + PUERTA_X + 0.5, PISO + 1, PUERTA_Z - 1.5, 180.0F, 0.0F);
		p.fallDistance = 0.0F;
	}

	static void salir(ServerPlayerEntity p) {
		MinecraftServer server = p.getServer();
		CasasDatos d = CasasDatos.get(server);
		int h = hueco(p.getX());
		java.util.UUID id = d.casaDelHueco(h);
		CasaRodanteEntity casa = id != null ? Choques.buscar(server, id) : null;
		if (casa != null && casa.getWorld() instanceof ServerWorld cw) {
			Vec3d pos = casa.sitioSalida(p);
			p.teleport(cw, pos.x, pos.y, pos.z, casa.getYaw() + 90.0F, 0.0F);
			if (!casa.sobreSuelo(1.5)) {
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0, true, false));
			}
		} else {
			CasasDatos.Salida s = d.salida(h);
			ServerWorld w = s != null ? server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(s.dim()))) : null;
			if (w != null) {
				p.teleport(w, s.x(), s.y(), s.z(), s.giro() + 90.0F, 0.0F);
				p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0, true, false));
			} else {
				ServerWorld o = server.getOverworld();
				BlockPos sp = o.getSpawnPos();
				p.teleport(o, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, p.getYaw(), 0.0F);
			}
		}
		p.fallDistance = 0.0F;
	}

	/** Arma el cuarto del hueco h: barrera por fuera, piso, paredes, techo con luces y la puerta. */
	private static void construir(ServerWorld w, int h) {
		int ox = h * SEP;
		BlockState barrera = Blocks.BARRIER.getDefaultState();
		BlockState piso = Blocks.OAK_PLANKS.getDefaultState();
		BlockState pared = Blocks.WHITE_CONCRETE.getDefaultState();
		BlockState luz = Blocks.SEA_LANTERN.getDefaultState();
		BlockState aire = Blocks.AIR.getDefaultState();
		int y0 = PISO - 1, y1 = PISO + ALTO + 2;
		BlockPos.Mutable m = new BlockPos.Mutable();
		for (int x = 0; x <= X1; x++) {
			for (int z = 0; z <= Z1; z++) {
				for (int y = y0; y <= y1; y++) {
					BlockState s;
					if (x == 0 || x == X1 || z == 0 || z == Z1 || y == y0 || y == y1) {
						s = barrera;
					} else if (y == PISO) {
						s = piso;
					} else if (y == y1 - 1) {
						s = (x % 4 == 0 && z % 4 == 0) ? luz : pared;
					} else if (x == 1 || x == X1 - 1 || z == 1 || z == Z1 - 1) {
						s = pared;
					} else {
						s = aire;
					}
					w.setBlockState(m.set(ox + x, y, z), s, Block.NOTIFY_LISTENERS);
				}
			}
		}
		BlockState puerta = Blocks.IRON_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
			.with(DoorBlock.HINGE, DoorHinge.LEFT).with(DoorBlock.OPEN, false);
		w.setBlockState(new BlockPos(ox + PUERTA_X, PISO + 1, PUERTA_Z), puerta.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS);
		w.setBlockState(new BlockPos(ox + PUERTA_X, PISO + 2, PUERTA_Z), puerta.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS);
	}
}
