package fabisafio.aldeano;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** El Aldeano Fabisafío dormido: un bloque que se activa con la Llave de Cobre y se vuelve aldeano. */
public class AldeanoBloque extends BlockWithEntity {
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	private static final VoxelShape FORMA = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
	public static final MapCodec<AldeanoBloque> CODEC = createCodec(AldeanoBloque::new);

	public AldeanoBloque(Settings s) {
		super(s);
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING);
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext c) {
		return getDefaultState().with(FACING, c.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView g, BlockPos p, ShapeContext c) {
		return FORMA;
	}

	@Override
	protected BlockRenderType getRenderType(BlockState s) {
		return BlockRenderType.ENTITYBLOCK_ANIMATED;
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState estado) {
		return new AldeanoBE(pos, estado);
	}

	@Override
	protected ItemActionResult onUseWithItem(ItemStack pila, BlockState estado, World nivel, BlockPos pos, PlayerEntity jugador, Hand mano, BlockHitResult golpe) {
		if (!pila.isOf(Aldeano.LLAVE)) {
			return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (jugador instanceof ServerPlayerEntity sp && AldeanoEntity.activar(sp, pos, estado.get(FACING))) {
			pila.decrement(1);
		}
		return ItemActionResult.success(nivel.isClient);
	}
}
