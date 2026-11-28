package fabisafio.pilar;

import com.mojang.serialization.MapCodec;
import fabisafio.misiones.Misiones;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

public class PilarBloque extends BlockWithEntity {
	public static final MapCodec<PilarBloque> CODEC = createCodec(PilarBloque::new);
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	public static final EnumProperty<ParteMisiones> PARTE = EnumProperty.of("part", ParteMisiones.class);

	public PilarBloque(Settings s) {
		super(s);
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(PARTE, ParteMisiones.LOWER));
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING, PARTE);
	}

	@Override
	protected BlockRenderType getRenderType(BlockState s) {
		return BlockRenderType.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState s) {
		return s.get(PARTE) == ParteMisiones.LOWER ? new PilarBE(pos, s) : null;
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos pos = ctx.getBlockPos();
		World w = ctx.getWorld();
		if (pos.getY() > w.getTopY() - 2 || !w.getBlockState(pos.up()).canReplace(ctx)) {
			return null;
		}
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(PARTE, ParteMisiones.LOWER);
	}

	@Override
	public void onPlaced(World w, BlockPos pos, BlockState s, @Nullable LivingEntity quien, ItemStack item) {
		w.setBlockState(pos.up(), s.with(PARTE, ParteMisiones.UPPER), 3);
		if (w instanceof ServerWorld sw) {
			Misiones.get(sw.getServer()).agregarPilar(sw, pos);
		}
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w, BlockState s, BlockEntityType<T> tipo) {
		return !w.isClient && s.get(PARTE) == ParteMisiones.LOWER ? validateTicker(tipo, Pilar.BE, PilarBE::tickServidor) : null;
	}

	private static BlockPos base(BlockPos pos, BlockState s) {
		return pos.down(s.get(PARTE).altura());
	}

	@Override
	protected ItemActionResult onUseWithItem(ItemStack pila, BlockState s, World w, BlockPos pos, PlayerEntity p, Hand mano, BlockHitResult golpe) {
		if (pila.isEmpty()) {
			return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (mano != Hand.MAIN_HAND) {
			return ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		}
		if (!w.isClient && p instanceof ServerPlayerEntity sp && w.getBlockEntity(base(pos, s)) instanceof PilarBE be) {
			Misiones.usar(sp, be, pila);
		}
		return ItemActionResult.success(w.isClient);
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity p, BlockHitResult golpe) {
		if (!w.isClient && p instanceof ServerPlayerEntity sp && w.getBlockEntity(base(pos, s)) instanceof PilarBE be) {
			Misiones.usar(sp, be, ItemStack.EMPTY);
		}
		return ActionResult.success(w.isClient);
	}

	@Override
	protected BlockState getStateForNeighborUpdate(BlockState s, Direction dir, BlockState vecino, WorldAccess w, BlockPos pos, BlockPos posVecino) {
		ParteMisiones parte = s.get(PARTE);
		if (dir == Direction.UP && parte == ParteMisiones.LOWER && (!vecino.isOf(this) || vecino.get(PARTE) != ParteMisiones.UPPER)) {
			return Blocks.AIR.getDefaultState();
		}
		if (dir == Direction.DOWN && parte == ParteMisiones.UPPER && (!vecino.isOf(this) || vecino.get(PARTE) != ParteMisiones.LOWER)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(s, dir, vecino, w, pos, posVecino);
	}

	@Override
	public BlockState onBreak(World w, BlockPos pos, BlockState s, PlayerEntity p) {
		if (w instanceof ServerWorld sw) {
			BlockPos b = base(pos, s);
			Misiones.get(sw.getServer()).quitarPilar(sw, b);
			Cartel.quitar(sw, b);
			for (int i = 0; i < 2; i++) {
				BlockPos q = b.up(i);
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
