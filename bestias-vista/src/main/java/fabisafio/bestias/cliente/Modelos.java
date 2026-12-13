package fabisafio.bestias.cliente;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;

/** Generado por gen.py: los modelos de las bestias y los accesorios (con su textura en assets). */
public final class Modelos {
	private Modelos() {
	}

	public static TexturedModelData hongo_venenoso() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("cuerpo", ModelPartBuilder.create().uv(0, 17).cuboid(-3.0F, -9.0F, -3.0F, 6.0F, 7.0F, 6.0F, new Dilation(0.0F)).uv(0, 0).cuboid(-6.0F, -14.0F, -6.0F, 12.0F, 5.0F, 12.0F, new Dilation(0.0F)).uv(24, 17).cuboid(-4.0F, -16.0F, -4.0F, 8.0F, 2.0F, 8.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("pieI", ModelPartBuilder.create().uv(56, 17).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(-1.5F, 22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("pieD", ModelPartBuilder.create().uv(0, 30).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(1.5F, 22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 64);
	}

	public static TexturedModelData pulpo_rio() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("manto", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -9.0F, -4.0F, 8.0F, 9.0F, 8.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 15.0F, 0.0F, -0.35F, 0.0F, 0.0F));
		r.addChild("t0", ModelPartBuilder.create().uv(32, 0).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 15.0F, 2.6F, 0.0F, 0.0F, 0.0F));
		r.addChild("t1", ModelPartBuilder.create().uv(40, 0).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(1.84F, 15.0F, 1.84F, 0.0F, 0.0F, 0.0F));
		r.addChild("t2", ModelPartBuilder.create().uv(48, 0).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(2.6F, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("t3", ModelPartBuilder.create().uv(56, 0).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(1.84F, 15.0F, -1.84F, 0.0F, 0.0F, 0.0F));
		r.addChild("t4", ModelPartBuilder.create().uv(0, 17).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 15.0F, -2.6F, 0.0F, 0.0F, 0.0F));
		r.addChild("t5", ModelPartBuilder.create().uv(8, 17).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(-1.84F, 15.0F, -1.84F, 0.0F, 0.0F, 0.0F));
		r.addChild("t6", ModelPartBuilder.create().uv(16, 17).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(-2.6F, 15.0F, -0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("t7", ModelPartBuilder.create().uv(24, 17).cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(-1.84F, 15.0F, 1.84F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 32);
	}

	public static TexturedModelData nautilus_volador() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("concha", ModelPartBuilder.create().uv(0, 0).cuboid(-3.0F, -7.0F, -3.0F, 6.0F, 12.0F, 10.0F, new Dilation(0.0F)).uv(0, 22).cuboid(-2.0F, -5.0F, 7.0F, 4.0F, 7.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 16.0F, 1.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("cabeza", ModelPartBuilder.create().uv(32, 0).cuboid(-3.0F, -2.0F, -5.0F, 6.0F, 5.0F, 5.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 17.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("c0", ModelPartBuilder.create().uv(12, 22).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.of(-2.0F, 18.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("c1", ModelPartBuilder.create().uv(26, 22).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 18.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("c2", ModelPartBuilder.create().uv(40, 22).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.of(2.0F, 18.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("c3", ModelPartBuilder.create().uv(0, 31).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.of(-1.0F, 20.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("c4", ModelPartBuilder.create().uv(14, 31).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.of(1.0F, 20.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("c5", ModelPartBuilder.create().uv(28, 31).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 21.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 64);
	}

	public static TexturedModelData abejorro() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("cuerpo", ModelPartBuilder.create().uv(32, 0).cuboid(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 5.0F, new Dilation(0.0F)).uv(0, 0).cuboid(-4.0F, -4.0F, 2.0F, 8.0F, 8.0F, 8.0F, new Dilation(0.0F)).uv(32, 25).cuboid(-1.0F, -1.0F, 10.0F, 2.0F, 2.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 18.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("cabeza", ModelPartBuilder.create().uv(0, 16).cuboid(-2.0F, -2.0F, -4.0F, 5.0F, 5.0F, 4.0F, new Dilation(0.0F)).uv(40, 25).cuboid(-2.0F, -5.0F, -4.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(44, 25).cuboid(2.0F, -5.0F, -4.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 18.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("alaI", ModelPartBuilder.create().uv(18, 16).cuboid(0.0F, 0.0F, -1.0F, 7.0F, 0.0F, 9.0F, new Dilation(0.0F)), ModelTransform.of(1.0F, 14.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("alaD", ModelPartBuilder.create().uv(0, 25).cuboid(-7.0F, 0.0F, -1.0F, 7.0F, 0.0F, 9.0F, new Dilation(0.0F)), ModelTransform.of(-1.0F, 14.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("patas", ModelPartBuilder.create().uv(48, 25).cuboid(-3.0F, 0.0F, -2.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(52, 25).cuboid(2.0F, 0.0F, -2.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(56, 25).cuboid(-3.0F, 0.0F, 1.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(60, 25).cuboid(2.0F, 0.0F, 1.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 64);
	}

	public static TexturedModelData erizo() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("cuerpo", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -6.0F, -5.0F, 8.0F, 5.0F, 10.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("hocico", ModelPartBuilder.create().uv(36, 0).cuboid(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F, new Dilation(0.0F)).uv(60, 19).cuboid(-0.5F, -1.0F, -4.0F, 1.0F, 1.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 21.0F, -5.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("p0", ModelPartBuilder.create().uv(48, 0).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-3.5F, 18.2F, -4.0F, 0.35F, 0.0F, 0.9F));
		r.addChild("p1", ModelPartBuilder.create().uv(52, 0).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-2.33F, 18.1F, -4.0F, 0.35F, 0.0F, 0.6F));
		r.addChild("p2", ModelPartBuilder.create().uv(56, 0).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-1.17F, 18.0F, -4.0F, 0.35F, 0.0F, 0.3F));
		r.addChild("p3", ModelPartBuilder.create().uv(60, 0).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 17.9F, -4.0F, 0.35F, 0.0F, -0.0F));
		r.addChild("p4", ModelPartBuilder.create().uv(0, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(1.17F, 18.0F, -4.0F, 0.35F, 0.0F, -0.3F));
		r.addChild("p5", ModelPartBuilder.create().uv(4, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(2.33F, 18.1F, -4.0F, 0.35F, 0.0F, -0.6F));
		r.addChild("p6", ModelPartBuilder.create().uv(8, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(3.5F, 18.2F, -4.0F, 0.35F, 0.0F, -0.9F));
		r.addChild("p7", ModelPartBuilder.create().uv(12, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-3.5F, 18.2F, -1.9F, 0.47F, 0.0F, 0.9F));
		r.addChild("p8", ModelPartBuilder.create().uv(16, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-2.33F, 18.1F, -1.9F, 0.47F, 0.0F, 0.6F));
		r.addChild("p9", ModelPartBuilder.create().uv(20, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-1.17F, 18.0F, -1.9F, 0.47F, 0.0F, 0.3F));
		r.addChild("p10", ModelPartBuilder.create().uv(24, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 17.9F, -1.9F, 0.47F, 0.0F, -0.0F));
		r.addChild("p11", ModelPartBuilder.create().uv(28, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(1.17F, 18.0F, -1.9F, 0.47F, 0.0F, -0.3F));
		r.addChild("p12", ModelPartBuilder.create().uv(32, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(2.33F, 18.1F, -1.9F, 0.47F, 0.0F, -0.6F));
		r.addChild("p13", ModelPartBuilder.create().uv(36, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(3.5F, 18.2F, -1.9F, 0.47F, 0.0F, -0.9F));
		r.addChild("p14", ModelPartBuilder.create().uv(40, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-3.5F, 18.2F, 0.2F, 0.59F, 0.0F, 0.9F));
		r.addChild("p15", ModelPartBuilder.create().uv(44, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-2.33F, 18.1F, 0.2F, 0.59F, 0.0F, 0.6F));
		r.addChild("p16", ModelPartBuilder.create().uv(48, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-1.17F, 18.0F, 0.2F, 0.59F, 0.0F, 0.3F));
		r.addChild("p17", ModelPartBuilder.create().uv(52, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 17.9F, 0.2F, 0.59F, 0.0F, -0.0F));
		r.addChild("p18", ModelPartBuilder.create().uv(56, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(1.17F, 18.0F, 0.2F, 0.59F, 0.0F, -0.3F));
		r.addChild("p19", ModelPartBuilder.create().uv(60, 15).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(2.33F, 18.1F, 0.2F, 0.59F, 0.0F, -0.6F));
		r.addChild("p20", ModelPartBuilder.create().uv(0, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(3.5F, 18.2F, 0.2F, 0.59F, 0.0F, -0.9F));
		r.addChild("p21", ModelPartBuilder.create().uv(4, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-3.5F, 18.2F, 2.3F, 0.71F, 0.0F, 0.9F));
		r.addChild("p22", ModelPartBuilder.create().uv(8, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-2.33F, 18.1F, 2.3F, 0.71F, 0.0F, 0.6F));
		r.addChild("p23", ModelPartBuilder.create().uv(12, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-1.17F, 18.0F, 2.3F, 0.71F, 0.0F, 0.3F));
		r.addChild("p24", ModelPartBuilder.create().uv(16, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 17.9F, 2.3F, 0.71F, 0.0F, -0.0F));
		r.addChild("p25", ModelPartBuilder.create().uv(20, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(1.17F, 18.0F, 2.3F, 0.71F, 0.0F, -0.3F));
		r.addChild("p26", ModelPartBuilder.create().uv(24, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(2.33F, 18.1F, 2.3F, 0.71F, 0.0F, -0.6F));
		r.addChild("p27", ModelPartBuilder.create().uv(28, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(3.5F, 18.2F, 2.3F, 0.71F, 0.0F, -0.9F));
		r.addChild("p28", ModelPartBuilder.create().uv(32, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-3.5F, 18.2F, 4.4F, 0.83F, 0.0F, 0.9F));
		r.addChild("p29", ModelPartBuilder.create().uv(36, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-2.33F, 18.1F, 4.4F, 0.83F, 0.0F, 0.6F));
		r.addChild("p30", ModelPartBuilder.create().uv(40, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(-1.17F, 18.0F, 4.4F, 0.83F, 0.0F, 0.3F));
		r.addChild("p31", ModelPartBuilder.create().uv(44, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 17.9F, 4.4F, 0.83F, 0.0F, -0.0F));
		r.addChild("p32", ModelPartBuilder.create().uv(48, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(1.17F, 18.0F, 4.4F, 0.83F, 0.0F, -0.3F));
		r.addChild("p33", ModelPartBuilder.create().uv(52, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(2.33F, 18.1F, 4.4F, 0.83F, 0.0F, -0.6F));
		r.addChild("p34", ModelPartBuilder.create().uv(56, 19).cuboid(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(3.5F, 18.2F, 4.4F, 0.83F, 0.0F, -0.9F));
		return TexturedModelData.of(md, 64, 32);
	}

	public static TexturedModelData acc_pirata() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("head", ModelPartBuilder.create().uv(0, 0).cuboid(-5.0F, -9.0F, -5.0F, 10.0F, 1.0F, 10.0F, new Dilation(0.5F)).uv(0, 11).cuboid(-4.0F, -12.0F, -4.0F, 8.0F, 3.0F, 8.0F, new Dilation(0.1F)).uv(32, 11).cuboid(-4.0F, -9.0F, -4.0F, 8.0F, 2.0F, 8.0F, new Dilation(0.4F)).uv(6, 39).cuboid(-1.0F, -10.0F, -6.0F, 3.0F, 1.0F, 1.0F, new Dilation(0.0F)).uv(32, 32).cuboid(-6.0F, -10.0F, -1.0F, 1.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(40, 32).cuboid(5.0F, -10.0F, -1.0F, 1.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(8, 22).cuboid(-4.0F, -6.0F, -4.0F, 8.0F, 1.0F, 8.0F, new Dilation(0.3F)).uv(56, 32).cuboid(0.0F, -6.0F, -5.0F, 3.0F, 2.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("body", ModelPartBuilder.create().uv(0, 32).cuboid(-4.0F, 9.0F, -2.0F, 8.0F, 3.0F, 4.0F, new Dilation(0.35F)).uv(0, 39).cuboid(-1.0F, 9.0F, -3.0F, 2.0F, 2.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("rightLeg", ModelPartBuilder.create().uv(40, 22).cuboid(-1.0F, 6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new Dilation(0.35F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("rightArm", ModelPartBuilder.create().uv(24, 32).cuboid(-1.0F, 6.0F, -1.0F, 2.0F, 5.0F, 2.0F, new Dilation(0.1F)).uv(0, 22).cuboid(-1.0F, 10.0F, -1.0F, 2.0F, 8.0F, 2.0F, new Dilation(-0.25F)).uv(48, 32).cuboid(-1.0F, 17.0F, -1.0F, 2.0F, 2.0F, 2.0F, new Dilation(0.35F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 64);
	}

	public static TexturedModelData acc_arco() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("rightArm", ModelPartBuilder.create().uv(0, 0).cuboid(-1.0F, 10.0F, -7.0F, 1.0F, 1.0F, 14.0F, new Dilation(0.1F)).uv(30, 0).cuboid(0.0F, 11.0F, -7.0F, 1.0F, 1.0F, 14.0F, new Dilation(-0.4F)).uv(0, 15).cuboid(-1.0F, 8.0F, -2.0F, 1.0F, 1.0F, 4.0F, new Dilation(0.15F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 32);
	}

	public static TexturedModelData acc_armado() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("head", ModelPartBuilder.create().uv(20, 21).cuboid(1.0F, -8.0F, -4.0F, 1.0F, 3.0F, 0.0F, new Dilation(0.05F)).uv(22, 21).cuboid(2.0F, -6.0F, -4.0F, 1.0F, 2.0F, 0.0F, new Dilation(0.05F)).uv(24, 21).cuboid(-2.0F, -8.0F, -3.0F, 3.0F, 0.0F, 1.0F, new Dilation(0.05F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("body", ModelPartBuilder.create().uv(26, 12).cuboid(-3.0F, 1.0F, -2.0F, 1.0F, 4.0F, 0.0F, new Dilation(0.05F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("ojos", ModelPartBuilder.create().uv(32, 21).cuboid(-3.0F, -5.0F, -4.0F, 2.0F, 1.0F, 0.0F, new Dilation(0.06F)).uv(36, 21).cuboid(1.0F, -5.0F, -4.0F, 2.0F, 1.0F, 0.0F, new Dilation(0.06F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("monton", ModelPartBuilder.create().uv(0, 0).cuboid(-6.0F, -6.0F, -2.0F, 6.0F, 6.0F, 6.0F, new Dilation(0.0F)).uv(0, 12).cuboid(1.0F, -3.0F, -4.0F, 7.0F, 3.0F, 6.0F, new Dilation(0.0F)).uv(28, 12).cuboid(-8.0F, -2.0F, 3.0F, 10.0F, 2.0F, 2.0F, new Dilation(0.0F)).uv(24, 0).cuboid(2.0F, -2.0F, -7.0F, 2.0F, 2.0F, 9.0F, new Dilation(0.0F)).uv(0, 21).cuboid(-3.0F, -2.0F, 5.0F, 8.0F, 2.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 32);
	}

	public static TexturedModelData acc_hinchado() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-6.0F, 0.0F, -5.0F, 12.0F, 12.0F, 9.0F, new Dilation(0.0F)).uv(14, 21).cuboid(-5.0F, 2.0F, -7.0F, 10.0F, 8.0F, 2.0F, new Dilation(0.0F)).uv(42, 0).cuboid(-7.0F, 2.0F, -4.0F, 1.0F, 8.0F, 6.0F, new Dilation(0.0F)).uv(0, 21).cuboid(6.0F, 2.0F, -4.0F, 1.0F, 8.0F, 6.0F, new Dilation(0.0F)).uv(38, 21).cuboid(-3.0F, 4.0F, -8.0F, 1.0F, 1.0F, 1.0F, new Dilation(0.2F)).uv(42, 21).cuboid(2.0F, 6.0F, -8.0F, 1.0F, 1.0F, 1.0F, new Dilation(0.2F)).uv(46, 21).cuboid(-7.0F, 5.0F, -1.0F, 1.0F, 1.0F, 1.0F, new Dilation(0.2F)).uv(50, 21).cuboid(6.0F, 7.0F, 0.0F, 1.0F, 1.0F, 1.0F, new Dilation(0.2F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 64);
	}

	public static TexturedModelData acc_mochilero() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, 1.0F, 2.0F, 8.0F, 10.0F, 5.0F, new Dilation(0.0F)).uv(10, 15).cuboid(-4.0F, 0.0F, 7.0F, 8.0F, 5.0F, 1.0F, new Dilation(0.0F)).uv(46, 0).cuboid(-6.0F, 5.0F, 3.0F, 2.0F, 5.0F, 3.0F, new Dilation(0.0F)).uv(0, 15).cuboid(4.0F, 5.0F, 3.0F, 2.0F, 5.0F, 3.0F, new Dilation(0.0F)).uv(28, 15).cuboid(-5.0F, -2.0F, 3.0F, 11.0F, 3.0F, 3.0F, new Dilation(0.0F)).uv(26, 0).cuboid(-7.0F, 5.0F, 6.0F, 1.0F, 5.0F, 5.0F, new Dilation(0.0F)).uv(56, 15).cuboid(6.0F, 5.0F, 4.0F, 2.0F, 3.0F, 2.0F, new Dilation(0.2F)).uv(38, 0).cuboid(-3.0F, 0.0F, -3.0F, 1.0F, 9.0F, 1.0F, new Dilation(0.1F)).uv(42, 0).cuboid(2.0F, 0.0F, -3.0F, 1.0F, 9.0F, 1.0F, new Dilation(0.1F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("farol", ModelPartBuilder.create().uv(0, 23).cuboid(6.0F, 6.0F, 4.0F, 2.0F, 2.0F, 2.0F, new Dilation(-0.2F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 32);
	}

	public static TexturedModelData acc_lloron() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("head", ModelPartBuilder.create().uv(0, 0).cuboid(-3.0F, -3.0F, -4.0F, 1.0F, 3.0F, 0.0F, new Dilation(0.06F)).uv(2, 0).cuboid(2.0F, -3.0F, -4.0F, 1.0F, 3.0F, 0.0F, new Dilation(0.06F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("ojos", ModelPartBuilder.create().uv(4, 0).cuboid(-3.0F, -4.0F, -4.0F, 2.0F, 1.0F, 0.0F, new Dilation(0.08F)).uv(8, 0).cuboid(1.0F, -4.0F, -4.0F, 2.0F, 1.0F, 0.0F, new Dilation(0.08F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 16);
	}

	public static TexturedModelData acc_congelado() {
		ModelData md = new ModelData();
		ModelPartData r = md.getRoot();
		r.addChild("head", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -9.0F, -4.0F, 8.0F, 1.0F, 8.0F, new Dilation(0.4F)).uv(32, 0).cuboid(-3.0F, -10.0F, -2.0F, 6.0F, 1.0F, 5.0F, new Dilation(0.0F)).uv(20, 21).cuboid(-3.0F, 0.0F, -4.0F, 1.0F, 2.0F, 1.0F, new Dilation(0.0F)).uv(32, 15).cuboid(-1.0F, 0.0F, -4.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(24, 21).cuboid(1.0F, 0.0F, -4.0F, 1.0F, 2.0F, 1.0F, new Dilation(0.0F)).uv(36, 15).cuboid(3.0F, 0.0F, -4.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("rightArm", ModelPartBuilder.create().uv(0, 9).cuboid(-3.0F, -3.0F, -2.0F, 4.0F, 2.0F, 4.0F, new Dilation(0.35F)).uv(40, 15).cuboid(-2.0F, -4.0F, -1.0F, 3.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(28, 21).cuboid(-2.0F, 3.0F, 2.0F, 1.0F, 1.0F, 2.0F, new Dilation(0.0F)).uv(52, 15).cuboid(-1.0F, 6.0F, 2.0F, 1.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(34, 21).cuboid(-2.0F, 9.0F, 2.0F, 1.0F, 1.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("leftArm", ModelPartBuilder.create().uv(16, 9).cuboid(-1.0F, -3.0F, -2.0F, 4.0F, 2.0F, 4.0F, new Dilation(0.35F)).uv(0, 21).cuboid(0.0F, -4.0F, -1.0F, 3.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(40, 21).cuboid(0.0F, 3.0F, 2.0F, 1.0F, 1.0F, 2.0F, new Dilation(0.0F)).uv(12, 21).cuboid(1.0F, 6.0F, 2.0F, 1.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(46, 21).cuboid(0.0F, 9.0F, 2.0F, 1.0F, 1.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("body", ModelPartBuilder.create().uv(32, 9).cuboid(-4.0F, -1.0F, -2.0F, 8.0F, 2.0F, 4.0F, new Dilation(0.4F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("rightLeg", ModelPartBuilder.create().uv(0, 15).cuboid(-2.0F, 10.0F, -2.0F, 4.0F, 2.0F, 4.0F, new Dilation(0.35F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		r.addChild("leftLeg", ModelPartBuilder.create().uv(16, 15).cuboid(-2.0F, 10.0F, -2.0F, 4.0F, 2.0F, 4.0F, new Dilation(0.35F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return TexturedModelData.of(md, 64, 32);
	}

}
