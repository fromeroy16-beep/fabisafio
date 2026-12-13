package fabisafio.casa.mixin;

import fabisafio.casa.Choques;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Las casas rodantes cuentan como sólidas para todo lo que se mueve: se camina en el techo y se choca con los costados. */
@Mixin(Entity.class)
public abstract class EntityMixin {
	@ModifyVariable(
		method = "adjustMovementForCollisions(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;Lnet/minecraft/world/World;Ljava/util/List;)Lnet/minecraft/util/math/Vec3d;",
		at = @At("HEAD"), argsOnly = true)
	private static List<VoxelShape> fabisafio$casaSolida(List<VoxelShape> lista, Entity quien, Vec3d mov, Box caja, World mundo) {
		return Choques.sumar(quien, caja.stretch(mov), mundo, lista);
	}
}
