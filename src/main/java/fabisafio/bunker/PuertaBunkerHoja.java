package fabisafio.bunker;

import net.minecraft.item.ItemStack;
import net.minecraft.world.BlockView;
import net.minecraft.item.ItemConvertible;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockRenderType;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.world.WorldView;
import net.minecraft.block.AbstractBlock;

public class PuertaBunkerHoja extends Block {
   public PuertaBunkerHoja(AbstractBlock.Settings props) {
      super(props);
   }

   public BlockRenderType getRenderType(BlockState s) {
      return BlockRenderType.MODEL;
   }

   public VoxelShape getOutlineShape(BlockState s, BlockView level, BlockPos pos, ShapeContext ctx) {
      return VoxelShapes.empty();
   }

   public VoxelShape getCollisionShape(BlockState s, BlockView level, BlockPos pos, ShapeContext ctx) {
      return VoxelShapes.fullCube();
   }

   public VoxelShape getCameraCollisionShape(BlockState s, BlockView level, BlockPos pos, ShapeContext ctx) {
      return VoxelShapes.empty();
   }

   public boolean isTransparent(BlockState s, BlockView level, BlockPos pos) {
      return true;
   }

   public float getAmbientOcclusionLightLevel(BlockState s, BlockView level, BlockPos pos) {
      return 1.0F;
   }

   public ItemStack getPickStack(WorldView level, BlockPos pos, BlockState state) {
      return new ItemStack((ItemConvertible)PuertaBunker.ITEM);
   }
}

