package fabisafio.cliente;

import java.util.function.Supplier;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.random.Random;

/** Música que sigue a la cámara y cambia de volumen cada tick (null = se acaba). Como SonidoReviil del prototipo. */
final class SonidoMovil extends MovingSoundInstance {
	private final Supplier<Float> volumen;

	SonidoMovil(SoundEvent evento, boolean repetir, Supplier<Float> volumen) {
		super(evento, SoundCategory.MASTER, Random.create());
		this.volumen = volumen;
		this.repeat = repetir;
		this.relative = true;
		this.attenuationType = SoundInstance.AttenuationType.NONE;
		// al construirlo, la variable que lo guarda todavía es null: no se puede dar por terminado aquí
		Float v = volumen.get();
		this.volume = v == null ? 1.0F : Math.max(1.0E-4F, v);
	}

	@Override
	public void tick() {
		aplicar();
	}

	private void aplicar() {
		Float v = volumen.get();
		if (v == null) {
			setDone();
		} else {
			this.volume = Math.max(1.0E-4F, v);
		}
	}

	@Override
	public boolean shouldAlwaysPlay() {
		return true;
	}
}
