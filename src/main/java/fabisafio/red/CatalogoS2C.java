package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Lo que el panel de operador necesita saber de la ruleta: los cambios con su texto, los momentos con sus reglas y los mobs con su
 * descripción. Vive solo en el servidor y se manda únicamente a quien administra y tiene el panel; el panel no lo trae escrito.
 * pestanas: nombres de las pestañas. cambios: "id␟pestaña␟nombre". textos: "M␟id␟nombre␟fem␟descripción" y "C␟id␟texto".
 * momentos: "id␟nombre␟texto␟reloj␟listo␟maldición␟sinCielo␟choca,choca".
 */
public record CatalogoS2C(List<String> pestanas, List<String> cambios, List<String> textos, List<String> momentos) implements CustomPayload {
	public static final CustomPayload.Id<CatalogoS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "panel_catalogo"));
	public static final PacketCodec<PacketByteBuf, CatalogoS2C> CODEC = PacketCodec.of(CatalogoS2C::escribir, CatalogoS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void lista(PacketByteBuf b, List<String> l) {
		b.writeVarInt(l.size());
		for (String s : l) {
			b.writeString(s);
		}
	}

	private static List<String> lista(PacketByteBuf b) {
		int n = b.readVarInt();
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString());
		}
		return l;
	}

	private static void escribir(CatalogoS2C m, PacketByteBuf b) {
		lista(b, m.pestanas);
		lista(b, m.cambios);
		lista(b, m.textos);
		lista(b, m.momentos);
	}

	private static CatalogoS2C leer(PacketByteBuf b) {
		return new CatalogoS2C(lista(b), lista(b), lista(b), lista(b));
	}
}
