package fabisafio.mixin;

import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Deja ver las metas de IA de un mob (el Rey Wither las vacía: se mueve y ataca con código propio). */
@Mixin(MobEntity.class)
public interface MobEntityMetasAccess {
	@Accessor("goalSelector")
	GoalSelector fabisafio$metas();
}
