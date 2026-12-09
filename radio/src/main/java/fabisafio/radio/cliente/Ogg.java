package fabisafio.radio.cliente;

import fabisafio.radio.audio.Salida;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.BooleanSupplier;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sound.OggAudioStream;

/** Decodifica un OGG con el decodificador del propio Minecraft (no agrega peso al mod). */
final class Ogg {
	private Ogg() {
	}

	private static final int PEDIDO = 32768;

	static void decodificar(InputStream in, Salida salida, BooleanSupplier cancelado) throws IOException, InterruptedException {
		try (OggAudioStream ogg = new OggAudioStream(in)) {
			AudioFormat f = ogg.getFormat();
			int canales = f.getChannels();
			int rate = Math.round(f.getSampleRate());
			if (canales < 1 || canales > 2 || f.getSampleSizeInBits() != 16) {
				throw new IOException("OGG no soportado");
			}
			Acumulador acc = new Acumulador(salida, rate);
			while (!cancelado.getAsBoolean()) {
				ByteBuffer b = ogg.read(PEDIDO);
				if (b == null || b.remaining() < 2 * canales) {
					break;
				}
				b.order(ByteOrder.LITTLE_ENDIAN);
				short[] crudo = new short[b.remaining() / 2];
				b.asShortBuffer().get(crudo);
				acc.agregar(crudo, crudo.length, canales);
			}
			if (!cancelado.getAsBoolean()) {
				acc.vaciar();
			}
		}
	}

	/** Mismo trabajo que el del MP3, con la tasa fija del OGG. */
	private static final class Acumulador {
		private static final int TROZO = 16384;
		private final Salida salida;
		private final int rate;
		private short[] buf = new short[TROZO];
		private int n;

		Acumulador(Salida salida, int rate) {
			this.salida = salida;
			this.rate = rate;
		}

		void agregar(short[] datos, int largo, int canales) throws InterruptedException {
			for (int i = 0; i + canales <= largo; i += canales) {
				int suma = 0;
				for (int c = 0; c < canales; c++) {
					suma += datos[i + c];
				}
				buf[n++] = (short) (suma / canales);
				if (n == TROZO) {
					vaciar();
				}
			}
		}

		void vaciar() throws InterruptedException {
			if (n > 0) {
				short[] listo = buf;
				int largo = n;
				buf = new short[TROZO];
				n = 0;
				salida.trozo(listo, largo, rate);
			}
		}
	}
}
