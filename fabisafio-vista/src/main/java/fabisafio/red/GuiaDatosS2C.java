package fabisafio.red;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Lo que la guía puede enseñar ahora: solo los crafteos y mobs que la ruleta ya desbloqueó. Líneas con campos separados por ␟:
 * "R␟familia␟nombre de la familia␟resultado␟cantidad␟g0..g8" (una receta), "M␟mob␟nombre␟descripción␟fila" (un mob).
 */
public record GuiaDatosS2C(List<String> lineas) implements CustomPayload {
	public static final CustomPayload.Id<GuiaDatosS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "guia_datos"));
	public static final PacketCodec<PacketByteBuf, GuiaDatosS2C> CODEC = PacketCodec.of(GuiaDatosS2C::escribir, GuiaDatosS2C::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(GuiaDatosS2C m, PacketByteBuf b) {
		b.writeVarInt(m.lineas.size());
		for (String s : m.lineas) {
			b.writeString(s, 2048);
		}
	}

	private static GuiaDatosS2C leer(PacketByteBuf b) {
		int n = Math.min(b.readVarInt(), 2048);
		List<String> l = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			l.add(b.readString(2048));
		}
		return new GuiaDatosS2C(l);
	}
}
