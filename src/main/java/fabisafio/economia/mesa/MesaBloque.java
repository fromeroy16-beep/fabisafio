package fabisafio.economia.mesa;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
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
import org.jetbrains.annotations.Nullable;

/**
 * Una pieza de una mesa de apuestas. Cada juego mide lo suyo (largo hacia donde mira, ancho hacia la derecha);
 * I y J dicen qué pieza es. La pieza (0,0) es la maestra: ahí se abre la partida y, en la ruleta, vive el giro.
 */
public class MesaBloque extends BlockWithEntity {
	public static final MapCodec<MesaBloque> CODEC = createCodec(s -> new MesaBloque(s, JuegoMesa.BLACKJACK));
	public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
	public static final IntProperty I = IntProperty.of("i", 0, 3);
	public static final IntProperty J = IntProperty.of("j", 0, 3);
	private static final Map<Integer, VoxelShape> FORMAS = new ConcurrentHashMap<>();
	public final JuegoMesa juego;

	public MesaBloque(Settings s, JuegoMesa juego) {
		super(s);
		this.juego = juego;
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
		return BlockRenderType.MODEL;
	}

	// ---- geometría de la mesa ----

	public static Direction largo(BlockState s) {
		return s.get(FACING);
	}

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

	/** Las cajas (de 0 a 16, mirando al norte) de una pieza: el tablero, el borde, las patas y, en la ruleta, el pie central. */
	private static List<int[]> cajas(JuegoMesa juego, int i, int j) {
		List<int[]> r = new ArrayList<>();
		int l = juego.largo;
		int a = juego.ancho;
		r.add(new int[] {0, 10, 0, 16, 13, 16});
		boolean lejos = i == l - 1;
		boolean cerca = i == 0;
		boolean oeste = j == 0;
		boolean este = j == a - 1;
		if (lejos) {
			r.add(new int[] {0, 13, 0, 16, 15, 2});
		}
		if (cerca) {
			r.add(new int[] {0, 13, 14, 16, 15, 16});
		}
		if (oeste) {
			r.add(new int[] {0, 13, 0, 2, 15, 16});
		}
		if (este) {
			r.add(new int[] {14, 13, 0, 16, 15, 16});
		}
		int x0 = oeste ? 1 : (este ? 12 : -1);
		int z0 = lejos ? 1 : (cerca ? 12 : -1);
		if (x0 >= 0 && z0 >= 0) {
			r.add(new int[] {x0, 0, z0, x0 + 3, 10, z0 + 3});
		}
		if (juego == JuegoMesa.RULETA && (i == 1 || i == 2) && (j == 1 || j == 2)) {
			int px = j == 1 ? 8 : 0;
			int pz = i == 2 ? 8 : 0;
			r.add(new int[] {px, 0, pz, px + 8, 10, pz + 8});
		}
		return r;
	}

	private static VoxelShape forma(JuegoMesa juego, Direction facing, int i, int j) {
		int clave = ((juego.ordinal() * 4 + facing.getHorizontal()) * 4 + i) * 4 + j;
		return FORMAS.computeIfAbsent(clave, k -> {
			int giros = (facing.getHorizontal() + 2) % 4;
			VoxelShape v = VoxelShapes.empty();
			for (int[] c : cajas(juego, i, j)) {
				double x0 = c[0] / 16.0;
				double z0 = c[2] / 16.0;
				double x1 = c[3] / 16.0;
				double z1 = c[5] / 16.0;
				for (int g = 0; g < giros; g++) {
					double nx0 = 1.0 - z1;
					double nx1 = 1.0 - z0;
					double nz0 = x0;
					double nz1 = x1;
					x0 = nx0;
					x1 = nx1;
					z0 = nz0;
					z1 = nz1;
				}
				v = VoxelShapes.union(v, VoxelShapes.cuboid(x0, c[1] / 16.0, z0, x1, c[4] / 16.0, z1));
			}
			return v;
		});
	}

	@Override
	protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos pos, ShapeContext ctx) {
		return forma(juego, s.get(FACING), s.get(I), s.get(J));
	}

	// ---- poner, usar y quitar ----

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState s) {
		if (s.get(I) != 0 || s.get(J) != 0) {
			return null;
		}
		return juego == JuegoMesa.RULETA ? new RuletaBE(pos, s) : (juego == JuegoMesa.RULETA_RUSA ? new RusaBE(pos, s) : null);
	}

	/** Cuando se pone la pieza (0,0), se ponen las demás. */
	@Override
	public void onPlaced(World w, BlockPos pos, BlockState s, @Nullable LivingEntity quien, ItemStack pila) {
		if (w.isClient || s.get(I) != 0 || s.get(J) != 0) {
			return;
		}
		Direction u = largo(s);
		for (int i = 0; i < juego.largo; i++) {
			for (int j = 0; j < juego.ancho; j++) {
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
			for (int i = 0; i < juego.largo; i++) {
				for (int j = 0; j < juego.ancho; j++) {
					BlockPos q = pieza(m, u, i, j);
					if (!q.equals(pos) && w.getBlockState(q).getBlock() == this) {
						w.setBlockState(q, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
					}
				}
			}
		}
		return super.onBreak(w, pos, s, jugador);
	}

	@Override
	protected ActionResult onUse(BlockState s, World w, BlockPos pos, PlayerEntity p, BlockHitResult golpe) {
		if (w.isClient) {
			return ActionResult.SUCCESS;
		}
		if (p instanceof ServerPlayerEntity sp) {
			fabisafio.economia.mesa.Apuestas.abrir(sp, maestro(pos, s), juego);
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
