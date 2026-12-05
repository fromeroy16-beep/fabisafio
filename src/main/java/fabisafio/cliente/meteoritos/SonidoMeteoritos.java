package fabisafio.cliente.meteoritos;

import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Sonido de los meteoritos: el ambiente sigue a la cámara; el silbido del vuelo viaja con el meteorito y se hace más grave de lejos. */
final class SonidoMeteoritos extends MovingSoundInstance {
	private final Supplier<Float> volumen;
	private final Supplier<Vec3d> donde;

	/** volumen: negativo = se acaba. donde: null = suena en la cabeza del jugador. */
	SonidoMeteoritos(SoundEvent evento, boolean repetir, Supplier<Float> volumen, Supplier<Vec3d> donde) {
		super(evento, SoundCategory.MASTER, Random.create());
		this.volumen = volumen;
		this.donde = donde;
		this.repeat = repetir;
		this.repeatDelay = 0;
		if (donde == null) {
			this.relative = true;
			this.attenuationType = SoundInstance.AttenuationType.NONE;
		} else {
			this.relative = false;
			this.attenuationType = SoundInstance.AttenuationType.LINEAR;
		}
		aplicar();
	}

	@Override
	public void tick() {
		aplicar();
	}

	private void aplicar() {
		Float v = this.volumen.get();
		if (v == null || v < 0.0F) {
			this.setDone();
			return;
		}
		this.volume = Math.max(1.0E-4F, v);
		this.pitch = 1.0F;
		if (this.donde != null) {
			Vec3d p = this.donde.get();
			if (p == null) {
				this.setDone();
				return;
			}
			this.x = p.x;
			this.y = p.y;
			this.z = p.z;
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player != null) {
				double d = mc.player.getEyePos().distanceTo(p);
				this.pitch = MathHelper.clamp(0.72F + 0.5F * (float) Math.exp(-d / 140.0), 0.7F, 1.25F);
			}
		}
	}

	@Override
	public boolean shouldAlwaysPlay() {
		return true;
	}
}
