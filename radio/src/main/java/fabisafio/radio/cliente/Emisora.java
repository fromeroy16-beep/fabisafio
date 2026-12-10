package fabisafio.radio.cliente;

import fabisafio.radio.audio.Http;
import fabisafio.radio.audio.Mp3;
import fabisafio.radio.audio.Salida;
import java.io.IOException;
import java.nio.ShortBuffer;
import java.util.ArrayDeque;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Una radio sonando: un hilo baja y decodifica el audio, y el hilo del juego se lo pasa a OpenAL
 * (una fuente en 3D con su volumen calculado a mano por la distancia).
 */
final class Emisora {
	private static final Logger LOG = LoggerFactory.getLogger("fabisafio_radio");
	private static final int BUFERES = 8;

	private record Trozo(short[] pcm, int n, int rate) {
	}

	/** Quién la emite: la posición de una radio en el suelo, o el UUID de un jugador que la lleva. */
	final Object clave;
	/** Dónde está ahora (para pausarla sin perder el sitio). */
	Vec3d ubicacion = Vec3d.ZERO;
	final String url;
	/** Ticks seguidos sin que el bloque avise que existe. */
	int ausente;
	/** Ya empezó a salir sonido. */
	boolean sono;

	private final ArrayBlockingQueue<Trozo> cola = new ArrayBlockingQueue<>(6);
	private volatile boolean cancelado;
	private volatile boolean fallo;
	private volatile String motivo = "Radio: no se pudo reproducir";
	private volatile Http.Abierto conexion;
	private final Thread hilo;

	private int fuente;
	private int[] bufers;
	private final ArrayDeque<Integer> libres = new ArrayDeque<>();
	private int rate;
	private int esperando;
	private final ShortBuffer tmp = BufferUtils.createShortBuffer(16384);

	Emisora(Object clave, String url) {
		this.clave = clave;
		this.url = url;
		this.hilo = new Thread(this::correr, "Radio " + clave);
		this.hilo.setDaemon(true);
		this.hilo.start();
		LOG.info("Radio {}: conectando", url);
	}

	boolean fallo() {
		return fallo;
	}

	/** Lo que se le muestra al jugador cuando la radio no pudo sonar. */
	String motivo() {
		return motivo;
	}

	// ---------- hilo de descarga ----------

	private void correr() {
		int fallidos = 0;
		Salida salida = (m, n, r) -> {
			Trozo t = new Trozo(m, n, r);
			while (!cola.offer(t, 200, TimeUnit.MILLISECONDS)) {
				if (cancelado) {
					throw new InterruptedException();
				}
			}
		};
		while (!cancelado) {
			boolean dio = false;
			try {
				dio = unaVez(salida);
			} catch (InterruptedException e) {
				return;
			} catch (IOException | RuntimeException e) {
				if (cancelado) {
					return;
				}
				LOG.warn("Radio {}: {}", url, e.toString());
				String m = String.valueOf(e.getMessage());
				if (m.startsWith("AAC") || m.startsWith("no reconozco")) {
					motivo = "Radio: formato no soportado, usa MP3 u OGG";
				} else if (m.startsWith("HTTP ")) {
					motivo = "Radio: el servidor respondió " + m;
				} else if (m.startsWith("WEB ")) {
					motivo = "Radio: " + m.substring(4);
				} else if (e instanceof java.net.UnknownHostException) {
					motivo = "Radio: no encuentro ese sitio";
				} else if (e instanceof javax.net.ssl.SSLException) {
					motivo = "Radio: no pude abrir la conexión segura";
				} else if (e instanceof java.net.SocketTimeoutException || e instanceof java.net.ConnectException) {
					motivo = "Radio: ese sitio no responde";
				}
				if (e instanceof Http.Definitivo || m.startsWith("AAC") || m.startsWith("no reconozco")) {
					fallo = true;
					return;
				}
			}
			if (cancelado) {
				return;
			}
			fallidos = dio ? 0 : fallidos + 1;
			if (fallidos >= 3) {
				fallo = true;
				return;
			}
			try {
				Thread.sleep(dio ? 200 : 3000);
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	/** Reproduce la dirección de principio a fin. Devuelve si alcanzó a entregar audio. */
	private boolean unaVez(Salida real) throws IOException, InterruptedException {
		boolean[] dio = {false};
		Salida contando = (m, n, r) -> {
			dio[0] = true;
			real.trozo(m, n, r);
		};
		Http.Abierto a = Http.abrir(url);
		conexion = a;
		try {
			if (cancelado) {
				return false;
			}
			switch (a.tipo) {
				case "mp3" -> Mp3.decodificar(a.in, contando, () -> cancelado);
				case "ogg" -> Ogg.decodificar(a.in, contando, () -> cancelado);
				case "aac" -> throw new IOException("AAC no está soportado, usa MP3 u OGG");
				default -> throw new IOException("no reconozco el formato de audio");
			}
		} finally {
			conexion = null;
			a.cerrar();
		}
		return dio[0];
	}

	// ---------- hilo del juego (OpenAL) ----------

	/** Se llama cada tick. gain ya incluye la distancia y el volumen del menú; x, y, z es el lugar de la radio. */
	void tick(float gain, double x, double y, double z, boolean pausa) {
		if (fallo && fuente == 0) {
			return;
		}
		try {
			if (fuente != 0 && !AL10.alIsSource(fuente)) {
				// el motor de sonido se reinició (por ejemplo al recargar recursos)
				fuente = 0;
				bufers = null;
				libres.clear();
			}
			if (fuente == 0) {
				Trozo primero = cola.peek();
				if (primero == null) {
					return;
				}
				if (!crearFuente(primero.rate)) {
					fallo = true;
					cancelar();
					return;
				}
			}
			AL10.alSourcef(fuente, AL10.AL_GAIN, gain);
			AL10.alSource3f(fuente, AL10.AL_POSITION, (float) x, (float) y, (float) z);
			int estado = AL10.alGetSourcei(fuente, AL10.AL_SOURCE_STATE);
			if (pausa) {
				if (estado == AL10.AL_PLAYING) {
					AL10.alSourcePause(fuente);
				}
				return;
			}
			int hechos = AL10.alGetSourcei(fuente, AL10.AL_BUFFERS_PROCESSED);
			while (hechos-- > 0) {
				libres.add(AL10.alSourceUnqueueBuffers(fuente));
			}
			while (!libres.isEmpty()) {
				Trozo t = cola.peek();
				if (t == null || t.rate != rate) {
					break;
				}
				cola.poll();
				int b = libres.poll();
				tmp.clear();
				tmp.put(t.pcm, 0, t.n);
				tmp.flip();
				AL10.alBufferData(b, AL10.AL_FORMAT_MONO16, tmp, rate);
				AL10.alSourceQueueBuffers(fuente, b);
			}
			int enCola = AL10.alGetSourcei(fuente, AL10.AL_BUFFERS_QUEUED);
			if (enCola == 0) {
				Trozo t = cola.peek();
				if (t != null && t.rate != rate) {
					// la canción cambió de tasa: se arma la fuente de nuevo
					destruirFuente();
					return;
				}
			}
			estado = AL10.alGetSourcei(fuente, AL10.AL_SOURCE_STATE);
			if (estado != AL10.AL_PLAYING) {
				esperando++;
				if (enCola >= 3 || (enCola > 0 && esperando > 40)) {
					AL10.alSourcePlay(fuente);
					esperando = 0;
					if (!sono) {
						sono = true;
						LOG.info("Radio {}: empezó a sonar", url);
					}
				}
			} else {
				esperando = 0;
			}
		} catch (RuntimeException | LinkageError e) {
			LOG.warn("Radio {}: falló el audio ({})", url, e.toString());
			fallo = true;
			cancelar();
			destruirFuente();
		}
	}

	private boolean crearFuente(int tasa) {
		AL10.alGetError();
		fuente = AL10.alGenSources();
		if (fuente == 0 || AL10.alGetError() != AL10.AL_NO_ERROR) {
			fuente = 0;
			return false;
		}
		bufers = new int[BUFERES];
		for (int i = 0; i < BUFERES; i++) {
			bufers[i] = AL10.alGenBuffers();
		}
		if (AL10.alGetError() != AL10.AL_NO_ERROR) {
			destruirFuente();
			return false;
		}
		libres.clear();
		for (int b : bufers) {
			libres.add(b);
		}
		rate = tasa;
		esperando = 0;
		AL10.alSourcei(fuente, AL10.AL_SOURCE_RELATIVE, AL10.AL_FALSE);
		AL10.alSourcei(fuente, AL10.AL_LOOPING, AL10.AL_FALSE);
		// la distancia la calculo yo (curva suave hasta el rango); OpenAL solo se encarga del lado de donde viene
		AL10.alSourcef(fuente, AL10.AL_ROLLOFF_FACTOR, 0f);
		// el volumen de la radio puede pasar de 100%: que el motor deje subir la ganancia
		AL10.alSourcef(fuente, AL10.AL_MAX_GAIN, 2f);
		return true;
	}

	private void destruirFuente() {
		try {
			if (fuente != 0) {
				AL10.alSourceStop(fuente);
				AL10.alSourcei(fuente, AL10.AL_BUFFER, 0);
				AL10.alDeleteSources(fuente);
			}
			if (bufers != null) {
				for (int b : bufers) {
					AL10.alDeleteBuffers(b);
				}
			}
		} catch (RuntimeException | LinkageError ignorada) {
			// sin motor de sonido no hay nada que liberar
		}
		fuente = 0;
		bufers = null;
		libres.clear();
	}

	private void cancelar() {
		cancelado = true;
		Http.Abierto a = conexion;
		if (a != null) {
			a.cerrar();
		}
		hilo.interrupt();
	}

	/** Corta la descarga y libera el sonido. */
	void cerrar() {
		cancelar();
		destruirFuente();
		cola.clear();
	}
}
