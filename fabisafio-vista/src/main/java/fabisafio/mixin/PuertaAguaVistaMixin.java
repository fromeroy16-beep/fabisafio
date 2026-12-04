package fabisafio.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Solo la forma del bloque: las puertas tienen la propiedad "waterlogged" igual que en el servidor.
 * Sin esto el cliente numera los estados de bloque distinto y se cae al entrar ("error de protocolo de red").
 * No lleva ninguna regla: quien decide cuando se llena de agua es el servidor.
 */
@Mixin(DoorBlock.class)
public abstract class PuertaAguaVistaMixin extends Block {
	private PuertaAguaVistaMixin(Settings s) {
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

	@Override
	protected FluidState getFluidState(BlockState s) {
		return s.contains(Properties.WATERLOGGED) && s.get(Properties.WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(s);
	}
}
