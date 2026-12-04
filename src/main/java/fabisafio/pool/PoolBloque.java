package fabisafio.pool;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Una pieza de la mesa de pool (son 4 de largo por 2 de ancho). I y J dicen qué pieza es; FACING es hacia donde va el largo.
 * La pieza (0,0) lleva la entidad con las bolas y las reglas.
 */
public class PoolBloque extends BlockWithEntity {
	public static final MapCodec<PoolBloque> CODEC = createCodec(PoolBloque::new);
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	public static final IntProperty I = IntProperty.of("i", 0, 3);
	public static final IntProperty J = IntProperty.of("j", 0, 1);
	private static final VoxelShape TABLERO = Block.createCuboidShape(0.0, 8.8, 0.0, 16.0, 14.4, 16.0);

	public PoolBloque(Settings s) {
		super(s);
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(I, 0).with(J, 0));
	}

	@Override
	protected MapCodec<? extends BlockWithEntity> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING, I, J);
	}

	@Override
	protected BlockRenderType getRenderType(BlockState s) {
		return BlockRenderType.INVISIBLE;
	}

	// ---- geometría de la mesa ----

	/** Hacia dónde va el largo de la mesa. */
	public static Direction largo(BlockState s) {
		return s.get(FACING);
	}

	/** Hacia dónde va el ancho de la mesa. */
	public static Direction ancho(BlockState s) {
		return s.get(FACING).rotateYClockwise();
	}

	/** La pieza (i, j) de una mesa cuya pieza (0,0) está en {@code maestro}. */
	public static BlockPos pieza(BlockPos maestro, Direction largo, int i, int j) {
		return maestro.offset(largo, i).offset(largo.rotateYClockwise(), j);
	}

	/** La pieza (0,0) de la mesa a la que pertenece este bloque. */
	public static BlockPos maestro(BlockPos pos, BlockState s) {
		return pos.offset(largo(s), -s.get(I)).offset(ancho(s), -s.get(J));
	}

	/** De coordenadas de la mesa (x a lo largo, y arriba, z a lo ancho, origen en el centro) al mundo. */
	public static Vec3d mundo(BlockPos maestro, BlockState s, double x, double y, double z) {
		Direction u = largo(s);
		Direction w = ancho(s);
		double cx = maestro.getX() + 0.5 + u.getOffsetX() * 1.5 + w.getOffsetX() * 0.5;
		double cz = maestro.getZ() + 0.5 + u.getOffsetZ() * 1.5 + w.getOffsetZ() * 0.5;
		return new Vec3d(cx + u.getOffsetX() * x + w.getOffsetX() * z, maestro.getY() + y, cz + u.getOffsetZ() * x + w.getOffsetZ() * z);
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView g, BlockPos p, ShapeContext c) {
		return forma(s);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState s, BlockView g, BlockPos p, ShapeContext c) {
		return forma(s);
	}

	/** El tablero y, en las esquinas de la mesa, una pata. */
	private static VoxelShape forma(BlockState s) {
		int i = s.get(I);
		int j = s.get(J);
		if (i != 0 && i != 3) {
			return TABLERO;
		}
		Direction u = largo(s);
		Direction w = ancho(s);
		int sx = (i == 0 ? -1 : 1) * u.getOffsetX() + (j == 0 ? -1 : 1) * w.getOffsetX();
		int sz = (i == 0 ? -1 : 1) * u.getOffsetZ() + (j == 0 ? -1 : 1) * w.getOffsetZ();
		double x0 = sx < 0 ? 0.0 : 12.0;
		double z0 = sz < 0 ? 0.0 : 12.0;
		return VoxelShapes.union(TABLERO, Block.createCuboidShape(x0, 0.0, z0, x0 + 4.0, 8.8, z0 + 4.0));
	}

	// ---- poner, usar y quitar ----

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState s) {
		return s.get(I) == 0 && s.get(J) == 0 ? new PoolBE(pos, s) : null;
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w, BlockState s, BlockEntityType<T> tipo) {
		return w.isClient ? null : validateTicker(tipo, Pool.BE, (mundo, pos, st, be) -> be.tick());
	}

	/** Cuando se pone la pieza (0,0), se ponen las otras siete. */
	@Override
	public void onPlaced(World w, BlockPos pos, BlockState s, @Nullable LivingEntity quien, ItemStack pila) {
		if (w.isClient || s.get(I) != 0 || s.get(J) != 0) {
			return;
		}
		Direction u = largo(s);
		for (int i = 0; i < 4; i++) {
			for (int j = 0; j < 2; j++) {
				if (i != 0 || j != 0) {
					w.setBlockState(pieza(pos, u, i, j), s.with(I, i).with(J, j), Block.NOTIFY_ALL);
				}
			}
		}
	}

	/** Al romper cualquier pieza se van todas. */
	@Override
	public BlockState onBreak(World w, BlockPos pos, BlockState s, PlayerEntity jugador) {
		if (!w.isClient) {
			BlockPos m = maestro(pos, s);
			Direction u = largo(s);
			for (int i = 0; i < 4; i++) {
				for (int j = 0; j < 2; j++) {
					BlockPos q = pieza(m, u, i, j);
					if (!q.equals(pos) && w.getBlockState(q).getBlock() == this) {
						w.setBlockState(q, net.minecraft.block.Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
					}
				}
			}
		}
		return super.onBreak(w, pos, s, jugador);
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity jugador, BlockHitResult golpe) {
		if (w.isClient) {
			return ActionResult.SUCCESS;
		}
		if (jugador instanceof ServerPlayerEntity sp && w.getBlockEntity(maestro(pos, s)) instanceof PoolBE be) {
			be.usar(sp);
		}
		return ActionResult.CONSUME;
	}
}
