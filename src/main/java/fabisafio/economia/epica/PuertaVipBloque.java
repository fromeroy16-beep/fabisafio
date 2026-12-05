package fabisafio.economia.epica;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * Una de las 8 piezas de la puerta VIP (3 columnas por 4 filas; la fila de arriba lleva la corona). Se pone de una vez con el ítem,
 * se quita de una vez, y es sólida siempre: nadie pasa si no es con un pase. Mismas propiedades en la vista y en el servidor.
 */
public class PuertaVipBloque extends Block {
	public static final MapCodec<PuertaVipBloque> CODEC = createCodec(PuertaVipBloque::new);
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	/** 0 = la columna de la izquierda vista desde el frente, 1 = la del centro, 2 = la de la derecha. */
	public static final IntProperty COL = IntProperty.of("col", 0, 2);
	/** 0 = abajo ... 3 = la fila de la corona. */
	public static final IntProperty FILA = IntProperty.of("fila", 0, 3);
	private static final VoxelShape NORTE_SUR = Block.createCuboidShape(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
	private static final VoxelShape ESTE_OESTE = Block.createCuboidShape(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

	public PuertaVipBloque(Settings s) {
		super(s);
		setDefaultState(stateManager.getDefaultState().with(FACING, Direction.NORTH).with(COL, 0).with(FILA, 0));
	}

	@Override
	protected MapCodec<? extends Block> getCodec() {
		return CODEC;
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> b) {
		b.add(FACING, COL, FILA);
	}

	/** La derecha de quien mira la puerta de frente. */
	public static Direction derecha(Direction frente) {
		return frente.rotateYCounterclockwise();
	}

	public static BlockPos parte(BlockPos origen, Direction frente, int col, int fila) {
		return origen.offset(derecha(frente), col).up(fila);
	}

	/** La esquina de abajo a la izquierda (columna 0, fila 0) de la puerta a la que pertenece esta pieza. */
	public static BlockPos origen(BlockPos pos, BlockState s) {
		return pos.offset(derecha(s.get(FACING)), -s.get(COL)).down(s.get(FILA));
	}

	/** El centro de la puerta a la altura del suelo. */
	public static Vec3d centro(BlockPos origen, Direction frente) {
		Direction d = derecha(frente);
		return new Vec3d(origen.getX() + 0.5 + d.getOffsetX(), origen.getY(), origen.getZ() + 0.5 + d.getOffsetZ());
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		Direction frente = ctx.getHorizontalPlayerFacing().getOpposite();
		BlockPos o = ctx.getBlockPos();
		for (int c = 0; c < 3; c++) {
			for (int f = 0; f < 4; f++) {
				if (c == 0 && f == 0) {
					continue;
				}
				BlockPos p = parte(o, frente, c, f);
				if (ctx.getWorld().isOutOfHeightLimit(p) || !ctx.getWorld().getBlockState(p).canReplace(ctx)) {
					return null;
				}
			}
		}
		return getDefaultState().with(FACING, frente);
	}

	@Override
	public void onPlaced(World w, BlockPos pos, BlockState s, LivingEntity quien, ItemStack item) {
		Direction frente = s.get(FACING);
		for (int c = 0; c < 3; c++) {
			for (int f = 0; f < 4; f++) {
				if (c == 0 && f == 0) {
					continue;
				}
				w.setBlockState(parte(pos, frente, c, f), s.with(COL, c).with(FILA, f), Block.NOTIFY_ALL);
			}
		}
	}

	@Override
	public BlockState onBreak(World w, BlockPos pos, BlockState s, PlayerEntity jugador) {
		if (!w.isClient) {
			BlockPos o = origen(pos, s);
			Direction frente = s.get(FACING);
			for (int c = 0; c < 3; c++) {
				for (int f = 0; f < 4; f++) {
					BlockPos p = parte(o, frente, c, f);
					if (!p.equals(pos) && w.getBlockState(p).isOf(this)) {
						w.setBlockState(p, net.minecraft.block.Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
					}
				}
			}
		}
		return super.onBreak(w, pos, s, jugador);
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos pos, ShapeContext ctx) {
		return s.get(FACING).getAxis() == Direction.Axis.X ? ESTE_OESTE : NORTE_SUR;
	}

	@Override
	public ItemStack getPickStack(WorldView w, BlockPos pos, BlockState s) {
		return new ItemStack(PuertaVip.ITEM);
	}

	@Override
	protected BlockState rotate(BlockState s, BlockRotation r) {
		return s.with(FACING, r.rotate(s.get(FACING)));
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity p, BlockHitResult golpe) {
		if (w.isClient) {
			return ActionResult.SUCCESS;
		}
		if (p instanceof ServerPlayerEntity sp && w instanceof ServerWorld sw) {
			Epica.usarPuerta(sp, sw, pos, s);
		}
		return ActionResult.CONSUME;
	}
}
