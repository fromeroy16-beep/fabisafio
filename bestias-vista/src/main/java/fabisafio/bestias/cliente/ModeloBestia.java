package fabisafio.bestias.cliente;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

/** Los modelos propios (hongo, pulpo, nautilus, abejorro, erizo) con su movimiento. */
public class ModeloBestia<T extends LivingEntity> extends SinglePartEntityModel<T> {
	private final ModelPart raiz;
	private final String tipo;

	public ModeloBestia(ModelPart raiz, String tipo) {
		this.raiz = raiz;
		this.tipo = tipo;
	}

	@Override
	public ModelPart getPart() {
		return raiz;
	}

	private ModelPart p(String n) {
		return raiz.getChild(n);
	}

	private static int estado(LivingEntity e) {
		return e instanceof Vistas.ConEstado c ? c.estado() : 0;
	}

	@Override
	public void setAngles(T e, float limb, float dist, float edad, float yawCabeza, float pitchCabeza) {
		raiz.traverse().forEach(ModelPart::resetTransform);
		float paso = MathHelper.cos(limb * 0.6662F) * 1.4F * dist;
		switch (tipo) {
			case "hongo" -> {
				p("pieI").pitch = paso;
				p("pieD").pitch = -paso;
				ModelPart c = p("cuerpo");
				float s = estado(e) == 1 ? 1.0F + 0.12F * MathHelper.sin(edad * 1.3F) : 1.0F;
				c.xScale = s;
				c.zScale = s;
				c.yScale = 2.0F - s;
				c.roll = MathHelper.sin(limb * 0.6662F) * 0.12F * dist;
			}
			case "pulpo" -> {
				p("manto").pitch += MathHelper.sin(edad * 0.1F) * 0.08F;
				float abre = estado(e) == 1 ? 0.6F : 0.0F;
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4.0;
					float w = 0.25F + abre + 0.22F * MathHelper.sin(edad * 0.2F + i * 0.8F);
					ModelPart t = p("t" + i);
					t.pitch = (float) Math.cos(a) * w;
					t.roll = -(float) Math.sin(a) * w;
				}
			}
			case "nautilus" -> {
				float bob = MathHelper.sin(edad * 0.12F) * 0.6F;
				p("concha").pivotY += bob;
				p("cabeza").pivotY += bob;
				p("cabeza").yaw = yawCabeza * MathHelper.RADIANS_PER_DEGREE * 0.4F;
				for (int i = 0; i < 6; i++) {
					ModelPart c = p("c" + i);
					c.pivotY += bob;
					c.yaw = MathHelper.sin(edad * 0.25F + i * 1.1F) * 0.25F;
					c.pitch = MathHelper.cos(edad * 0.2F + i) * 0.15F;
				}
			}
			case "abejorro" -> {
				float bob = MathHelper.sin(edad * 0.15F) * 0.8F;
				for (String n : new String[] {"cuerpo", "cabeza", "alaI", "alaD", "patas"}) {
					p(n).pivotY += bob;
				}
				float ala = MathHelper.sin(edad * 2.2F) * 0.6F;
				p("alaI").roll = ala;
				p("alaD").roll = -ala;
				p("cabeza").yaw = yawCabeza * MathHelper.RADIANS_PER_DEGREE;
				p("cabeza").pitch = pitchCabeza * MathHelper.RADIANS_PER_DEGREE;
				p("patas").pitch = 0.3F;
			}
			case "erizo" -> {
				boolean bola = estado(e) == 1;
				ModelPart c = p("cuerpo");
				c.roll = MathHelper.sin(limb * 1.2F) * 0.06F * dist;
				p("hocico").visible = !bola;
				p("hocico").yaw = yawCabeza * MathHelper.RADIANS_PER_DEGREE * 0.5F;
				float s = bola ? 1.15F : 1.0F;
				c.xScale = s;
				c.yScale = bola ? 1.3F : 1.0F;
				c.zScale = bola ? 0.85F : 1.0F;
				for (int i = 0; i < 35; i++) {
					ModelPart q = p("p" + i);
					if (bola) {
						q.pitch *= 1.6F;
						q.roll *= 1.5F;
						q.pivotY -= 1.5F;
					}
				}
			}
			default -> {
			}
		}
	}
}
