package fabisafio.aldeano;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Solo existe para que el cliente dibuje al aldeano dormido; su lista anterior la lleva el servidor. */
public class AldeanoBE extends BlockEntity {
	public AldeanoBE(BlockPos pos, BlockState estado) {
		super(Aldeano.BE, pos, estado);
	}
}
