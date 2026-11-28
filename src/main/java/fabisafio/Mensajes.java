package fabisafio;

import java.util.Locale;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Arma el texto de los anuncios (chat y aviso). Se usa en el servidor y en el cliente. */
public final class Mensajes {
	public static final String ICONO = "";

	private Mensajes() {
	}

	public static String encabezado(Color c, String propio) {
		return propio != null && !propio.isBlank() ? propio : c.encabezado;
	}

	public static Style estiloTitulo(Color c) {
		return Style.EMPTY.withFont(Identifier.of("fabisafio", c.fuente())).withColor(c.titulo);
	}

	/** Mensaje del chat: icono + título con brillo metálico, línea en blanco y el texto. */
	public static Text anuncio(Color c, String titulo, String texto, String quien) {
		Style t = estiloTitulo(c);
		MutableText out = Text.empty()
			.append(Text.literal(ICONO).setStyle(t.withColor(0xFFFFFF)))
			.append(Text.literal(" ").setStyle(t))
			.append(metalico(encabezado(c, titulo), t.withBold(true), c.titulo));
		Style cuerpo = Style.EMPTY.withFormatting(c.texto);
		return out.append(Text.literal("\n\n")).append(poner(texto, cuerpo, cuerpo.withBold(true), c, quien));
	}

	public static Text tituloAviso(Color c, String titulo) {
		Style t = estiloTitulo(c);
		return Text.empty()
			.append(Text.literal(ICONO).setStyle(t.withColor(0xFFFFFF)))
			.append(Text.literal(" ").setStyle(t))
			.append(Text.literal(encabezado(c, titulo)).setStyle(t.withBold(true)));
	}

	public static Text cuerpoAviso(Color c, String texto, String quien) {
		Style cuerpo = Style.EMPTY.withFormatting(c.texto);
		return poner(texto, cuerpo, cuerpo.withBold(true), c, quien);
	}

	/** Línea simple de chat en el color (p. ej. ganador de una misión). */
	public static Text linea(Color c, String texto) {
		return Text.literal(texto).formatted(c.texto);
	}

	public static int claro(int rgb) {
		int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
		return r + (255 - r) * 10 / 100 << 16 | g + (255 - g) * 10 / 100 << 8 | b + (255 - b) * 10 / 100;
	}

	public static int mezcla(int a, int b, float k) {
		k = Math.max(0.0F, Math.min(1.0F, k));
		int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * k);
		int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * k);
		int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
		return r << 16 | g << 8 | bl;
	}

	static MutableText metalico(String texto, Style estilo, int base) {
		int claro = claro(base);
		int oscuro = mezcla(claro, 0, 0.28F);
		MutableText out = Text.empty();
		int n = Math.max(1, texto.codePointCount(0, texto.length()) - 1);
		int i = 0;
		for (int k = 0; k < texto.length(); i++) {
			int cp = texto.codePointAt(k);
			float u = (float) i / n;
			float onda = 0.5F + 0.5F * (float) Math.cos(u * Math.PI * 2.0);
			int col = mezcla(oscuro, claro, onda);
			float brillo = (float) Math.exp(-Math.pow((u - 0.33F) / 0.14F, 2.0));
			col = mezcla(col, 0xFFF4F0, brillo * 0.7F);
			out.append(Text.literal(new String(Character.toChars(cp))).setStyle(estilo.withColor(col)));
			k += Character.charCount(cp);
		}
		return out;
	}

	/** Reemplaza {jugador} y {COLOR}/{color} en el texto. */
	static MutableText poner(String txt, Style normal, Style resalte, Color c, String quien) {
		MutableText out = Text.empty();
		if (txt == null) {
			return out;
		}
		StringBuilder suelto = new StringBuilder();
		int i = 0;
		while (i < txt.length()) {
			String resto = txt.substring(i);
			String puesto = null;
			int largo = 0;
			if (resto.startsWith("{jugador}")) {
				puesto = quien;
				largo = 9;
			} else if (resto.startsWith("{COLOR}")) {
				puesto = c.ruleta.toUpperCase(Locale.ROOT);
				largo = 7;
			}
			if (puesto != null) {
				if (!suelto.isEmpty()) {
					out.append(Text.literal(suelto.toString()).setStyle(normal));
				}
				suelto.setLength(0);
				out.append(Text.literal(puesto).setStyle(resalte));
				i += largo;
			} else if (resto.startsWith("{color}")) {
				suelto.append(c.ruleta);
				i += 7;
			} else {
				suelto.append(txt.charAt(i));
				i++;
			}
		}
		if (!suelto.isEmpty()) {
			out.append(Text.literal(suelto.toString()).setStyle(normal));
		}
		return out;
	}
}
