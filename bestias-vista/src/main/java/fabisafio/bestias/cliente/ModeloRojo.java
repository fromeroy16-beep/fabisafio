package fabisafio.bestias.cliente;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.util.math.MathHelper;

/** El creeper rojo del prototipo: cabeza grande, cuerpo chico y cuatro patas cortas (mismas medidas). */
public class ModeloRojo extends SinglePartEntityModel<CreeperEntity> {
	private final ModelPart raiz, cabeza, td, ti, dd, di;

	public ModeloRojo(ModelPart raiz) {
		this.raiz = raiz;
		this.cabeza = raiz.getChild("cabeza");
		this.td = raiz.getChild("pata_trasera_derecha");
		this.ti = raiz.getChild("pata_trasera_izquierda");
		this.dd = raiz.getChild("pata_delantera_derecha");
		this.di = raiz.getChild("pata_delantera_izquierda");
	}

	public static TexturedModelData datos() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("cabeza", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F, Dilation.NONE), ModelTransform.pivot(0.0F, 18.0F, 0.0F));
		r.addChild("cuerpo", ModelPartBuilder.create().uv(32, 0).cuboid(-2.0F, -2.0F, -2.0F, 4.0F, 2.0F, 4.0F).uv(32, 10).cuboid(-4.0F, 0.0F, -4.0F, 8.0F, 1.0F, 8.0F), ModelTransform.pivot(0.0F, 20.0F, 0.0F));
		ModelPartBuilder pata = ModelPartBuilder.create().uv(0, 18).cuboid(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F);
		r.addChild("pata_trasera_derecha", pata, ModelTransform.pivot(-3.0F, 21.0F, 3.0F));
		r.addChild("pata_trasera_izquierda", pata, ModelTransform.pivot(3.0F, 21.0F, 3.0F));
		r.addChild("pata_delantera_derecha", pata, ModelTransform.pivot(-3.0F, 21.0F, -3.0F));
		r.addChild("pata_delantera_izquierda", pata, ModelTransform.pivot(3.0F, 21.0F, -3.0F));
		return TexturedModelData.of(md, 64, 32);
	}

	@Override
	public ModelPart getPart() {
		return raiz;
	}

	@Override
	public void setAngles(CreeperEntity e, float limb, float dist, float edad, float yaw, float pitch) {
		cabeza.yaw = yaw * 0.017453292F * 0.3F;
		float a = MathHelper.cos(limb * 0.6662F) * 1.4F * dist;
		float b = MathHelper.cos(limb * 0.6662F + 3.1415927F) * 1.4F * dist;
		td.pitch = a;
		ti.pitch = b;
		dd.pitch = b;
		di.pitch = a;
	}
}
