package fabisafio.montana.mixin;

import fabisafio.montana.Montana;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las explosiones (creepers, TNT, bolas de fuego) no rompen nada de la montaña. */
@Mixin(Explosion.class)
public abstract class MontanaExplosionMixin {
	@Shadow
	@Final
	private World world;

	@Shadow
	public abstract List<BlockPos> getAffectedBlocks();

	@Inject(method = "collectBlocksAndDamageEntities", at = @At("TAIL"), require = 0)
	private void fabisafio$montana(CallbackInfo ci) {
		if (Montana.activa && !world.isClient) {
			getAffectedBlocks().removeIf(p -> Montana.protegido(world, p));
		}
	}
}
