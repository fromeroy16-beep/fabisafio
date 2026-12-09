package fabisafio.radio.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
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
		private final HttpURLConnection con;

		Abierto(InputStream in, String tipo, HttpURLConnection con) {
			this.in = in;
			this.tipo = tipo;
			this.con = con;
		}

		/** Corta la conexión; desbloquea a quien esté leyendo. */
		public void cerrar() {
			try {
				in.close();
			} catch (IOException | RuntimeException ignorada) {
				// da igual
			}
			con.disconnect();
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
				throw e;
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
				throw new IOException("HTTP " + codigo);
			}
			String ctype = c.getContentType() == null ? "" : c.getContentType().toLowerCase(Locale.ROOT);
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
			return new Abierto(in, tipo(cab, ctype), c);
		}
		throw new IOException("demasiadas redirecciones");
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
