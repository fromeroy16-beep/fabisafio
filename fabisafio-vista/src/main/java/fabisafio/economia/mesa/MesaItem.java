package fabisafio.economia.mesa;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

/** El ítem de una mesa: solo se pone si caben todas sus piezas (el largo hacia donde mira el jugador y el ancho hacia su derecha). */
public class MesaItem extends BlockItem {
	public MesaItem(Block bloque, Settings s) {
		super(bloque, s);
	}

	@Nullable
	@Override
	protected BlockState getPlacementState(ItemPlacementContext c) {
		BlockState s = getBlock().getDefaultState().with(MesaBloque.FACING, c.getHorizontalPlayerFacing());
		return canPlace(c, s) ? s : null;
	}

	@Override
	protected boolean canPlace(ItemPlacementContext c, BlockState s) {
		JuegoMesa j = ((MesaBloque) getBlock()).juego;
		Direction u = MesaBloque.largo(s);
		BlockPos m = c.getBlockPos();
		for (int i = 0; i < j.largo; i++) {
			for (int k = 0; k < j.ancho; k++) {
				BlockPos q = MesaBloque.pieza(m, u, i, k);
				if (q.getY() < c.getWorld().getBottomY() || q.getY() >= c.getWorld().getTopY()) {
					return false;
				}
				if (!c.getWorld().getBlockState(q).isReplaceable()) {
					return false;
				}
			}
		}
		return super.canPlace(c, s);
	}
}
