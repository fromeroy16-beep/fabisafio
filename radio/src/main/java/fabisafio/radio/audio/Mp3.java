package fabisafio.radio.audio;

import java.io.IOException;
import java.io.InputStream;
import java.util.function.BooleanSupplier;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.DecoderException;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

/** Decodifica un MP3 (archivo o radio en vivo) con JLayer y lo entrega como audio mono. */
public final class Mp3 {
	private Mp3() {
	}

	/** Lee hasta que se acabe el flujo o se cancele. Un cuadro malo se salta; muchos seguidos cortan. */
	public static void decodificar(InputStream in, Salida salida, BooleanSupplier cancelado) throws IOException, InterruptedException {
		Bitstream bs = new Bitstream(in);
		Decoder dec = new Decoder();
		Troceador t = new Troceador(salida);
		int malos = 0;
		try {
			while (!cancelado.getAsBoolean()) {
				Header h = bs.readFrame();
				if (h == null) {
					break;
				}
				try {
					SampleBuffer sb = (SampleBuffer) dec.decodeFrame(h, bs);
					t.agregar(sb.getBuffer(), sb.getBufferLength(), sb.getChannelCount(), sb.getSampleFrequency());
					malos = 0;
				} catch (DecoderException e) {
					if (++malos > 200) {
						throw new IOException("MP3 dañado", e);
					}
				} finally {
					bs.closeFrame();
				}
			}
			if (!cancelado.getAsBoolean()) {
				t.vaciar();
			}
		} catch (BitstreamException e) {
			throw new IOException("MP3 cortado", e);
		} finally {
			try {
				bs.close();
			} catch (BitstreamException ignorada) {
				// ya está cerrado
			}
		}
	}
}
