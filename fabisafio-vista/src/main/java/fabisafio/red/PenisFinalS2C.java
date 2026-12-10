package fabisafio.red;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Cosas de pantalla del Peñis gigante. tipo 0: barra blanca de acumulación (valor 0 a 1, o -1 para quitarla); tipo 1: ocultar tus corazones (valor = ticks). */
public record PenisFinalS2C(int tipo, float valor) implements CustomPayload {
	public static final CustomPayload.Id<PenisFinalS2C> ID = new CustomPayload.Id<>(Identifier.of("fabisafio", "penis_final"));
	public static final PacketCodec<PacketByteBuf, PenisFinalS2C> CODEC = PacketCodec.of((m, b) -> {
		b.writeVarInt(m.tipo);
		b.writeFloat(m.valor);
	}, b -> new PenisFinalS2C(b.readVarInt(), b.readFloat()));

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
