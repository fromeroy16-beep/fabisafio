package fabisafio.mixin;

import fabisafio.cliente.JabalinasCliente;
import fabisafio.coliseo.JabalinaItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.TridentEntityRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La jabalina lanzada se dibuja con su propio modelo (la lanza pixelada) y no como un tridente. */
@Mixin(TridentEntityRenderer.class)
public abstract class TridentEntityRendererMixin {
	@Inject(method = "render(Lnet/minecraft/entity/projectile/TridentEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
		at = @At("HEAD"), cancellable = true)
	private void fabisafio$jabalina(TridentEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider vc, int luz, CallbackInfo ci) {
		ItemStack s = e.getItemStack();
		if (!(s.getItem() instanceof JabalinaItem)) {
			// el cliente no conoce el objeto del tridente: el servidor avisa de cuáles son jabalinas
			net.minecraft.text.Text n = e.getCustomName();
			boolean marcada = n != null && n.getString().startsWith("\u2063jabalina");
			if (!marcada && !JabalinasCliente.es(e.getId())) {
				return;
			}
			s = new ItemStack(Registries.ITEM.get(Identifier.of("fabisafio", "jabalina")));
		}
		m.push();
		m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.lerp(delta, e.prevYaw, e.getYaw()) - 90.0F));
		m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(delta, e.prevPitch, e.getPitch())));
		// el dibujo de la lanza apunta a 45° hacia arriba: se gira para que la punta vaya hacia delante
		m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45.0F));
		m.scale(2.0F, 2.0F, 2.0F);
		MinecraftClient.getInstance().getItemRenderer().renderItem(s, ModelTransformationMode.FIXED, luz, OverlayTexture.DEFAULT_UV, m, vc,
			e.getWorld(), e.getId());
		m.pop();
		ci.cancel();
	}
}
