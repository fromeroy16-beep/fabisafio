package fabisafio.bestias.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Reflejo (controles al revés y vidrio trizado) y error fatal (pantalla azul, todo en silencio salvo el pantallazo). */
public final class Efectos {
	private static final Identifier GRIETAS = BestiasVista.id("textures/gui/grietas.png");
	private static final SoundEvent PANTALLAZO = SoundEvent.of(BestiasVista.id("pantallazo"));
	private static boolean azulAntes;

	private Efectos() {
	}

	private static StatusEffectInstance efecto(net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> e) {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc.player == null || e == null ? null : mc.player.getStatusEffect(e);
	}

	public static boolean reflejo() {
		return efecto(BestiasVista.REFLEJO) != null;
	}

	public static boolean silencio() {
		return efecto(BestiasVista.ERROR_FATAL) != null;
	}

	public static int azulRestante() {
		StatusEffectInstance i = efecto(BestiasVista.ERROR_FATAL);
		return i == null ? 0 : i.getDuration();
	}

	static void tick(MinecraftClient mc) {
		boolean azul = silencio();
		if (azul && !azulAntes) {
			mc.getSoundManager().stopAll();
			mc.getSoundManager().play(PositionedSoundInstance.master(PANTALLAZO, 1.0F));
		}
		if (azul && !(mc.currentScreen instanceof PantallaAzul)) {
			mc.setScreen(new PantallaAzul());
		} else if (!azul && mc.currentScreen instanceof PantallaAzul) {
			mc.setScreen(null);
		}
		azulAntes = azul;
	}

	static void hud(DrawContext g, RenderTickCounter tc) {
		StatusEffectInstance i = efecto(BestiasVista.REFLEJO);
		if (i == null) {
			return;
		}
		float a = Math.min(1.0F, i.getDuration() / 20.0F);
		RenderSystem.enableBlend();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, a);
		g.drawTexture(GRIETAS, 0, 0, g.getScaledWindowWidth(), g.getScaledWindowHeight(), 0.0F, 0.0F, 640, 360, 640, 360);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
	}
}
