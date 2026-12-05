package fabisafio.creepers.metal;

import java.util.EnumSet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;

/** Mecha de 1,5 s como la del creeper normal: se enciende a 3 bloques y se cancela si te alejas mucho. */
public class MetalFuseGoal extends Goal {
	private final MetalCreeperEntity c;
	private LivingEntity objetivo;

	public MetalFuseGoal(MetalCreeperEntity c) {
		this.c = c;
		this.setControls(EnumSet.of(Goal.Control.MOVE));
	}

	@Override
	public boolean canStart() {
		if (this.c.getFuseDir() > 0) {
			return true;
		}
		LivingEntity t = this.c.getTarget();
		return t != null && this.c.squaredDistanceTo(t) < 9.0;
	}

	@Override
	public void start() {
		this.c.getNavigation().stop();
		this.objetivo = this.c.getTarget();
	}

	@Override
	public void stop() {
		this.objetivo = null;
		this.c.setFuseDir(-1);
	}

	@Override
	public boolean shouldRunEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (this.objetivo != null && this.objetivo.isAlive() && this.c.squaredDistanceTo(this.objetivo) <= 49.0
			&& this.c.getVisibilityCache().canSee(this.objetivo)) {
			this.c.setFuseDir(1);
		} else {
			this.c.setFuseDir(-1);
		}
	}
}
