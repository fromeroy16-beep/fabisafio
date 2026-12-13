package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Vida y daño de un mob. campo: 0 vida, 1 daño, 2 velocidad, 3 probabilidad %, 4 probabilidad por defecto, -1 volver a vanilla ese mob, -2 volver todos a vanilla, -3 todas las probabilidades por defecto. */
public record VidaC2S(String id, int campo, double valor) implements CustomPayload {
	public static final CustomPayload.Id<VidaC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "vida"));
	public static final PacketCodec<PacketByteBuf, VidaC2S> CODEC = PacketCodec.of((m, b) -> {
		b.writeString(m.id);
		b.writeVarInt(m.campo);
		b.writeDouble(m.valor);
	}, b -> new VidaC2S(b.readString(), b.readVarInt(), b.readDouble()));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
