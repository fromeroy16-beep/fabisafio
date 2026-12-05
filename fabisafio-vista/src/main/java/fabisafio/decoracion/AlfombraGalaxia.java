package fabisafio.decoracion;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Alfombra fina (1/16 de alto) de decoración: no necesita soporte debajo, así que los operadores la ponen donde quieran. */
public class AlfombraGalaxia extends Block {
	public static final MapCodec<AlfombraGalaxia> CODEC = createCodec(AlfombraGalaxia::new);
	private static final VoxelShape FORMA = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

	public AlfombraGalaxia(Settings s) {
		super(s);
	}

	@Override
	protected MapCodec<? extends Block> getCodec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext c) {
		return FORMA;
	}
}
