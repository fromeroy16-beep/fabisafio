package fabisafio.mixin;

import fabisafio.cambios.Cambios;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Respirar bajo el agua: las puertas pueden quedar llenas de agua (como en el prototipo). */
@Mixin(DoorBlock.class)
public abstract class DoorBlockMixin extends Block {
	private DoorBlockMixin(Settings s) {
		super(s);
	}

	@Inject(method = "appendProperties", at = @At("TAIL"))
	private void fabisafio$propiedadAgua(StateManager.Builder<Block, BlockState> b, CallbackInfo ci) {
		if ((Object) this.getClass() == DoorBlock.class) {
			b.add(Properties.WATERLOGGED);
		}
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void fabisafio$sinAguaPorDefecto(BlockSetType tipo, Settings s, CallbackInfo ci) {
		if (this.getDefaultState().contains(Properties.WATERLOGGED)) {
			this.setDefaultState(this.getDefaultState().with(Properties.WATERLOGGED, false));
		}
	}

	@Inject(method = "getPlacementState", at = @At("RETURN"), cancellable = true)
	private void fabisafio$colocarEnAgua(ItemPlacementContext ctx, CallbackInfoReturnable<BlockState> cir) {
		BlockState s = cir.getReturnValue();
		if (s != null && s.contains(Properties.WATERLOGGED)) {
			World w = ctx.getWorld();
			BlockPos pos = ctx.getBlockPos();
			boolean agua = !w.isClient() && Cambios.activo("respirar-bajo-agua") && w.getFluidState(pos).isIn(FluidTags.WATER)
				&& w.getFluidState(pos.up()).isIn(FluidTags.WATER);
			cir.setReturnValue(s.with(Properties.WATERLOGGED, agua));
		}
	}

	@Inject(method = "getStateForNeighborUpdate", at = @At("HEAD"))
	private void fabisafio$mantenerAgua(BlockState s, Direction d, BlockState vecino, WorldAccess w, BlockPos pos, BlockPos posVecino,
		CallbackInfoReturnable<BlockState> cir) {
		if (s.contains(Properties.WATERLOGGED) && s.get(Properties.WATERLOGGED)) {
			w.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(w));
		}
	}

	@Override
	protected FluidState getFluidState(BlockState s) {
		return s.contains(Properties.WATERLOGGED) && s.get(Properties.WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(s);
	}
}
