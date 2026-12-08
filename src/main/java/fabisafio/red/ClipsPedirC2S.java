package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** El panel de clips pide la lista, uno para verlo o borrarlo (solo le responde al dueño). */
public record ClipsPedirC2S(String accion, String id) implements CustomPayload {
	public static final CustomPayload.Id<ClipsPedirC2S> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "clips_pedir"));
	public static final PacketCodec<PacketByteBuf, ClipsPedirC2S> CODEC = PacketCodec.of((m, b) -> {
		b.writeString(m.accion, 16);
		b.writeString(m.id, 80);
	}, b -> new ClipsPedirC2S(b.readString(16), b.readString(80)));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
