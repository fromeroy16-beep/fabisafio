package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Avisa a los clientes de que el tridente con esta id es una jabalina de gladiador (el cliente no sabe qué objeto es), para dibujarla como tal. */
public record JabalinaS2C(int entidad) implements CustomPayload {
	public static final CustomPayload.Id<JabalinaS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "jabalina_lanzada"));
	public static final PacketCodec<PacketByteBuf, JabalinaS2C> CODEC = PacketCodec.of((m, b) -> b.writeVarInt(m.entidad), b -> new JabalinaS2C(b.readVarInt()));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
