package fabisafio.roleplay.red;

import fabisafio.roleplay.Roleplay;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Jugador -> servidor: mándame la imagen de esta skin (no la tengo o cambió). */
public record PedirTexturaC2S(String id) implements CustomPayload {
	public static final CustomPayload.Id<PedirTexturaC2S> ID = new CustomPayload.Id<>(Identifier.of(Roleplay.ID_MOD, "pedir_textura"));
	public static final PacketCodec<RegistryByteBuf, PedirTexturaC2S> CODEC = PacketCodec.tuple(PacketCodecs.string(64), PedirTexturaC2S::id, PedirTexturaC2S::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
