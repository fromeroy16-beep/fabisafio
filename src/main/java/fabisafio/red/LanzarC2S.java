package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Pedido del panel para lanzar un color.
 * color: -1 = detener la ruleta, -2 = terminar el Momento Peñis, -3 = encender/apagar un cambio (titulo = id, mini = encender;
 * "*" = apagar todos), -4 = lo mismo con un mob nuevo, -5 = quitar solo la música del Momento Peñis. mini: tamaño mini. para: "" = todos.
 * sancion: 0 = expulsar, 1 = ban (solo morado). objetivo: jugador sancionado. tiempo: duración del ban (30m, 1h, 1d...).
 * datos: JSON con lo propio de cada color (misiones, momentos, mobs, cambios).
 */
public record LanzarC2S(int color, String titulo, String mensaje, String para, boolean mini, int sancion, String objetivo, String tiempo,
	String datos) implements CustomPayload {
	public static final CustomPayload.Id<LanzarC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "lanzar"));
	public static final PacketCodec<PacketByteBuf, LanzarC2S> CODEC = PacketCodec.of(LanzarC2S::escribir, LanzarC2S::leer);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	private static void escribir(LanzarC2S m, PacketByteBuf b) {
		b.writeVarInt(m.color);
		b.writeString(m.titulo);
		b.writeString(m.mensaje);
		b.writeString(m.para);
		b.writeBoolean(m.mini);
		b.writeVarInt(m.sancion);
		b.writeString(m.objetivo);
		b.writeString(m.tiempo);
		b.writeString(m.datos);
	}

	private static LanzarC2S leer(PacketByteBuf b) {
		return new LanzarC2S(b.readVarInt(), b.readString(), b.readString(), b.readString(), b.readBoolean(), b.readVarInt(), b.readString(), b.readString(), b.readString());
	}
}
