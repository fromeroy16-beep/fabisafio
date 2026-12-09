package fabisafio.radio;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/** La radio puesta en el suelo. La dirección vive en la entidad de bloque. */
public class RadioBloque extends BlockWithEntity {
	public static final MapCodec<RadioBloque> CODEC = createCodec(RadioBloque::new);
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

	/** Norte y sur: 14 de ancho por 6 de fondo; este y oeste: al revés. Llega hasta el asa. */
	private static final VoxelShape NS = Block.createCuboidShape(1, 0, 5, 15, 12, 11);
	private static final VoxelShape EO = Block.createCuboidShape(5, 0, 1, 11, 12, 15);

	public RadioBloque(Settings s) {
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

	@Override
	protected BlockRenderType getRenderType(BlockState s) {
		return BlockRenderType.MODEL;
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos pos, ShapeContext ctx) {
		return s.get(FACING).getAxis() == Direction.Axis.Z ? NS : EO;
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState s) {
		return new RadioBE(pos, s);
	}

	/** Solo el cliente la usa: cada tick avisa que esta radio existe, para que suene si estás cerca. */
	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w, BlockState s, BlockEntityType<T> tipo) {
		return w.isClient ? validateTicker(tipo, Radio.BE, (mundo, pos, estado, be) -> Radio.latido.accept(be)) : null;
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	protected boolean canPlaceAt(BlockState s, WorldView w, BlockPos pos) {
		return Block.sideCoversSmallSquare(w, pos.down(), Direction.UP);
	}

	@Override
	protected BlockState getStateForNeighborUpdate(BlockState s, Direction dir, BlockState vecino, WorldAccess w, BlockPos pos, BlockPos posVecino) {
		if (dir == Direction.DOWN && !canPlaceAt(s, w, pos)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(s, dir, vecino, w, pos, posVecino);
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
