package fabisafio.radio.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Abre la dirección de una radio o canción: sigue redirecciones, entiende listas .pls y .m3u y reconoce el formato. */
public final class Http {
	private Http() {
	}

	public static final class Abierto {
		public final InputStream in;
		/** "mp3", "ogg" o "aac" (este último no se puede reproducir). */
		public final String tipo;
		private final Runnable cierre;

		Abierto(InputStream in, String tipo, Runnable cierre) {
			this.in = in;
			this.tipo = tipo;
			this.cierre = cierre;
		}

		/** Corta la conexión; desbloquea a quien esté leyendo. */
		public void cerrar() {
			try {
				in.close();
			} catch (IOException | RuntimeException ignorada) {
				// da igual
			}
			cierre.run();
		}
	}

	/** Un error que no se arregla reintentando: se avisa al jugador de inmediato. */
	public static final class Definitivo extends IOException {
		public Definitivo(String mensaje) {
			super(mensaje);
		}
	}

	public static Abierto abrir(String direccion) throws IOException {
		return abrir(direccion, 0);
	}

	private static Abierto abrir(String direccion, int nivel) throws IOException {
		String actual = direccion;
		for (int salto = 0; salto < 6; salto++) {
			URL u;
			try {
				u = URI.create(actual).toURL();
			} catch (IllegalArgumentException e) {
				throw new IOException("dirección inválida", e);
			}
			String esquema = u.getProtocol();
			if (!esquema.equals("http") && !esquema.equals("https")) {
				throw new IOException("solo http o https");
			}
			HttpURLConnection c = (HttpURLConnection) u.openConnection();
			c.setInstanceFollowRedirects(false);
			c.setConnectTimeout(8000);
			c.setReadTimeout(15000);
			c.setRequestProperty("User-Agent", "Fabisafio-Radio/1.0");
			c.setRequestProperty("Accept", "audio/*,*/*;q=0.5");
			int codigo;
			try {
				codigo = c.getResponseCode();
			} catch (IOException e) {
				c.disconnect();
				// las radios Shoutcast antiguas responden "ICY 200 OK" y Java no lo acepta: se les habla a mano
				if (esquema.equals("http") && String.valueOf(e.getMessage()).contains("Invalid Http response")) {
					return abrirIcy(u, nivel);
				}
				throw e;
			}
			if (codigo == -1 && esquema.equals("http")) {
				// "ICY 200 OK" (Shoutcast): Java no lo entiende y devuelve -1
				c.disconnect();
				return abrirIcy(u, nivel);
			}
			if (codigo >= 300 && codigo < 400) {
				String destino = c.getHeaderField("Location");
				c.disconnect();
				if (destino == null) {
					throw new IOException("redirección sin destino");
				}
				actual = URI.create(actual).resolve(destino).toString();
				continue;
			}
			if (codigo < 200 || codigo >= 300) {
				c.disconnect();
				throw error("HTTP " + codigo, codigo);
			}
			String ctype = c.getContentType() == null ? "" : c.getContentType().toLowerCase(Locale.ROOT);
			if (ctype.contains("text/html")) {
				c.disconnect();
				throw new Definitivo(esWebDeVideo(u.getHost()) ? "WEB eso es una página de video o música; usa un enlace directo a un MP3 u OGG"
					: "WEB eso es una página, no un audio");
			}
			BufferedInputStream in = new BufferedInputStream(c.getInputStream(), 1 << 16);
			if (nivel == 0 && esLista(ctype, u.getPath())) {
				String lista;
				try {
					lista = new String(in.readNBytes(8192), StandardCharsets.UTF_8);
				} finally {
					c.disconnect();
				}
				String primera = primeraDireccion(lista);
				if (primera == null) {
					throw new IOException("lista sin direcciones");
				}
				return abrir(primera, 1);
			}
			in.mark(16);
			byte[] cab = in.readNBytes(4);
			in.reset();
			return new Abierto(in, tipo(cab, ctype), c::disconnect);
		}
		throw new IOException("demasiadas redirecciones");
	}

	private static IOException error(String texto, int codigo) {
		// 4xx: el enlace está mal o ya no existe (salvo "demasiadas peticiones"); no sirve reintentar
		return codigo >= 400 && codigo < 500 && codigo != 429 && codigo != 408 ? new Definitivo(texto) : new IOException(texto);
	}

	private static boolean esWebDeVideo(String host) {
		String h = host == null ? "" : host.toLowerCase(Locale.ROOT);
		return h.contains("youtube") || h.contains("youtu.be") || h.contains("spotify") || h.contains("soundcloud") || h.contains("drive.google");
	}

	/** Habla HTTP a mano con una radio que responde "ICY 200 OK" (Shoutcast). Solo http. */
	private static Abierto abrirIcy(URL u, int nivel) throws IOException {
		int puerto = u.getPort() < 0 ? 80 : u.getPort();
		Socket sock = new Socket();
		try {
			sock.connect(new InetSocketAddress(u.getHost(), puerto), 8000);
			sock.setSoTimeout(15000);
			String ruta = u.getFile().isEmpty() ? "/" : u.getFile();
			String pedido = "GET " + ruta + " HTTP/1.0\r\nHost: " + u.getHost() + (u.getPort() < 0 ? "" : ":" + u.getPort())
				+ "\r\nUser-Agent: Fabisafio-Radio/1.0\r\nAccept: audio/*,*/*;q=0.5\r\nConnection: close\r\n\r\n";
			sock.getOutputStream().write(pedido.getBytes(StandardCharsets.ISO_8859_1));
			sock.getOutputStream().flush();
			BufferedInputStream in = new BufferedInputStream(sock.getInputStream(), 1 << 16);
			String estado = linea(in);
			String[] partes = estado.split(" ");
			int codigo = partes.length > 1 ? parseEntero(partes[1]) : -1;
			String ctype = "";
			String linea;
			while (!(linea = linea(in)).isEmpty()) {
				int dos = linea.indexOf(':');
				if (dos > 0 && linea.substring(0, dos).trim().equalsIgnoreCase("content-type")) {
					ctype = linea.substring(dos + 1).trim().toLowerCase(Locale.ROOT);
				}
			}
			if (codigo < 200 || codigo >= 300) {
				throw error("HTTP " + codigo, codigo);
			}
			if (ctype.contains("text/html")) {
				throw new Definitivo("WEB eso es una página, no un audio");
			}
			in.mark(16);
			byte[] cab = in.readNBytes(4);
			in.reset();
			return new Abierto(in, tipo(cab, ctype), () -> {
				try {
					sock.close();
				} catch (IOException ignorada) {
					// da igual
				}
			});
		} catch (IOException | RuntimeException e) {
			try {
				sock.close();
			} catch (IOException ignorada) {
				// da igual
			}
			throw e;
		}
	}

	private static int parseEntero(String t) {
		try {
			return Integer.parseInt(t.trim());
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	/** Una línea de texto de la cabecera (hasta el salto de línea). */
	private static String linea(InputStream in) throws IOException {
		StringBuilder sb = new StringBuilder();
		int b;
		while ((b = in.read()) >= 0 && b != '\n') {
			if (b != '\r' && sb.length() < 4096) {
				sb.append((char) b);
			}
		}
		if (b < 0 && sb.length() == 0) {
			throw new IOException("la radio cerró la conexión");
		}
		return sb.toString();
	}

	private static boolean esLista(String ctype, String ruta) {
		String r = ruta.toLowerCase(Locale.ROOT);
		return ctype.contains("mpegurl") || ctype.contains("scpls") || r.endsWith(".m3u") || r.endsWith(".m3u8") || r.endsWith(".pls");
	}

	/** La primera dirección http de una lista .m3u o .pls. */
	static String primeraDireccion(String texto) {
		for (String linea : texto.split("\\R")) {
			String l = linea.trim();
			int igual = l.indexOf('=');
			if (igual > 0 && l.regionMatches(true, 0, "File", 0, 4)) {
				l = l.substring(igual + 1).trim();
			}
			if (l.regionMatches(true, 0, "http://", 0, 7) || l.regionMatches(true, 0, "https://", 0, 8)) {
				return l;
			}
		}
		return null;
	}

	/** Reconoce el formato por los primeros bytes; si no, por el tipo que declara el servidor. */
	static String tipo(byte[] cab, String ctype) {
		if (cab.length >= 4 && cab[0] == 'O' && cab[1] == 'g' && cab[2] == 'g' && cab[3] == 'S') {
			return "ogg";
		}
		if (cab.length >= 3 && cab[0] == 'I' && cab[1] == 'D' && cab[2] == '3') {
			return "mp3";
		}
		if (cab.length >= 2 && (cab[0] & 0xFF) == 0xFF && (cab[1] & 0xE0) == 0xE0) {
			return (cab[1] & 0x06) == 0 ? "aac" : "mp3";
		}
		if (ctype.contains("ogg")) {
			return "ogg";
		}
		if (ctype.contains("mpeg") || ctype.contains("mp3")) {
			return "mp3";
		}
		if (ctype.contains("aac")) {
			return "aac";
		}
		return "?";
	}
}
