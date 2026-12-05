package fabisafio.bunker;

import net.minecraft.item.ItemPlacementContext;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Property;
import net.minecraft.state.StateManager;
import net.minecraft.block.AbstractBlock;
import org.jetbrains.annotations.Nullable;

public class LadrilloBunkerBloque extends Block {
   public static final IntProperty PX = IntProperty.of("px", 0, 3);
   public static final IntProperty PY = IntProperty.of("py", 0, 3);
   public static final IntProperty PZ = IntProperty.of("pz", 0, 3);

   public LadrilloBunkerBloque(AbstractBlock.Settings props) {
      super(props);
      this.setDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateManager.getDefaultState()).with(PX, 0)).with(PY, 0)).with(PZ, 0)
      );
   }

   protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{PX, PY, PZ});
   }

   private BlockState conPosicion(BlockState s, BlockPos pos) {
      return (BlockState)((BlockState)((BlockState)s.with(PX, Math.floorMod(pos.getX(), 4)))
            .with(PY, Math.floorMod(pos.getY(), 4)))
         .with(PZ, Math.floorMod(pos.getZ(), 4));
   }

   @Nullable
   public BlockState getPlacementState(ItemPlacementContext ctx) {
      return this.conPosicion(this.getDefaultState(), ctx.getBlockPos());
   }

   public void onBlockAdded(BlockState state, World level, BlockPos pos, BlockState anterior, boolean moviendo) {
      if (!level.isClient) {
         BlockState correcto = this.conPosicion(state, pos);
         if (correcto != state) {
            level.setBlockState(pos, correcto, 2);
         }
      }

      super.onBlockAdded(state, level, pos, anterior, moviendo);
   }
}

