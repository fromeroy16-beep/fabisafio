package fabisafio.roleplay.red;

import fabisafio.roleplay.Roleplay;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Jugador -> servidor: quiero abrir mi panel de skins. */
public record PanelC2S() implements CustomPayload {
	public static final CustomPayload.Id<PanelC2S> ID = new CustomPayload.Id<>(Identifier.of(Roleplay.ID_MOD, "panel"));
	public static final PacketCodec<RegistryByteBuf, PanelC2S> CODEC = PacketCodec.unit(new PanelC2S());

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
