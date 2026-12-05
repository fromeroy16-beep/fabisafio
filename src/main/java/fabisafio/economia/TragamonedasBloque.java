package fabisafio.economia;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Block;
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
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

public class TragamonedasBloque extends BlockWithEntity {
	public static final MapCodec<TragamonedasBloque> CODEC = createCodec(s -> new TragamonedasBloque(s, 0));
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	public static final EnumProperty<ParteTragamonedas> PARTE = EnumProperty.of("part", ParteTragamonedas.class);

	/** 0 clásica, 1 Aurorita, 2 Negra: decide la tabla de premios y si pide pase de la zona épica. */
	public final int nivel;

	public TragamonedasBloque(Settings s, int nivel) {
		super(s);
		this.nivel = nivel;
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(PARTE, ParteTragamonedas.LOWER));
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

	/** La entidad (rodillos y estado) vive en la parte del medio. */
	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState s) {
		return s.get(PARTE) == ParteTragamonedas.MIDDLE ? new TragamonedasBE(pos, s) : null;
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w, BlockState s, BlockEntityType<T> tipo) {
		return !w.isClient && s.get(PARTE) == ParteTragamonedas.MIDDLE ? validateTicker(tipo, Tragamonedas.BE, Maquina::tick) : null;
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos pos = ctx.getBlockPos();
		World w = ctx.getWorld();
		if (pos.getY() > w.getTopY() - 3) {
			return null;
		}
		for (int i = 1; i <= 2; i++) {
			if (!w.getBlockState(pos.up(i)).canReplace(ctx)) {
				return null;
			}
		}
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(PARTE, ParteTragamonedas.LOWER);
	}

	@Override
	public void onPlaced(World w, BlockPos pos, BlockState s, @Nullable LivingEntity quien, ItemStack item) {
		w.setBlockState(pos.up(1), s.with(PARTE, ParteTragamonedas.MIDDLE), 3);
		w.setBlockState(pos.up(2), s.with(PARTE, ParteTragamonedas.UPPER), 3);
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity p, BlockHitResult golpe) {
		if (w.isClient) {
			return ActionResult.SUCCESS;
		}
		BlockPos medio = pos.down(s.get(PARTE).altura()).up(1);
		if (p instanceof ServerPlayerEntity sp && w instanceof ServerWorld sw && sw.getBlockEntity(medio) instanceof TragamonedasBE be) {
			Maquina.jugar(sp, sw, be);
		}
		return ActionResult.CONSUME;
	}

	@Override
	protected BlockState getStateForNeighborUpdate(BlockState s, Direction dir, BlockState vecino, WorldAccess w, BlockPos pos, BlockPos posVecino) {
		ParteTragamonedas parte = s.get(PARTE);
		if (dir == Direction.UP && parte != ParteTragamonedas.UPPER) {
			if (!vecino.isOf(this) || vecino.get(PARTE).altura() != parte.altura() + 1) {
				return Blocks.AIR.getDefaultState();
			}
		} else if (dir == Direction.DOWN && parte != ParteTragamonedas.LOWER
			&& (!vecino.isOf(this) || vecino.get(PARTE).altura() != parte.altura() - 1)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(s, dir, vecino, w, pos, posVecino);
	}

	@Override
	public BlockState onBreak(World w, BlockPos pos, BlockState s, PlayerEntity p) {
		if (!w.isClient) {
			BlockPos base = pos.down(s.get(PARTE).altura());
			for (int i = 0; i < 3; i++) {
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
