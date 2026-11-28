package fabisafio.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import fabisafio.cambios.Ojos;
import fabisafio.cliente.baile.FiltroPantalla;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.client.render.FogShape;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

/** "Mis Ojos!": Miopía (niebla a 12 bloques) y Daltonismo (filtro), y sin corazones. Igual que el prototipo. */
public final class MisOjos {
	private static final float VISTA_MIOPE = 12.0F;
	private static final Fundido NIEBLA = new Fundido(1.0F, 3.0F);
	private static final FiltroPantalla FILTRO = new FiltroPantalla(Identifier.of("fabisafio", "shaders/post/daltonismo.json"));
	private static float nieblaK;

	private MisOjos() {
	}

	private static boolean tiene(RegistryEntry<StatusEffect> e) {
		ClientPlayerEntity j = MinecraftClient.getInstance().player;
		return j != null && j.hasStatusEffect(e);
	}

	public static boolean ocultarCorazones() {
		return tiene(Ojos.MIOPIA) || tiene(Ojos.DALTONISMO);
	}

	/** Antes del HUD, una vez por cuadro. */
	public static void antesDelHud(float parcial) {
		MinecraftClient mc = MinecraftClient.getInstance();
		nieblaK = NIEBLA.avanzar(mc.world != null && tiene(Ojos.MIOPIA));
		if (mc.world != null && tiene(Ojos.DALTONISMO)) {
			if (FILTRO.preparar()) {
				FILTRO.fijar("Tiempo", (float) (System.nanoTime() / 1.0E9 % 3600.0));
				FILTRO.fijar("Fuerza", 1.0F);
				FILTRO.pasar(parcial);
			}
		} else {
			FILTRO.cerrar();
		}
	}

	/** Al final de applyFog: acerca la niebla mientras dure la Miopía. */
	public static void niebla(Camera camara) {
		if (nieblaK <= 0.0F || camara.getSubmersionType() != CameraSubmersionType.NONE) {
			return;
		}
		float lejos = RenderSystem.getShaderFogEnd(), cerca = RenderSystem.getShaderFogStart();
		RenderSystem.setShaderFogEnd(lejos + (Math.min(lejos, VISTA_MIOPE) - lejos) * nieblaK);
		RenderSystem.setShaderFogStart(cerca * (1.0F - nieblaK));
		RenderSystem.setShaderFogShape(FogShape.SPHERE);
	}

	public static void salir() {
		NIEBLA.cero();
		nieblaK = 0.0F;
		FILTRO.reiniciar();
	}
}
