package fabisafio.economia.mesa;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class MesaBloque extends Block {
	public static final MapCodec<MesaBloque> CODEC = createCodec(s -> new MesaBloque(s, JuegoMesa.BLACKJACK));
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	/** El tablero y las cuatro patas (el modelo es igual para todas las mesas). */
	private static final VoxelShape FORMA = VoxelShapes.union(
		VoxelShapes.cuboid(0.0, 0.625, 0.0, 1.0, 0.8125, 1.0),
		VoxelShapes.cuboid(0.0625, 0.0, 0.0625, 0.25, 0.625, 0.25),
		VoxelShapes.cuboid(0.75, 0.0, 0.0625, 0.9375, 0.625, 0.25),
		VoxelShapes.cuboid(0.0625, 0.0, 0.75, 0.25, 0.625, 0.9375),
		VoxelShapes.cuboid(0.75, 0.0, 0.75, 0.9375, 0.625, 0.9375));
	public final JuegoMesa juego;

	public MesaBloque(Settings s, JuegoMesa juego) {
		super(s);
		this.juego = juego;
		setDefaultState(stateManager.getDefaultState().with(FACING, net.minecraft.util.math.Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends Block> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING);
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos pos, ShapeContext ctx) {
		return FORMA;
	}

	@Nullable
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
			fabisafio.economia.mesa.Apuestas.abrir(sp, pos, juego);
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
