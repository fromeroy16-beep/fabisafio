package fabisafio.pool;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

/** El ítem de la mesa: solo se puede poner si caben las ocho piezas (4 hacia donde mira el jugador por 2 hacia su derecha). */
public class PoolItem extends BlockItem {
	public PoolItem(Block bloque, Settings s) {
		super(bloque, s);
	}

	@Nullable
	@Override
	protected BlockState getPlacementState(ItemPlacementContext c) {
		BlockState s = getBlock().getDefaultState().with(PoolBloque.FACING, c.getHorizontalPlayerFacing());
		return canPlace(c, s) ? s : null;
	}

	@Override
	protected boolean canPlace(ItemPlacementContext c, BlockState s) {
		Direction u = PoolBloque.largo(s);
		BlockPos m = c.getBlockPos();
		for (int i = 0; i < 4; i++) {
			for (int j = 0; j < 2; j++) {
				BlockPos q = PoolBloque.pieza(m, u, i, j);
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
