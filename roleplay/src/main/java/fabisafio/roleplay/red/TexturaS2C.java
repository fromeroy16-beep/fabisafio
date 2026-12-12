package fabisafio.roleplay.red;

import fabisafio.roleplay.Roleplay;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Servidor -> jugador: la imagen (PNG de 64 x 64) de una skin. */
public record TexturaS2C(String id, boolean fina, int huella, byte[] png) implements CustomPayload {
	public static final CustomPayload.Id<TexturaS2C> ID = new CustomPayload.Id<>(Identifier.of(Roleplay.ID_MOD, "textura"));
	public static final PacketCodec<RegistryByteBuf, TexturaS2C> CODEC = PacketCodec.tuple(
		PacketCodecs.string(64), TexturaS2C::id,
		PacketCodecs.BOOL, TexturaS2C::fina,
		PacketCodecs.INTEGER, TexturaS2C::huella,
		PacketCodecs.BYTE_ARRAY, TexturaS2C::png,
		TexturaS2C::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
