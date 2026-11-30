package fabisafio.cliente;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.sound.AudioStream;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundLoader;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import org.lwjgl.BufferUtils;

/** Música que sigue a la cámara y cambia de volumen cada tick (null = se acaba). Como SonidoReviil del prototipo. */
final class SonidoMovil extends MovingSoundInstance implements FabricSoundInstance {
	private final Supplier<Float> volumen;
	/** Desde qué segundo de la pista empieza (null = desde el principio). Se pregunta al abrirla, para entrar justo donde iba. */
	private final Supplier<Float> desde;

	SonidoMovil(SoundEvent evento, boolean repetir, Supplier<Float> volumen) {
		this(evento, repetir, volumen, null);
	}

	SonidoMovil(SoundEvent evento, boolean repetir, Supplier<Float> volumen, Supplier<Float> desde) {
		super(evento, SoundCategory.MASTER, Random.create());
		this.volumen = volumen;
		this.desde = desde;
		this.repeat = repetir;
		this.relative = true;
		this.attenuationType = SoundInstance.AttenuationType.NONE;
		// al construirlo, la variable que lo guarda todavía es null: no se puede dar por terminado aquí
		Float v = volumen.get();
		this.volume = v == null ? 1.0F : Math.max(1.0E-4F, v);
	}

	/** Se está yendo: baja desde el volumen que tenía hasta 0 en {@link #sale} segundos y se acaba (sin mirar el proveedor). */
	private long saleDesde = -1L;
	private float sale;
	private float saleVolumen;

	/** Que se apague solo en unos segundos, sin corte. */
	void salir(float segundos) {
		if (saleDesde < 0L) {
			saleDesde = System.nanoTime();
			sale = Math.max(0.05F, segundos);
			saleVolumen = this.volume;
		}
	}

	@Override
	public void tick() {
		if (saleDesde >= 0L) {
			float x = Math.min(1.0F, (System.nanoTime() - saleDesde) / 1.0E9F / sale);
			if (x >= 1.0F) {
				setDone();
			} else {
				this.volume = Math.max(1.0E-4F, saleVolumen * (1.0F - x * x * (3.0F - 2.0F * x)));
			}
			return;
		}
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

	@Override
	public CompletableFuture<AudioStream> getAudioStream(SoundLoader loader, Identifier id, boolean repeatInstantly) {
		CompletableFuture<AudioStream> f = loader.loadStreamed(id, repeatInstantly);
		return desde == null ? f : f.thenApply(s -> Saltado.de(s, desde));
	}

	/** La pista abierta a partir de un segundo dado: lo de antes se decodifica y se tira (en el hilo de carga, no en el del sonido). */
	private static final class Saltado implements AudioStream {
		private final AudioStream s;
		private ByteBuffer sobra;

		private Saltado(AudioStream s, ByteBuffer sobra) {
			this.s = s;
			this.sobra = sobra;
		}

		static AudioStream de(AudioStream s, Supplier<Float> desde) {
			try {
				AudioFormat f = s.getFormat();
				int marco = f.getFrameSize() > 0 ? f.getFrameSize() : f.getChannels() * 2;
				float hecho = 0.0F;
				ByteBuffer resto = null;
				// dos vueltas: lo que tarda en saltar también hay que saltarlo
				for (int vuelta = 0; vuelta < 2; vuelta++) {
					Float objetivo = desde.get();
					if (objetivo == null || objetivo <= hecho + 0.02F) {
						break;
					}
					long saltar = (long) ((objetivo - hecho) * f.getSampleRate()) * marco;
					hecho = objetivo;
					while (saltar > 0L) {
						ByteBuffer b = resto != null ? resto : s.read(65536);
						resto = null;
						if (b == null) {
							return new Saltado(s, null);
						}
						int r = b.remaining();
						if (r <= saltar) {
							saltar -= r;
						} else {
							b.position(b.position() + (int) saltar);
							saltar = 0L;
							ByteBuffer c = BufferUtils.createByteBuffer(b.remaining());
							c.put(b);
							c.flip();
							resto = c;
						}
					}
				}
				return new Saltado(s, resto);
			} catch (IOException | RuntimeException e) {
				fabisafio.Fabisafio.LOG.warn("[momento] no se pudo adelantar la pista", e);
				return s;
			}
		}

		@Override
		public AudioFormat getFormat() {
			return s.getFormat();
		}

		@Override
		public ByteBuffer read(int size) throws IOException {
			if (sobra != null) {
				ByteBuffer b = sobra;
				sobra = null;
				return b;
			}
			return s.read(size);
		}

		@Override
		public void close() throws IOException {
			s.close();
		}
	}
}
