package fabisafio.radio.mixin;

import fabisafio.radio.Radio;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con la radio en la mano, ese brazo se levanta y la apoya en el hombro. */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
	/** Brazo casi vertical, un poco hacia adelante (en radianes). Ajustable. */
	private static final float CABECEO = -2.6f;
	private static final float GIRO = -0.12f;
	private static final float ALABEO = 0.08f;

	@Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void fabisafio$radioAlHombro(LivingEntity e, float f, float g, float h, float i, float j, CallbackInfo ci) {
		if (!(e instanceof PlayerEntity p)) {
			return;
		}
		boolean principal = p.getMainHandStack().isOf(Radio.ITEM);
		if (!principal && !p.getOffHandStack().isOf(Radio.ITEM)) {
			return;
		}
		if (p.isFallFlying() || p.isSwimming() || p.isSleeping() || p.isClimbing()) {
			return;
		}
		boolean derecha = principal == (p.getMainArm() == Arm.RIGHT);
		BipedEntityModel<?> m = (BipedEntityModel<?>) (Object) this;
		ModelPart brazo = derecha ? m.rightArm : m.leftArm;
		float lado = derecha ? 1f : -1f;
		brazo.pitch = CABECEO;
		brazo.yaw = lado * GIRO;
		brazo.roll = lado * ALABEO;
	}
}
