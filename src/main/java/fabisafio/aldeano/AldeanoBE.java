package fabisafio.aldeano;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;

/** Recuerda qué lista de tratos tuvo el aldeano la última vez, para que al activarlo otra vez salga una distinta. */
public class AldeanoBE extends BlockEntity {
	int listaAnterior;

	public AldeanoBE(BlockPos pos, BlockState estado) {
		super(Aldeano.BE, pos, estado);
	}

	@Override
	protected void writeNbt(NbtCompound t, RegistryWrapper.WrapperLookup registros) {
		super.writeNbt(t, registros);
		t.putInt("ListaAnterior", listaAnterior);
	}

	@Override
	protected void readNbt(NbtCompound t, RegistryWrapper.WrapperLookup registros) {
		super.readNbt(t, registros);
		listaAnterior = t.getInt("ListaAnterior");
	}
}
