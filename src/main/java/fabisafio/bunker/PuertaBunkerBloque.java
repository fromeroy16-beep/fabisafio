package fabisafio.bunker;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.world.BlockView;
import net.minecraft.item.ItemConvertible;
import net.minecraft.world.World;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Property;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.world.event.GameEvent;
import net.minecraft.util.math.random.Random;
import net.minecraft.state.StateManager;
import net.minecraft.block.AbstractBlock;
import org.jetbrains.annotations.Nullable;

public class PuertaBunkerBloque extends BlockWithEntity {
   public static final int ANCHO = 8;
   public static final int ALTO = 11;
   public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
   public static final BooleanProperty OPEN = Properties.OPEN;
   public static final IntProperty DX = IntProperty.of("dx", 0, 7);
   public static final IntProperty DY = IntProperty.of("dy", 0, 10);
   public static final boolean ABRE_HACIA_ATRAS = true;
   private static final int LARGO_ABIERTA = 3;
   private static final VoxelShape LOSA_Z = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
   private static final VoxelShape LOSA_X = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
   private static boolean desmontando = false;
   private final boolean grande;
   public static final MapCodec<PuertaBunkerBloque> CODEC = createCodec(props -> new PuertaBunkerBloque(props, false));

   public MapCodec<? extends BlockWithEntity> getCodec() {
      return CODEC;
   }

   public PuertaBunkerBloque(AbstractBlock.Settings props, boolean grande) {
      super(props);
      this.grande = grande;
      this.setDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateManager.getDefaultState()).with(FACING, Direction.NORTH))
                  .with(OPEN, Boolean.FALSE))
               .with(DX, 0))
            .with(DY, 0)
      );
   }

   protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, OPEN, DX, DY});
   }

   public static Direction derecha(Direction frente) {
      return frente.rotateYCounterclockwise();
   }

   public static BlockPos origen(BlockPos pos, BlockState s) {
      return pos.offset(derecha((Direction)s.get(FACING)).getOpposite(), (Integer)s.get(DX))
         .down((Integer)s.get(DY));
   }

   public static BlockPos celda(BlockPos origen, Direction frente, int dx, int dy) {
      return origen.offset(derecha(frente), dx).up(dy);
   }

   private boolean esDeEstaPuerta(BlockState s, Direction frente, int dx, int dy) {
      return s.isOf(this) && s.get(FACING) == frente && (Integer)s.get(DX) == dx && (Integer)s.get(DY) == dy;
   }

   private static boolean esHueco(BlockState s) {
      int dx = (Integer)s.get(DX);
      return (Boolean)s.get(OPEN) && dx >= 1 && dx <= 6;
   }

   public static Direction haciaAbierta(Direction frente) {
      return frente.getOpposite();
   }

   private boolean colocarHojas(World level, BlockPos o, Direction frente) {
      Direction hacia = haciaAbierta(frente);
      BlockState hoja = PuertaBunker.BLOQUE_HOJA.getDefaultState();
      boolean pendiente = false;

      for (int dx = 0; dx < 8; dx += 7) {
         for (int k = 1; k <= 3; k++) {
            for (int dy = 0; dy < 11; dy++) {
               BlockPos p = celda(o, frente, dx, dy).offset(hacia, k);
               if (level.canSetBlock(p) && level.getBlockState(p).isReplaceable()) {
                  if (!level.canPlace(hoja, p, ShapeContext.absent())) {
                     pendiente = true;
                  } else {
                     level.setBlockState(p, hoja, 2);
                  }
               }
            }
         }
      }

      return pendiente;
   }

   private void quitarHojas(World level, BlockPos o, Direction frente) {
      Direction hacia = haciaAbierta(frente);

      for (int dx = 0; dx < 8; dx += 7) {
         for (int k = 1; k <= 3; k++) {
            for (int dy = 0; dy < 11; dy++) {
               BlockPos p = celda(o, frente, dx, dy).offset(hacia, k);
               if (level.canSetBlock(p) && level.getBlockState(p).isOf(PuertaBunker.BLOQUE_HOJA)) {
                  level.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
               }
            }
         }
      }
   }

   public void scheduledTick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
      if ((Integer)state.get(DX) == 2 && (Integer)state.get(DY) == 0) {
         this.reaperturaAutomatica(state, level, pos);
      } else if ((Integer)state.get(DX) == 1 && (Integer)state.get(DY) == 0) {
         this.cierreAutomatico(state, level, pos);
      } else {
         if ((Boolean)state.get(OPEN)
            && (Integer)state.get(DX) == 0
            && (Integer)state.get(DY) == 0
            && this.colocarHojas(level, pos, (Direction)state.get(FACING))) {
            level.scheduleBlockTick(pos, this, 10);
         }
      }
   }

   private void cierreAutomatico(BlockState state, ServerWorld level, BlockPos pos) {
      BlockPos o = origen(pos, state);
      if (level.getBlockEntity(o) instanceof PuertaBunkerBE be) {
         long cuando = be.cierraEn();
         if (cuando >= 0L) {
            if (!(Boolean)state.get(OPEN)) {
               be.setCierraEn(-1L);
            } else {
               long ahora = level.getTime();
               if (ahora < cuando) {
                  level.scheduleBlockTick(pos, this, (int)Math.min(2147483647L, cuando - ahora));
               } else {
                  be.setCierraEn(-1L);
                  if (!MomentoBunker.gestionaPuerta(level, o)) {
                     this.poner(level, o, (Direction)state.get(FACING), false);
                  }
               }
            }
         }
      }
   }

   private void reaperturaAutomatica(BlockState state, ServerWorld level, BlockPos pos) {
      BlockPos o = origen(pos, state);
      if (level.getBlockEntity(o) instanceof PuertaBunkerBE be) {
         long cuando = be.abreEn();
         if (cuando >= 0L) {
            if ((Boolean)state.get(OPEN)) {
               be.setAbreEn(-1L);
            } else {
               long ahora = level.getTime();
               if (ahora < cuando) {
                  level.scheduleBlockTick(pos, this, (int)Math.min(2147483647L, cuando - ahora));
               } else {
                  be.setAbreEn(-1L);
                  if (MomentoBunker.gestionaPuerta(level, o)) {
                     this.poner(level, o, (Direction)state.get(FACING), true);
                  }
               }
            }
         }
      }
   }

   private void programarReapertura(World level, BlockPos o, BlockState cualquiera) {
      if (!this.grande && level instanceof ServerWorld sl && level.getBlockEntity(o) instanceof PuertaBunkerBE be) {
         if (MomentoBunker.gestionaPuerta(level, o)) {
            int ticks = Math.max(1, Config.PUERTA_REABRIR) * 20;
            be.setAbreEn(level.getTime() + ticks);
            sl.scheduleBlockTick(celda(o, (Direction)cualquiera.get(FACING), 2, 0), this, ticks);
         }
      }
   }

   private void programarCierre(World level, BlockPos o, BlockState cualquiera) {
      if (!this.grande && level instanceof ServerWorld sl && level.getBlockEntity(o) instanceof PuertaBunkerBE be) {
         if (MomentoBunker.gestionaPuerta(level, o)) {
            be.setCierraEn(-1L);
         } else {
            int ticks = Math.max(1, Config.PUERTA_AUTO) * 20;
            be.setCierraEn(level.getTime() + ticks);
            sl.scheduleBlockTick(celda(o, (Direction)cualquiera.get(FACING), 1, 0), this, ticks);
         }
      }
   }

   @Nullable
   public BlockState getPlacementState(ItemPlacementContext ctx) {
      Direction frente = ctx.getHorizontalPlayerFacing().getOpposite();
      BlockPos o = ctx.getBlockPos();
      World level = ctx.getWorld();
      if (o.getY() + 11 > level.getTopY()) {
         return null;
      }

      for (int dx = 0; dx < 8; dx++) {
         for (int dy = 0; dy < 11; dy++) {
            if (dx != 0 || dy != 0) {
               BlockPos p = celda(o, frente, dx, dy);
               if (!level.isInBuildLimit(p) || !level.getBlockState(p).canReplace(ctx)) {
                  return null;
               }
            }
         }
      }

      return (BlockState)((BlockState)((BlockState)((BlockState)this.getDefaultState().with(FACING, frente)).with(OPEN, Boolean.FALSE))
            .with(DX, 0))
         .with(DY, 0);
   }

   public void onPlaced(World level, BlockPos pos, BlockState state, @Nullable LivingEntity quien, ItemStack stack) {
      if (!level.isClient) {
         Direction frente = (Direction)state.get(FACING);

         for (int dx = 0; dx < 8; dx++) {
            for (int dy = 0; dy < 11; dy++) {
               if (dx != 0 || dy != 0) {
                  level.setBlockState(celda(pos, frente, dx, dy), (BlockState)((BlockState)state.with(DX, dx)).with(DY, dy), 2);
               }
            }
         }

         if (level.getBlockEntity(pos) instanceof PuertaBunkerBE be && this.hayRedstone(level, pos, frente)) {
            be.setAlimentada(true);
            this.poner(level, pos, frente, true);
         }
      }
   }

   public BlockState onBreak(World level, BlockPos pos, BlockState state, PlayerEntity player) {
      if (!level.isClient && !player.isCreative()) {
         Block.dropStack(level, pos, new ItemStack(this.grande ? (ItemConvertible)PuertaBunker.ITEM_GRANDE : (ItemConvertible)PuertaBunker.ITEM));
      }

      return super.onBreak(level, pos, state, player);
   }

   public void onStateReplaced(BlockState state, World level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.isOf(newState.getBlock()) && !desmontando && !level.isClient) {
         desmontando = true;

         try {
            Direction frente = (Direction)state.get(FACING);
            BlockPos o = origen(pos, state);
            this.quitarHojas(level, o, frente);

            for (int dx = 0; dx < 8; dx++) {
               for (int dy = 0; dy < 11; dy++) {
                  BlockPos p = celda(o, frente, dx, dy);
                  if (!p.equals(pos) && this.esDeEstaPuerta(level.getBlockState(p), frente, dx, dy)) {
                     level.setBlockState(p, Blocks.AIR.getDefaultState(), 35);
                  }
               }
            }
         } finally {
            desmontando = false;
         }
      }

      super.onStateReplaced(state, level, pos, newState, moving);
   }

   protected ActionResult onUse(BlockState state, World level, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
      boolean todos = !this.grande && Config.PUERTA_TODOS;
      if (!todos && !player.isCreative() && !player.hasPermissionLevel(2)) {
         return ActionResult.PASS;
      }

      if (!level.isClient) {
         BlockPos o = origen(pos, state);
         boolean abrir = !(Boolean)state.get(OPEN);
         this.poner(level, o, (Direction)state.get(FACING), abrir);
         if (abrir) {
            this.programarCierre(level, o, state);
         } else {
            this.programarReapertura(level, o, state);
         }
      }

      return ActionResult.success(level.isClient);
   }

   public void neighborUpdate(BlockState state, World level, BlockPos pos, Block bloque, BlockPos desde, boolean moviendo) {
      if (!level.isClient && !desmontando) {
         BlockPos o = origen(pos, state);
         Direction frente = (Direction)state.get(FACING);
         if (level.getBlockEntity(o) instanceof PuertaBunkerBE be) {
            if (this.grande || !Bunkers.enCaja(level, o)) {
               boolean alimentada = this.hayRedstone(level, o, frente);
               if (alimentada != be.estaAlimentada()) {
                  be.setAlimentada(alimentada);
                  this.poner(level, o, frente, alimentada);
               }
            }
         }
      }
   }

   private boolean hayRedstone(World level, BlockPos o, Direction frente) {
      for (int dx = 0; dx < 8; dx++) {
         for (int dy = 0; dy < 11; dy++) {
            if (level.isReceivingRedstonePower(celda(o, frente, dx, dy))) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean ponerPuerta(World level, BlockPos origen, boolean abierta) {
      BlockState s = level.getBlockState(origen);
      if (s.getBlock() instanceof PuertaBunkerBloque b) {
         b.poner(level, origen(origen, s), (Direction)s.get(FACING), abierta);
         return true;
      } else {
         return false;
      }
   }

   private void poner(World level, BlockPos o, Direction frente, boolean abierta) {
      if (level.getBlockEntity(o) instanceof PuertaBunkerBE be0) {
         be0.setCierraEn(-1L);
         be0.setAbreEn(-1L);
      }

      boolean cambio = false;

      for (int dx = 0; dx < 8; dx++) {
         for (int dy = 0; dy < 11; dy++) {
            BlockPos p = celda(o, frente, dx, dy);
            BlockState s = level.getBlockState(p);
            if (this.esDeEstaPuerta(s, frente, dx, dy) && (Boolean)s.get(OPEN) != abierta) {
               level.setBlockState(p, (BlockState)s.with(OPEN, abierta), 2);
               cambio = true;
            }
         }
      }

      if (cambio) {
         if (abierta) {
            level.scheduleBlockTick(o, this, 60);
         } else {
            this.quitarHojas(level, o, frente);
         }

         BlockPos centro = celda(o, frente, 4, 5);
         level.playSound(null, centro, abierta ? PuertaBunker.SONIDO_ABRIR : PuertaBunker.SONIDO_CERRAR, SoundCategory.BLOCKS, 3.0F, 1.0F);
         level.emitGameEvent(null, abierta ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, centro);
      }
   }

   private static VoxelShape losa(BlockState s) {
      return ((Direction)s.get(FACING)).getAxis() == Direction.Axis.Z ? LOSA_Z : LOSA_X;
   }

   public VoxelShape getOutlineShape(BlockState s, BlockView level, BlockPos pos, ShapeContext ctx) {
      return esHueco(s) ? VoxelShapes.empty() : losa(s);
   }

   public VoxelShape getCollisionShape(BlockState s, BlockView level, BlockPos pos, ShapeContext ctx) {
      return esHueco(s) ? VoxelShapes.empty() : losa(s);
   }

   public int getOpacity(BlockState s, BlockView level, BlockPos pos) {
      return esHueco(s) ? 0 : 15;
   }

   public boolean isTransparent(BlockState s, BlockView level, BlockPos pos) {
      return esHueco(s);
   }

   public BlockRenderType getRenderType(BlockState s) {
      return BlockRenderType.MODEL;
   }

   @Nullable
   public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
      return state.get(DX) == 0 && state.get(DY) == 0 ? new PuertaBunkerBE(pos, state) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World level, BlockState state, BlockEntityType<T> type) {
      return level.isClient ? validateTicker(type, PuertaBunker.BE, PuertaBunkerBE::tickCliente) : null;
   }
}

