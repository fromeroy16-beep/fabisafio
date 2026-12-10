package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Un golpe de cámara (la vista tiembla y se calma sola), con la fuerza en grados. */
public record SacudidaS2C(float grados) implements CustomPayload {
	public static final CustomPayload.Id<SacudidaS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "sacudida"));
	public static final PacketCodec<PacketByteBuf, SacudidaS2C> CODEC = PacketCodec.of((m, b) -> b.writeFloat(m.grados), b -> new SacudidaS2C(b.readFloat()));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
