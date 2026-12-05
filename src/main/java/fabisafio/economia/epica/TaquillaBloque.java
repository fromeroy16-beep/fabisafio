package fabisafio.economia.epica;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** La taquilla de la zona épica: clic derecho para pagar el pase. Los operadores la ponen donde quieran. */
public class TaquillaBloque extends HorizontalFacingBlock {
	public static final MapCodec<TaquillaBloque> CODEC = createCodec(TaquillaBloque::new);

	public TaquillaBloque(Settings s) {
		super(s);
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity p, BlockHitResult golpe) {
		if (w.isClient) {
			return ActionResult.SUCCESS;
		}
		if (p instanceof ServerPlayerEntity sp) {
			Epica.comprar(sp);
		}
		return ActionResult.CONSUME;
	}

	@Override
	protected BlockState rotate(BlockState s, BlockRotation r) {
		return s.with(FACING, r.rotate(s.get(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState s, BlockMirror m) {
		return s.rotate(m.getRotation(s.get(FACING)));
	}
}
