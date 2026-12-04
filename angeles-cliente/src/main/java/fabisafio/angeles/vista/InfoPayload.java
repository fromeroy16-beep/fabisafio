package fabisafio.angeles.vista;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Lo que el jugador necesita ver de un ángel (nombre y textos). Los datos de juego (probabilidades, tiempos) no viajan nunca. */
public record InfoPayload(int idx, String nombre, int rareza, String rarezaNombre, int rarezaColor, boolean guardian, String familia,
		String habilidad, String detalle, String titulo, String efecto, String resumen, String uso) implements CustomPayload {
	public static final CustomPayload.Id<InfoPayload> ID = new CustomPayload.Id<>(Identifier.of("fabisafio_angeles", "info"));
	public static final PacketCodec<RegistryByteBuf, InfoPayload> CODEC = PacketCodec.of(
		(v, b) -> {
			b.writeVarInt(v.idx);
			b.writeString(v.nombre);
			b.writeVarInt(v.rareza);
			b.writeString(v.rarezaNombre);
			b.writeInt(v.rarezaColor);
			b.writeBoolean(v.guardian);
			b.writeString(v.familia);
			b.writeString(v.habilidad);
			b.writeString(v.detalle);
			b.writeString(v.titulo);
			b.writeString(v.efecto);
			b.writeString(v.resumen);
			b.writeString(v.uso);
		},
		b -> new InfoPayload(b.readVarInt(), b.readString(), b.readVarInt(), b.readString(), b.readInt(), b.readBoolean(), b.readString(),
			b.readString(), b.readString(), b.readString(), b.readString(), b.readString(), b.readString()));

	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
