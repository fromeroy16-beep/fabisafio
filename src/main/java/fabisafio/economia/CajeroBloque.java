package fabisafio.economia;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.block.ShapeContext;
import org.jetbrains.annotations.Nullable;

public class CajeroBloque extends Block {
	public static final MapCodec<CajeroBloque> CODEC = createCodec(CajeroBloque::new);
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	public static final EnumProperty<ParteCajero> PARTE = EnumProperty.of("part", ParteCajero.class);
	private static final VoxelShape[] FORMAS = new VoxelShape[4];

	static {
		for (Direction d : Direction.Type.HORIZONTAL) {
			FORMAS[d.getHorizontal()] = formaGirada(d);
		}
	}

	private static VoxelShape formaGirada(Direction dir) {
		double x1 = 0.0625, z1 = 0.0625, x2 = 0.8125, z2 = 1.0;
		int pasos = (dir.getHorizontal() + 2) % 4;
		for (int i = 0; i < pasos; i++) {
			double nx1 = 1.0 - z2, nx2 = 1.0 - z1, nz1 = x1, nz2 = x2;
			x1 = nx1;
			x2 = nx2;
			z1 = nz1;
			z2 = nz2;
		}
		return VoxelShapes.cuboid(x1, 0.0, z1, x2, 1.0, z2);
	}

	public CajeroBloque(Settings s) {
		super(s);
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(PARTE, ParteCajero.LOWER));
	}

	@Override
	protected MapCodec<? extends Block> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING, PARTE);
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos pos, ShapeContext ctx) {
		return FORMAS[s.get(FACING).getHorizontal()];
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos pos = ctx.getBlockPos();
		World w = ctx.getWorld();
		if (pos.getY() > w.getTopY() - 2 || !w.getBlockState(pos.up()).canReplace(ctx)) {
			return null;
		}
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(PARTE, ParteCajero.LOWER);
	}

	@Override
	public void onPlaced(World w, BlockPos pos, BlockState s, @Nullable LivingEntity quien, ItemStack item) {
		w.setBlockState(pos.up(), s.with(PARTE, ParteCajero.UPPER), 3);
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity p, BlockHitResult golpe) {
		if (w.isClient) {
			return ActionResult.SUCCESS;
		}
		if (p instanceof ServerPlayerEntity sp) {
			BlockPos base = pos.down(s.get(PARTE).altura());
			ServerPlayNetworking.send(sp, new CajeroRed.AbrirS2C(base, Cuenta.saldo(sp)));
		}
		return ActionResult.CONSUME;
	}

	@Override
	protected BlockState getStateForNeighborUpdate(BlockState s, Direction dir, BlockState vecino, WorldAccess w, BlockPos pos, BlockPos posVecino) {
		ParteCajero parte = s.get(PARTE);
		if (dir == Direction.UP && parte == ParteCajero.LOWER && (!vecino.isOf(this) || vecino.get(PARTE) != ParteCajero.UPPER)) {
			return Blocks.AIR.getDefaultState();
		}
		if (dir == Direction.DOWN && parte == ParteCajero.UPPER && (!vecino.isOf(this) || vecino.get(PARTE) != ParteCajero.LOWER)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(s, dir, vecino, w, pos, posVecino);
	}

	@Override
	public BlockState onBreak(World w, BlockPos pos, BlockState s, PlayerEntity p) {
		if (!w.isClient) {
			BlockPos base = pos.down(s.get(PARTE).altura());
			for (int i = 0; i < 2; i++) {
				BlockPos q = base.up(i);
				if (!q.equals(pos) && w.getBlockState(q).isOf(this)) {
					w.setBlockState(q, Blocks.AIR.getDefaultState(), 35);
				}
			}
		}
		return super.onBreak(w, pos, s, p);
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
