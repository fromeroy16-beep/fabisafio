package fabisafio.montana;

import java.util.function.BiPredicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Aviso al Fabisafío principal: "este bloque está protegido por la montaña" (se conecta por el entrypoint fabisafio:proteccion). */
public class ProteccionMontana implements BiPredicate<World, BlockPos> {
	@Override
	public boolean test(World w, BlockPos p) {
		return Montana.protegido(w, p);
	}
}
