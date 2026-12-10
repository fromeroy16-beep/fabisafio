package fabisafio.radio;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** La dirección escrita para la radio que lleva en la mano ("" la apaga). */
public record UrlManoC2S(boolean principal, String url, int volumen) implements CustomPayload {
	public static final CustomPayload.Id<UrlManoC2S> ID = new CustomPayload.Id<>(Identifier.of(Radio.ID_MOD, "url_mano"));
	public static final PacketCodec<RegistryByteBuf, UrlManoC2S> CODEC = PacketCodec.tuple(
		PacketCodecs.BOOL, UrlManoC2S::principal,
		PacketCodecs.string(Radio.MAX_URL), UrlManoC2S::url,
		PacketCodecs.VAR_INT, UrlManoC2S::volumen,
		UrlManoC2S::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
