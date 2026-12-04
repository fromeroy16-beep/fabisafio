package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Los tratos nuevos del Aldeano Fabisafío, desde el panel. */
public record AldeanoGuardarC2S(String json) implements CustomPayload {
	public static final int MAXIMO = 30000;
	public static final CustomPayload.Id<AldeanoGuardarC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "aldeano_guardar"));
	public static final PacketCodec<PacketByteBuf, AldeanoGuardarC2S> CODEC = PacketCodec.of((m, b) -> b.writeString(m.json, MAXIMO),
		b -> new AldeanoGuardarC2S(b.readString(MAXIMO)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
