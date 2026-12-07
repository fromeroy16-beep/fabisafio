package fabisafio.reglas;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

/** /apagarfuego [radio]: borra todas las llamas (fuego y fuego de almas) alrededor de quien lo usa, solo en chunks cargados. */
public final class ApagarFuego {
	private static final int POR_DEFECTO = 32;
	private static final int MAXIMO = 128;

	private ApagarFuego() {
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("apagarfuego")
			.requires(s -> s.hasPermissionLevel(2))
			.executes(c -> apagar(c.getSource(), POR_DEFECTO))
			.then(CommandManager.argument("radio", IntegerArgumentType.integer(1, MAXIMO))
				.executes(c -> apagar(c.getSource(), IntegerArgumentType.getInteger(c, "radio"))))));
	}

	private static int apagar(ServerCommandSource f, int radio) {
		ServerWorld mundo = f.getWorld();
		BlockPos centro = BlockPos.ofFloored(f.getPosition());
		int minX = centro.getX() - radio;
		int maxX = centro.getX() + radio;
		int minZ = centro.getZ() - radio;
		int maxZ = centro.getZ() + radio;
		int minY = Math.max(mundo.getBottomY(), centro.getY() - radio);
		int maxY = Math.min(mundo.getTopY() - 1, centro.getY() + radio);
		int borradas = 0;
		BlockPos.Mutable p = new BlockPos.Mutable();
		for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
			for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
				if (!mundo.getChunkManager().isChunkLoaded(cx, cz)) {
					continue;
				}
				ChunkPos cp = new ChunkPos(cx, cz);
				for (int x = Math.max(minX, cp.getStartX()); x <= Math.min(maxX, cp.getEndX()); x++) {
					for (int z = Math.max(minZ, cp.getStartZ()); z <= Math.min(maxZ, cp.getEndZ()); z++) {
						for (int y = minY; y <= maxY; y++) {
							p.set(x, y, z);
							if (mundo.getBlockState(p).getBlock() instanceof AbstractFireBlock) {
								mundo.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
								borradas++;
							}
						}
					}
				}
			}
		}
		int total = borradas;
		f.sendFeedback(() -> Text.literal(total + (total == 1 ? " llama apagada" : " llamas apagadas")), true);
		return total;
	}
}
